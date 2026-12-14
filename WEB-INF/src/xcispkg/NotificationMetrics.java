package xcispkg;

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
 */
public final class NotificationMetrics
{
	public static final String BELOW = "BELOW";
	public static final String ABOVE = "ABOVE";

	public static final class Metric
	{
		public final String deviceType;  // device.deviceType, e.g. "Tank"
		public final String key;         // notification_rule.metric, e.g. "level"
		public final String column;      // device table column with the current reading
		public final String label;       // used in emails and the UI, e.g. "level"
		public final String unit;        // e.g. "%"
		public final double min;
		public final double max;

		Metric(String deviceType, String key, String column, String label, String unit, double min, double max)
		{
			this.deviceType = deviceType;
			this.key = key;
			this.column = column;
			this.label = label;
			this.unit = unit;
			this.min = min;
			this.max = max;
		}

		public String format(double value)
		{
			String n = (value == Math.rint(value)) ? String.valueOf((long) value) : String.format("%.1f", value);
			return n + unit;
		}

		public JSONObject toJSON()
		{
			JSONObject o = new JSONObject();
			o.put("deviceType", deviceType);
			o.put("metric", key);
			o.put("label", label);
			o.put("unit", unit);
			o.put("min", min);
			o.put("max", max);
			o.put("operators", new JSONArray(Arrays.asList(BELOW, ABOVE)));
			return o;
		}
	}

	private static final List<Metric> METRICS = Collections.unmodifiableList(Arrays.asList(
		new Metric("Tank", "level", "deviceLevel", "level", "%", 0, 100)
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
