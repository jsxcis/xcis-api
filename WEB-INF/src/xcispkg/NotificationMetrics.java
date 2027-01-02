package xcispkg;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The device readings that notification rules can watch.
 *
 * To support another device type or reading, add one line to METRICS: the
 * device.deviceType value, a short metric name, the `device` table column that
 * holds the current reading, and the range a threshold may take. The checker,
 * servlet and emails pick it up from here. Column names come only from this
 * list, never from a request, so they are safe to put into SQL.
 *
 * A reading worked out from several columns (Delta-T) lists them all and gives
 * a Reader that computes the value from the selected row.
 *
 * A band metric (spraying conditions) watches whether a quantity is inside a
 * range. Its reading is how far the quantity is inside the band (negative when
 * outside), so ABOVE 0 means "inside" and BELOW 0 "outside", and the re-arm
 * margin still works in the quantity's units. Its threshold is always 0 and its
 * emails have their own wording.
 */
public final class NotificationMetrics
{
	public static final String BELOW = "BELOW";
	public static final String ABOVE = "ABOVE";

	/** Computes a reading from the columns a metric selects. Returns null when it can't be worked out. */
	public interface Reader
	{
		Double read(ResultSet rs) throws SQLException;
	}

	/** The range a band metric watches, e.g. Delta-T 2 to 8 \u00B0C for spraying. */
	public static final class Band
	{
		public final String quantity;   // e.g. "Delta-T"
		public final double low;
		public final double high;
		public final String inside;     // e.g. "ideal"
		private final Reader reader;    // the quantity itself

		Band(String quantity, double low, double high, String inside, Reader reader)
		{
			this.quantity = quantity;
			this.low = low;
			this.high = high;
			this.inside = inside;
			this.reader = reader;
		}

		/** How far the quantity is inside the band: positive inside, negative outside. */
		Double margin(Double value)
		{
			return value == null ? null : Math.min(value - low, high - value);
		}
	}

	public static final class Metric
	{
		public final String deviceType;  // device.deviceType, e.g. "Tank"
		public final String typeName;    // how people call the device type, e.g. "weather station"
		public final String key;         // notification_rule.metric, e.g. "level"
		public final String columns;     // device table column(s) the reading comes from (SQL select list)
		public final String label;       // used in emails and the UI, e.g. "level"
		public final String unit;        // e.g. "%"
		public final double min;
		public final double max;
		public final Band band;          // null except for band metrics
		private final Reader reader;

		Metric(String deviceType, String typeName, String key, String column, String label, String unit,
				double min, double max)
		{
			this(deviceType, typeName, key, column, label, unit, min, max, rs -> parse(rs.getString(column)));
		}

		Metric(String deviceType, String typeName, String key, String columns, String label, String unit,
				double min, double max, Reader reader)
		{
			this(deviceType, typeName, key, columns, label, unit, min, max, reader, null);
		}

		/** A band metric: its reading is the band margin of the band's quantity. */
		Metric(String deviceType, String typeName, String key, String columns, String label, String unit,
				double min, double max, Band band)
		{
			this(deviceType, typeName, key, columns, label, unit, min, max, rs -> band.margin(band.reader.read(rs)), band);
		}

		private Metric(String deviceType, String typeName, String key, String columns, String label, String unit,
				double min, double max, Reader reader, Band band)
		{
			this.deviceType = deviceType;
			this.typeName = typeName;
			this.key = key;
			this.columns = columns;
			this.label = label;
			this.unit = unit;
			this.min = min;
			this.max = max;
			this.reader = reader;
			this.band = band;
		}

		/** For a band metric, the quantity itself (e.g. Delta-T) from the row; otherwise null. */
		public Double quantity(ResultSet rs) throws SQLException
		{
			if (band == null) return null;
			Double v = band.reader.read(rs);
			return v == null || v.isNaN() || v.isInfinite() ? null : v;
		}

		/** A band rule's condition: "ideal" for ABOVE, "not ideal" for BELOW. */
		public String bandCondition(String operator)
		{
			return (BELOW.equals(operator) ? "not " : "") + band.inside;
		}

		/** The current reading from a row that selected this metric's columns, or null. */
		public Double read(ResultSet rs) throws SQLException
		{
			Double v = reader.read(rs);
			return v == null || v.isNaN() || v.isInfinite() ? null : v;
		}

		/** "20%", "22.5\u00B0C", "25 kts": a space before units that are words. */
		public String format(double value)
		{
			String n = (value == Math.rint(value)) ? String.valueOf((long) value) : String.format("%.1f", value);
			return n + (!unit.isEmpty() && Character.isLetter(unit.charAt(0)) ? " " : "") + unit;
		}

		/** "All weather stations" */
		public String allDevices()
		{
			return "All " + typeName + (typeName.matches(".*(s|x|ch|sh)$") ? "es" : "s");
		}

		public JSONObject toJSON()
		{
			JSONObject o = new JSONObject();
			o.put("deviceType", deviceType);
			o.put("typeName", typeName);
			o.put("metric", key);
			o.put("label", label);
			o.put("unit", unit);
			o.put("min", min);
			o.put("max", max);
			o.put("operators", new JSONArray(Arrays.asList(BELOW, ABOVE)));
			if (band != null)
			{
				// The app shows these choices instead of Below/Above and a threshold.
				JSONArray choices = new JSONArray();
				choices.put(new JSONObject().put("operator", ABOVE).put("label", "become " + band.inside));
				choices.put(new JSONObject().put("operator", BELOW).put("label", "are no longer " + band.inside));
				o.put("operators", new JSONArray(Arrays.asList(ABOVE, BELOW)));
				o.put("choices", choices);
				o.put("fixedThreshold", 0);
				o.put("defaultRearmMargin", 0.5);
				o.put("band", new JSONObject().put("quantity", band.quantity).put("low", band.low)
					.put("high", band.high).put("inside", band.inside));
			}
			return o;
		}
	}

	private static final String DEG_C = "\u00B0C";

	private static final Reader DELTA_T = rs -> deltaT(parse(rs.getString("temperature")),
		parse(rs.getString("humidity")), parse(rs.getString("pressure")));

	private static final Reader SEA_LEVEL_PRESSURE = rs -> {
		Double measured = parse(rs.getString("pressure"));
		Integer altitude = SeaLevel.altitudeUsed(SeaLevel.column(rs, "deviceAltitude"), SeaLevel.column(rs, "propertyAltitude"));
		Double seaLevel = SeaLevel.pressure(measured, altitude);
		return seaLevel != null ? seaLevel : measured;
	};

	private static final List<Metric> METRICS = Collections.unmodifiableList(Arrays.asList(
		new Metric("Tank", "tank", "level", "deviceLevel", "level", "%", 0, 100),
		new Metric("WSTN", "weather station", "temperature", "temperature", "temperature", DEG_C, -30, 60),
		new Metric("WSTN", "weather station", "deltaT", "temperature, humidity, pressure", "Delta-T", DEG_C, 0, 30,
			DELTA_T),
		// Spraying: Delta-T 2 to 8 \u00B0C is ideal (GRDC guide).
		new Metric("WSTN", "weather station", "spraying", "temperature, humidity, pressure", "spraying conditions",
			DEG_C, -30, 30, new Band("Delta-T", 2, 8, "ideal", DELTA_T)),
		new Metric("WSTN", "weather station", "humidity", "humidity", "humidity", "%", 0, 100),
		// Pressure as the app shows it: at sea level when the station or farm has an altitude set,
		// otherwise as measured. (Delta-T above always uses the measured pressure.)
		new Metric("WSTN", "weather station", "pressure",
			"pressure, deviceAltitude, (SELECT s.propertyAltitude FROM sysconfig s LIMIT 1) AS propertyAltitude",
			"pressure", "hPa", 870, 1090, SEA_LEVEL_PRESSURE),
		new Metric("WindSensor", "wind sensor", "windSpeed", "windSpeed", "wind speed", "kts", 0, 150),
		// No wind gust: windGust is the all-time record gust, so it only ever rises and a rule on it would never re-arm.
		new Metric("RainGauge", "rain gauge", "rainToday", "rainDailyMM", "rain today", "mm", 0, 1000)
	));

	private NotificationMetrics() { }

	public static List<Metric> all()
	{
		return METRICS;
	}

	/** The metric for a device type and metric name (case-insensitive), or null if not supported. */
	public static Metric find(String deviceType, String key)
	{
		if (deviceType == null || key == null) return null;
		for (Metric m : METRICS)
		{
			if (m.deviceType.equalsIgnoreCase(deviceType) && m.key.equalsIgnoreCase(key)) return m;
		}
		return null;
	}

	/** A number from a text column, or null if it isn't one. */
	static Double parse(String s)
	{
		if (s == null) return null;
		try
		{
			double d = Double.parseDouble(s.trim());
			return Double.isNaN(d) || Double.isInfinite(d) ? null : d;
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	private static double saturationVapourPressure(double tempC)
	{
		return 6.112 * Math.exp(17.62 * tempC / (243.12 + tempC));
	}

	/**
	 * Delta-T (dry bulb minus wet bulb, \u00B0C) to 1 decimal place, or null without a
	 * temperature and humidity. The same calculation as the app's delta-t.ts: the
	 * wet bulb solves e = es(Tw) - 6.6e-4 (1 + 0.00115 Tw) P (T - Tw) by bisection,
	 * with sea-level pressure when the station doesn't report a usable one.
	 */
	static Double deltaT(Double tempC, Double humidity, Double pressureHpa)
	{
		if (tempC == null || humidity == null || humidity <= 0 || humidity > 100) return null;
		double t = tempC;
		double p = pressureHpa != null && pressureHpa > 300 && pressureHpa < 1100 ? pressureHpa : 1013.25;
		double vapour = humidity / 100 * saturationVapourPressure(t);
		double low = t - 60;
		double high = t;
		for (int i = 0; i < 60; i++)
		{
			double mid = (low + high) / 2;
			double gap = saturationVapourPressure(mid) - 6.6e-4 * (1 + 0.00115 * mid) * p * (t - mid) - vapour;
			if (gap > 0) high = mid; else low = mid;
		}
		double wetBulb = (low + high) / 2;
		return Math.max(0, Math.round((t - wetBulb) * 10) / 10.0);
	}

	public static boolean isOperator(String op)
	{
		return BELOW.equals(op) || ABOVE.equals(op);
	}

	public static JSONArray toJSON()
	{
		JSONArray a = new JSONArray();
		for (Metric m : METRICS) a.put(m.toJSON());
		return a;
	}
}
