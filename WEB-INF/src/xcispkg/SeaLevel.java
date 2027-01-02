package xcispkg;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

/**
 * Sea-level pressure from a weather station's measured pressure and its site altitude.
 *
 * The altitude is the one set on the weather station's settings page (device.deviceAltitude),
 * or the farm's (sysconfig.propertyAltitude) when the station has none. The node's own altitude
 * reading (device.altitude) is not used: it is an estimate from the pressure and drifts.
 *
 * Measured pressure is still what Delta-T uses; this is only for showing and comparing pressure
 * the way weather reports do (check: 972 hPa at 350 m is about 1013 hPa).
 */
public final class SeaLevel
{
	/** Altitudes accepted from the settings pages, in metres. */
	public static final int MIN_ALTITUDE = -100;
	public static final int MAX_ALTITUDE = 3000;

	private SeaLevel() { }

	/** The sea-level pressure in hPa, or null without a usable pressure or an altitude. */
	public static Double pressure(Double measuredHpa, Integer altitudeM)
	{
		if (measuredHpa == null || altitudeM == null) return null;
		if (measuredHpa.isNaN() || measuredHpa <= 300 || measuredHpa >= 1100) return null;
		return measuredHpa / Math.pow(1 - altitudeM / 44330.0, 5.255);
	}

	/** The same from the text the database and API use; "" when it can't be worked out. */
	public static String text(String measuredHpa, Integer altitudeM)
	{
		Double p = pressure(NotificationMetrics.parse(measuredHpa), altitudeM);
		return p == null ? "" : String.format(Locale.ROOT, "%.1f", p);
	}

	/** The station's own altitude if set, otherwise the farm's (either may be null). */
	public static Integer altitudeUsed(Integer stationM, Integer farmM)
	{
		return stationM != null ? stationM : farmM;
	}

	/** An altitude column (int, may be NULL) as an Integer. */
	public static Integer column(ResultSet rs, String name) throws SQLException
	{
		int v = rs.getInt(name);
		return rs.wasNull() ? null : v;
	}

	/** The farm's altitude from sysconfig, or null if not set. */
	public static Integer farmAltitude(Connection con) throws SQLException
	{
		try (Statement st = con.createStatement();
		     ResultSet rs = st.executeQuery("SELECT propertyAltitude FROM sysconfig LIMIT 1"))
		{
			return rs.next() ? column(rs, "propertyAltitude") : null;
		}
	}

	/** A station's effective altitude: its own, or the farm's. Null if neither is set. */
	public static Integer stationAltitude(Connection con, String deviceID) throws SQLException
	{
		try (java.sql.PreparedStatement ps = con.prepareStatement(
				"SELECT d.deviceAltitude, (SELECT s.propertyAltitude FROM sysconfig s LIMIT 1) AS propertyAltitude"
				+ " FROM device d WHERE d.deviceID = ?"))
		{
			ps.setString(1, deviceID);
			try (ResultSet rs = ps.executeQuery())
			{
				if (!rs.next()) return farmAltitude(con);
				return altitudeUsed(column(rs, "deviceAltitude"), column(rs, "propertyAltitude"));
			}
		}
	}

	/**
	 * An altitude typed in a settings page: null for blank, otherwise whole metres within
	 * MIN_ALTITUDE..MAX_ALTITUDE. Throws IllegalArgumentException for anything else.
	 */
	public static Integer parseAltitude(String s)
	{
		if (s == null || s.trim().isEmpty() || s.trim().equalsIgnoreCase("null")) return null;
		double d;
		try
		{
			d = Double.parseDouble(s.trim());
		}
		catch (NumberFormatException e)
		{
			throw new IllegalArgumentException("not a number");
		}
		long m = Math.round(d);
		if (Double.isNaN(d) || m < MIN_ALTITUDE || m > MAX_ALTITUDE)
			throw new IllegalArgumentException("out of range");
		return (int) m;
	}

	/** An altitude for JSON: the number, or "" when not set. */
	public static Object json(Integer altitudeM)
	{
		return altitudeM == null ? "" : (Object) altitudeM;
	}
}
