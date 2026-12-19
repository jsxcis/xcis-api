package xcispkg;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import xcispkg.NotificationMetrics.Metric;

/**
 * Notification rules (tables notification_rule, notification_state and
 * notification_log; see WEB-INF/sql/notifications.sql) and the check that
 * emails users when a device reading crosses a rule's threshold.
 *
 * A rule watches one reading (e.g. Tank level) on one device or on every
 * device of that type, and emails either one user or all users. Each breach
 * is emailed once; it can email again only after the reading recovers past
 * threshold +/- rearmMargin, or every repeatHours if the rule asks for reminders.
 *
 * Optional settings in XCIS_CONFIG.txt (see Db):
 *   NOTIFY_STALE_HOURS  ignore readings older than this (default 24; 0 = never ignore)
 */
public final class NotificationService
{
	/** Wait this long before retrying a breach whose emails all failed to send. */
	private static final int RETRY_FAILED_MINUTES = 15;
	private static final int MAX_REPEAT_HOURS = 24 * 30;

	/** A request the caller got wrong; status is the HTTP status to return. */
	public static class RequestException extends Exception
	{
		public final int status;

		public RequestException(int status, String message)
		{
			super(message);
			this.status = status;
		}
	}

	private NotificationService() { }

	// ------------------------------------------------------------------ rules

	private static final String RULE_SELECT =
		"SELECT r.ruleID, r.ruleName, r.deviceType, r.deviceID, r.metric, r.operator, r.threshold,"
		+ " r.rearmMargin, r.repeatHours, r.allUsers, r.userID, r.enabled, r.createdBy, r.createdAt, r.updatedAt,"
		+ " (SELECT d.deviceName FROM device d WHERE d.deviceID = r.deviceID LIMIT 1) AS deviceName,"
		+ " (SELECT GROUP_CONCAT(s.deviceID ORDER BY s.deviceID) FROM notification_state s"
		+ "   WHERE s.ruleID = r.ruleID AND s.triggered = 1) AS triggeredDevices"
		+ " FROM notification_rule r";

	/** Admins see every rule; other users see their own rules and the all-users rules. */
	public static JSONArray listRules(String user, boolean admin) throws SQLException
	{
		String sql = RULE_SELECT + (admin ? "" : " WHERE r.userID = ? OR r.allUsers = 1")
			+ " ORDER BY r.deviceType, r.ruleName, r.ruleID";
		JSONArray rules = new JSONArray();
		try (Connection con = Db.connect(); PreparedStatement ps = con.prepareStatement(sql))
		{
			if (!admin) ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery())
			{
				while (rs.next()) rules.put(ruleToJSON(rs, user, admin));
			}
		}
		return rules;
	}

	public static JSONObject getRule(int ruleID, String user, boolean admin) throws SQLException, RequestException
	{
		try (Connection con = Db.connect())
		{
			return getRule(con, ruleID, user, admin);
		}
	}

	private static JSONObject getRule(Connection con, int ruleID, String user, boolean admin)
			throws SQLException, RequestException
	{
		try (PreparedStatement ps = con.prepareStatement(RULE_SELECT + " WHERE r.ruleID = ?"))
		{
			ps.setInt(1, ruleID);
			try (ResultSet rs = ps.executeQuery())
			{
				if (!rs.next()) throw new RequestException(404, "Notification " + ruleID + " not found");
				JSONObject rule = ruleToJSON(rs, user, admin);
				if (!admin && !rule.getBoolean("allUsers") && !user.equals(rule.optString("userID")))
				{
					throw new RequestException(404, "Notification " + ruleID + " not found");
				}
				return rule;
			}
		}
	}

	private static JSONObject ruleToJSON(ResultSet rs, String user, boolean admin) throws SQLException
	{
		JSONObject o = new JSONObject();
		boolean allUsers = rs.getBoolean("allUsers");
		String owner = rs.getString("userID");
		o.put("ruleID", rs.getInt("ruleID"));
		o.put("ruleName", rs.getString("ruleName"));
		o.put("deviceType", rs.getString("deviceType"));
		o.put("deviceID", nullable(rs.getString("deviceID")));
		o.put("deviceName", nullable(rs.getString("deviceName")));
		o.put("metric", rs.getString("metric"));
		o.put("operator", rs.getString("operator"));
		o.put("threshold", rs.getDouble("threshold"));
		o.put("rearmMargin", rs.getDouble("rearmMargin"));
		o.put("repeatHours", rs.getInt("repeatHours"));
		o.put("allUsers", allUsers);
		o.put("userID", nullable(owner));
		o.put("enabled", rs.getBoolean("enabled"));
		o.put("createdBy", nullable(rs.getString("createdBy")));
		o.put("createdAt", nullable(time(rs, "createdAt")));
		o.put("updatedAt", nullable(time(rs, "updatedAt")));
		String triggered = rs.getString("triggeredDevices");
		o.put("triggeredDevices", triggered == null ? new JSONArray() : new JSONArray(triggered.split(",")));
		Metric m = NotificationMetrics.find(rs.getString("deviceType"), rs.getString("metric"));
		if (m != null)
		{
			o.put("unit", m.unit);
			o.put("label", m.label);
			o.put("typeName", m.typeName);
			if (m.band != null) o.put("conditionLabel", m.bandCondition(rs.getString("operator")));
		}
		o.put("editable", admin || (!allUsers && user.equals(owner)));
		return o;
	}

	/**
	 * Creates a rule (no ruleID) or updates one (ruleID given) and returns it as saved.
	 * Non-admins may only create and change rules that email themselves.
	 */
	public static JSONObject saveRule(JSONObject in, String user, boolean admin) throws SQLException, RequestException
	{
		int ruleID = (int) number(in, "ruleID", 0);
		String deviceType = text(in, "deviceType", "Tank");
		String metricKey = text(in, "metric", "level");
		Metric metric = NotificationMetrics.find(deviceType, metricKey);
		if (metric == null)
		{
			throw new RequestException(400, "Notifications are not supported for " + deviceType + " " + metricKey);
		}
		String operator = text(in, "operator", NotificationMetrics.BELOW).toUpperCase();
		if (!NotificationMetrics.isOperator(operator))
		{
			throw new RequestException(400, "operator must be BELOW or ABOVE");
		}
		// A band metric (spraying conditions) always uses threshold 0: inside or outside the band.
		if (metric.band == null && !in.has("threshold")) throw new RequestException(400, "threshold is required");
		double threshold = metric.band != null ? 0 : number(in, "threshold", Double.NaN);
		if (Double.isNaN(threshold) || threshold < metric.min || threshold > metric.max)
		{
			throw new RequestException(400, "threshold must be between " + metric.format(metric.min)
				+ " and " + metric.format(metric.max));
		}
		double rearmMargin = number(in, "rearmMargin", metric.band != null ? 0.5 : 2.0);
		if (Double.isNaN(rearmMargin) || rearmMargin < 0 || rearmMargin > (metric.max - metric.min))
		{
			throw new RequestException(400, "rearmMargin must be 0 or more");
		}
		double repeat = number(in, "repeatHours", 0);
		if (Double.isNaN(repeat) || repeat < 0 || repeat > MAX_REPEAT_HOURS || repeat != Math.rint(repeat))
		{
			throw new RequestException(400, "repeatHours must be a whole number from 0 to " + MAX_REPEAT_HOURS);
		}
		int repeatHours = (int) repeat;
		boolean allUsers = bool(in, "allUsers", false);
		boolean enabled = bool(in, "enabled", true);
		String deviceID = text(in, "deviceID", null);
		String targetUser = text(in, "userID", null);

		if (!admin)
		{
			if (allUsers) throw new RequestException(403, "Only an admin can create notifications for all users");
			if (targetUser == null) targetUser = user;
			if (!targetUser.equals(user)) throw new RequestException(403, "You can only create notifications for yourself");
		}
		if (allUsers)
		{
			targetUser = null;
		}
		else if (targetUser == null)
		{
			throw new RequestException(400, "Choose a userID, or set allUsers to true");
		}

		try (Connection con = Db.connect())
		{
			String deviceName = null;
			if (deviceID != null)
			{
				deviceName = deviceName(con, deviceID, metric.deviceType);
				if (deviceName == null)
				{
					throw new RequestException(400, "No " + metric.typeName + " with deviceID " + deviceID);
				}
			}
			if (targetUser != null && !userExists(con, targetUser))
			{
				throw new RequestException(400, "No user with userID " + targetUser);
			}

			String ruleName = text(in, "ruleName", null);
			if (ruleName == null)
			{
				ruleName = (deviceName != null ? deviceName : metric.allDevices()) + " " + metric.label + " "
					+ (metric.band != null ? metric.bandCondition(operator)
						: operator.toLowerCase() + " " + metric.format(threshold));
			}
			if (ruleName.length() > 64) ruleName = ruleName.substring(0, 64);

			if (ruleID > 0)
			{
				checkCanEdit(con, ruleID, user, admin);
				String sql = "UPDATE notification_rule SET ruleName = ?, deviceType = ?, deviceID = ?, metric = ?,"
					+ " operator = ?, threshold = ?, rearmMargin = ?, repeatHours = ?, allUsers = ?, userID = ?,"
					+ " enabled = ? WHERE ruleID = ?";
				try (PreparedStatement ps = con.prepareStatement(sql))
				{
					int i = bindRule(ps, ruleName, metric, deviceID, operator, threshold, rearmMargin,
						repeatHours, allUsers, targetUser, enabled);
					ps.setInt(i, ruleID);
					ps.executeUpdate();
				}
				// The rule changed, so start its breach tracking again from scratch.
				try (PreparedStatement ps = con.prepareStatement("DELETE FROM notification_state WHERE ruleID = ?"))
				{
					ps.setInt(1, ruleID);
					ps.executeUpdate();
				}
			}
			else
			{
				String sql = "INSERT INTO notification_rule (ruleName, deviceType, deviceID, metric, operator,"
					+ " threshold, rearmMargin, repeatHours, allUsers, userID, enabled, createdBy)"
					+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
				try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
				{
					int i = bindRule(ps, ruleName, metric, deviceID, operator, threshold, rearmMargin,
						repeatHours, allUsers, targetUser, enabled);
					ps.setString(i, user);
					ps.executeUpdate();
					try (ResultSet keys = ps.getGeneratedKeys())
					{
						keys.next();
						ruleID = keys.getInt(1);
					}
				}
			}
			System.out.println("Notification " + ruleID + " saved by " + user + ": " + ruleName);
			return getRule(con, ruleID, user, admin);
		}
	}

	private static int bindRule(PreparedStatement ps, String ruleName, Metric metric, String deviceID,
			String operator, double threshold, double rearmMargin, int repeatHours, boolean allUsers,
			String userID, boolean enabled) throws SQLException
	{
		int i = 1;
		ps.setString(i++, ruleName);
		ps.setString(i++, metric.deviceType);
		ps.setString(i++, deviceID);
		ps.setString(i++, metric.key);
		ps.setString(i++, operator);
		ps.setDouble(i++, threshold);
		ps.setDouble(i++, rearmMargin);
		ps.setInt(i++, repeatHours);
		ps.setBoolean(i++, allUsers);
		ps.setString(i++, userID);
		ps.setBoolean(i++, enabled);
		return i;
	}

	public static void deleteRule(int ruleID, String user, boolean admin) throws SQLException, RequestException
	{
		try (Connection con = Db.connect())
		{
			checkCanEdit(con, ruleID, user, admin);
			try (PreparedStatement ps = con.prepareStatement("DELETE FROM notification_rule WHERE ruleID = ?"))
			{
				ps.setInt(1, ruleID);
				ps.executeUpdate();
			}
			System.out.println("Notification " + ruleID + " deleted by " + user);
		}
	}

	private static void checkCanEdit(Connection con, int ruleID, String user, boolean admin)
			throws SQLException, RequestException
	{
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT allUsers, userID FROM notification_rule WHERE ruleID = ?"))
		{
			ps.setInt(1, ruleID);
			try (ResultSet rs = ps.executeQuery())
			{
				if (!rs.next()) throw new RequestException(404, "Notification " + ruleID + " not found");
				if (admin) return;
				if (rs.getBoolean("allUsers")) throw new RequestException(403, "Only an admin can change a notification for all users");
				if (!user.equals(rs.getString("userID"))) throw new RequestException(404, "Notification " + ruleID + " not found");
			}
		}
	}

	/** Recent emails, newest first. Non-admins see only emails sent to them. */
	public static JSONArray getLog(int limit, String user, boolean admin) throws SQLException
	{
		limit = Math.max(1, Math.min(500, limit));
		String sql = "SELECT logID, ruleID, deviceID, deviceName, userID, email, subject, value, status, error, sentAt"
			+ " FROM notification_log" + (admin ? "" : " WHERE userID = ?") + " ORDER BY logID DESC LIMIT ?";
		JSONArray log = new JSONArray();
		try (Connection con = Db.connect(); PreparedStatement ps = con.prepareStatement(sql))
		{
			int i = 1;
			if (!admin) ps.setString(i++, user);
			ps.setInt(i, limit);
			try (ResultSet rs = ps.executeQuery())
			{
				while (rs.next())
				{
					JSONObject o = new JSONObject();
					o.put("logID", rs.getLong("logID"));
					int ruleID = rs.getInt("ruleID");
					o.put("ruleID", rs.wasNull() ? JSONObject.NULL : (Object) ruleID);
					o.put("deviceID", nullable(rs.getString("deviceID")));
					o.put("deviceName", nullable(rs.getString("deviceName")));
					o.put("userID", nullable(rs.getString("userID")));
					o.put("email", nullable(rs.getString("email")));
					o.put("subject", nullable(rs.getString("subject")));
					double value = rs.getDouble("value");
					o.put("value", rs.wasNull() ? JSONObject.NULL : (Object) value);
					o.put("status", rs.getString("status"));
					o.put("error", nullable(rs.getString("error")));
					o.put("sentAt", nullable(time(rs, "sentAt")));
					log.put(o);
				}
			}
		}
		return log;
	}

	/** Emails the user a test message so they can check their address and the SMTP settings. Returns the address. */
	public static String sendTestEmail(String user) throws SQLException, RequestException
	{
		try (Connection con = Db.connect())
		{
			Recipient r = null;
			for (Recipient each : recipients(con, false, user)) r = each;
			if (r == null || r.email == null)
			{
				throw new RequestException(400, "User " + user + " has no email address");
			}
			String subject = "[XCIS " + serverName() + "] Test notification";
			String body = "Hello " + r.displayName() + ",\n\n"
				+ "This is a test email from XCIS notifications. If you can read this, notification"
				+ " emails will reach you at this address.\n\n"
				+ "-- \nAutomatic message from XCIS (" + serverName() + ")\n";
			try
			{
				new EmailService().sendEmail(r.email, subject, body);
				log(con, null, null, null, r, subject, null, "SENT", null);
				return r.email;
			}
			catch (Exception e)
			{
				log(con, null, null, null, r, subject, null, "FAILED", e.toString());
				throw new RequestException(502, "Could not send email to " + r.email + ": " + e.getMessage());
			}
		}
	}

	// ------------------------------------------------------------------ checking

	private static final class Rule
	{
		int ruleID;
		String ruleName;
		String deviceType;
		String deviceID;
		String metric;
		String operator;
		double threshold;
		double rearmMargin;
		int repeatHours;
		boolean allUsers;
		String userID;
	}

	private static final class Recipient
	{
		String userID;
		String userName;
		String email;

		String displayName()
		{
			return userName != null && !userName.isBlank() ? userName : userID;
		}
	}

	/**
	 * Checks every enabled rule against the current device readings and emails
	 * any new breaches. Called by NotificationScheduler; returns emails sent.
	 */
	public static synchronized int checkAll()
	{
		int sent = 0;
		try (Connection con = Db.connect())
		{
			List<Rule> rules = loadEnabledRules(con);
			if (rules.isEmpty()) return 0;
			int staleHours = configInt("NOTIFY_STALE_HOURS", 24);
			String server = serverName();
			for (Rule rule : rules)
			{
				try
				{
					sent += checkRule(con, rule, staleHours, server);
				}
				catch (Exception e)
				{
					System.out.println("Notifications: rule " + rule.ruleID + " check failed: " + e);
				}
			}
		}
		catch (SQLException e)
		{
			if (e.getErrorCode() == 1146) // table doesn't exist
			{
				System.out.println("Notifications: tables missing - run WEB-INF/sql/notifications.sql");
			}
			else
			{
				System.out.println("Notifications: check failed: " + e);
			}
		}
		return sent;
	}

	private static List<Rule> loadEnabledRules(Connection con) throws SQLException
	{
		List<Rule> rules = new ArrayList<>();
		String sql = "SELECT ruleID, ruleName, deviceType, deviceID, metric, operator, threshold, rearmMargin,"
			+ " repeatHours, allUsers, userID FROM notification_rule WHERE enabled = 1";
		try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql))
		{
			while (rs.next())
			{
				Rule r = new Rule();
				r.ruleID = rs.getInt("ruleID");
				r.ruleName = rs.getString("ruleName");
				r.deviceType = rs.getString("deviceType");
				r.deviceID = rs.getString("deviceID");
				r.metric = rs.getString("metric");
				r.operator = rs.getString("operator");
				r.threshold = rs.getDouble("threshold");
				r.rearmMargin = rs.getDouble("rearmMargin");
				r.repeatHours = rs.getInt("repeatHours");
				r.allUsers = rs.getBoolean("allUsers");
				r.userID = rs.getString("userID");
				rules.add(r);
			}
		}
		return rules;
	}

	private static int checkRule(Connection con, Rule rule, int staleHours, String server) throws SQLException
	{
		Metric metric = NotificationMetrics.find(rule.deviceType, rule.metric);
		if (metric == null)
		{
			System.out.println("Notifications: rule " + rule.ruleID + " uses unsupported "
				+ rule.deviceType + " " + rule.metric + ", skipped");
			return 0;
		}
		// metric.columns comes from NotificationMetrics, not from user input.
		String sql = "SELECT deviceID, deviceName, " + metric.columns + ", deviceStatusDate,"
			+ " TIMESTAMPDIFF(MINUTE, deviceStatusDate, NOW()) AS ageMinutes"
			+ " FROM device WHERE deviceType = ? AND deviceStatus = 'Active'"
			+ (rule.deviceID != null ? " AND deviceID = ?" : "");
		List<Object[]> readings = new ArrayList<>();
		try (PreparedStatement ps = con.prepareStatement(sql))
		{
			ps.setString(1, metric.deviceType);
			if (rule.deviceID != null) ps.setString(2, rule.deviceID);
			try (ResultSet rs = ps.executeQuery())
			{
				while (rs.next())
				{
					Double value = metric.read(rs);
					if (value == null) continue;
					int age = rs.getInt("ageMinutes");
					boolean unknownAge = rs.wasNull();
					if (staleHours > 0 && (unknownAge || age > staleHours * 60)) continue;
					readings.add(new Object[] {
						rs.getString("deviceID"), rs.getString("deviceName"), value, time(rs, "deviceStatusDate"),
						metric.quantity(rs) });
				}
			}
		}
		int sent = 0;
		for (Object[] r : readings)
		{
			sent += checkReading(con, rule, metric, (String) r[0], (String) r[1], (Double) r[2], (String) r[3],
				(Double) r[4], server);
		}
		return sent;
	}

	/** quantity: for a band metric, the quantity itself (e.g. Delta-T) for the email; otherwise null. */
	private static int checkReading(Connection con, Rule rule, Metric metric, String deviceID, String deviceName,
			double value, String readingTime, Double quantity, String server) throws SQLException
	{
		boolean below = NotificationMetrics.BELOW.equals(rule.operator);
		boolean breached = below ? value < rule.threshold : value > rule.threshold;
		boolean recovered = below ? value >= rule.threshold + rule.rearmMargin : value <= rule.threshold - rule.rearmMargin;

		boolean triggered = false;
		Integer minsSinceNotified = null;
		Integer minsSinceAttempt = null;
		try (PreparedStatement ps = con.prepareStatement("SELECT triggered,"
				+ " TIMESTAMPDIFF(MINUTE, lastNotifiedAt, NOW()) AS sinceNotified,"
				+ " TIMESTAMPDIFF(MINUTE, lastAttemptAt, NOW()) AS sinceAttempt"
				+ " FROM notification_state WHERE ruleID = ? AND deviceID = ?"))
		{
			ps.setInt(1, rule.ruleID);
			ps.setString(2, deviceID);
			try (ResultSet rs = ps.executeQuery())
			{
				if (rs.next())
				{
					triggered = rs.getBoolean("triggered");
					int n = rs.getInt("sinceNotified");
					if (!rs.wasNull()) minsSinceNotified = n;
					int a = rs.getInt("sinceAttempt");
					if (!rs.wasNull()) minsSinceAttempt = a;
				}
			}
		}

		if (triggered && recovered)
		{
			saveState(con, rule.ruleID, deviceID, value, "triggered = 0, clearedAt = NOW()");
			System.out.println("Notifications: rule " + rule.ruleID + " device " + deviceID + " back to normal ("
				+ metric.format(value) + ")");
			return 0;
		}
		if (!breached) return 0;

		boolean reminder = false;
		if (triggered)
		{
			if (rule.repeatHours <= 0 || minsSinceNotified == null || minsSinceNotified < rule.repeatHours * 60) return 0;
			reminder = true;
		}
		// After a send that failed for everyone, wait before trying again.
		if (minsSinceAttempt != null && minsSinceAttempt < RETRY_FAILED_MINUTES
				&& (minsSinceNotified == null || minsSinceAttempt < minsSinceNotified))
		{
			return 0;
		}

		int[] result = notifyRecipients(con, rule, metric, deviceID, deviceName, value, readingTime, quantity,
			server, reminder);
		int sent = result[0];
		int attempted = result[1];
		if (sent > 0 || attempted == 0)
		{
			saveState(con, rule.ruleID, deviceID, value, "triggered = 1, lastNotifiedAt = NOW(), lastAttemptAt = NOW()");
		}
		else
		{
			saveState(con, rule.ruleID, deviceID, value, "lastAttemptAt = NOW()");
		}
		return sent;
	}

	/** Returns {emails sent, emails attempted}. */
	private static int[] notifyRecipients(Connection con, Rule rule, Metric metric, String deviceID, String deviceName,
			double value, String readingTime, Double quantity, String server, boolean reminder) throws SQLException
	{
		String name = deviceName != null && !deviceName.isBlank() ? deviceName : "Device " + deviceID;
		boolean below = NotificationMetrics.BELOW.equals(rule.operator);
		String direction = below ? "below" : "above";
		String type = metric.typeName;
		String typeTitle = Character.toUpperCase(type.charAt(0)) + type.substring(1);
		String reminderText = rule.repeatHours > 0
			? "You will be reminded every " + rule.repeatHours + " hour" + (rule.repeatHours == 1 ? "" : "s") : null;
		String subject;
		String headline;
		String next;
		String footnote = "";
		// What the log records: a band metric's quantity (e.g. Delta-T) rather than its band margin.
		double logged = quantity != null ? quantity : value;

		if (metric.band != null)
		{
			// Spraying conditions: "now ideal" (ABOVE) or "no longer ideal" (BELOW).
			NotificationMetrics.Band band = metric.band;
			String range = metric.format(band.low).replace(metric.unit, "").trim() + " to " + metric.format(band.high);
			String reading = band.quantity + " " + (quantity == null ? "unknown" : metric.format(quantity));
			String state = below ? "no longer " + band.inside : "now " + band.inside;
			String label = Character.toUpperCase(metric.label.charAt(0)) + metric.label.substring(1);
			subject = "[XCIS " + server + "] " + (reminder ? "Reminder: " : "") + label + " at " + name
				+ " are " + state + " (" + reading + ")";
			headline = label + " at " + type + " \"" + name + "\" (device " + deviceID + ") are " + state + ": "
				+ reading + ", " + (below ? "outside" : "inside") + " the " + band.inside + " range of " + range + ".";
			double m = rule.rearmMargin;
			String rearm = below
				? "back inside the " + band.inside + " range (" + band.quantity + " "
					+ metric.format(band.low + m).replace(metric.unit, "").trim() + " to " + metric.format(band.high - m) + ")"
				: "outside the " + band.inside + " range (" + band.quantity + " below " + metric.format(band.low - m)
					+ " or above " + metric.format(band.high + m) + ")";
			next = reminderText != null
				? reminderText + " while they stay " + (below ? "not " : "") + band.inside + "."
				: "You won't be emailed about this again until conditions have been " + rearm
					+ " and then " + (below ? "leave it" : "come back into it") + " again.";
			footnote = band.quantity + " is a guide only: always follow the product label.\n\n";
		}
		else
		{
			subject = "[XCIS " + server + "] " + (reminder ? "Reminder: " : "") + name + " " + type + " "
				+ metric.label + " is " + metric.format(value) + " (" + direction + " " + metric.format(rule.threshold) + ")";
			headline = typeTitle + " \"" + name + "\" (device " + deviceID + ") " + metric.label + " is "
				+ metric.format(value) + ", which is " + direction + " the notification level of "
				+ metric.format(rule.threshold) + ".";
			double rearmAt = below ? rule.threshold + rule.rearmMargin : rule.threshold - rule.rearmMargin;
			next = reminderText != null
				? reminderText + " while it stays " + direction + " " + metric.format(rule.threshold) + "."
				: "You won't be emailed about this again until the " + metric.label + " is back "
					+ (below ? "above " : "below ") + metric.format(rearmAt) + ".";
		}
		if (subject.length() > 200) subject = subject.substring(0, 200);

		List<Recipient> recipients = recipients(con, rule.allUsers, rule.userID);
		int sent = 0;
		int attempted = 0;
		EmailService email = new EmailService();
		for (Recipient r : recipients)
		{
			if (r.email == null)
			{
				log(con, rule.ruleID, deviceID, deviceName, r, subject, logged, "SKIPPED", "User has no email address");
				continue;
			}
			attempted++;
			String body = "Hello " + r.displayName() + ",\n\n"
				+ headline + "\n\n"
				+ "Reading taken: " + (readingTime == null ? "unknown" : readingTime) + "\n"
				+ "Notification:  " + rule.ruleName + "\n"
				+ "Site:          " + server + "\n\n"
				+ next + "\n\n"
				+ footnote
				+ "-- \nAutomatic message from XCIS (" + server + ")\n";
			try
			{
				email.sendEmail(r.email, subject, body);
				log(con, rule.ruleID, deviceID, deviceName, r, subject, logged, "SENT", null);
				sent++;
			}
			catch (Exception e)
			{
				System.out.println("Notifications: email to " + r.email + " failed: " + e);
				log(con, rule.ruleID, deviceID, deviceName, r, subject, logged, "FAILED", e.toString());
			}
		}
		if (recipients.isEmpty())
		{
			System.out.println("Notifications: rule " + rule.ruleID + " has no one to email");
		}
		return new int[] { sent, attempted };
	}

	/** One user, or every user when allUsers. email is null when the user has none. */
	private static List<Recipient> recipients(Connection con, boolean allUsers, String userID) throws SQLException
	{
		List<Recipient> list = new ArrayList<>();
		String sql = "SELECT userID, userName, email FROM user" + (allUsers ? "" : " WHERE userID = ?");
		try (PreparedStatement ps = con.prepareStatement(sql))
		{
			if (!allUsers) ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				while (rs.next())
				{
					Recipient r = new Recipient();
					r.userID = rs.getString("userID");
					r.userName = rs.getString("userName");
					String e = rs.getString("email");
					r.email = e == null || e.isBlank() ? null : e.trim();
					// All-users emails skip accounts without an address rather than logging each one.
					if (allUsers && r.email == null) continue;
					list.add(r);
				}
			}
		}
		return list;
	}

	/** Creates the (rule, device) state row if needed, then applies `set` (a fixed SQL fragment from this class). */
	private static void saveState(Connection con, int ruleID, String deviceID, double value, String set)
			throws SQLException
	{
		try (PreparedStatement ps = con.prepareStatement(
				"INSERT IGNORE INTO notification_state (ruleID, deviceID) VALUES (?, ?)"))
		{
			ps.setInt(1, ruleID);
			ps.setString(2, deviceID);
			ps.executeUpdate();
		}
		try (PreparedStatement ps = con.prepareStatement(
				"UPDATE notification_state SET lastValue = ?, " + set + " WHERE ruleID = ? AND deviceID = ?"))
		{
			ps.setDouble(1, value);
			ps.setInt(2, ruleID);
			ps.setString(3, deviceID);
			ps.executeUpdate();
		}
	}

	private static void log(Connection con, Integer ruleID, String deviceID, String deviceName, Recipient r,
			String subject, Double value, String status, String error)
	{
		String sql = "INSERT INTO notification_log (ruleID, deviceID, deviceName, userID, email, subject, value, status, error)"
			+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement ps = con.prepareStatement(sql))
		{
			if (ruleID == null) ps.setNull(1, java.sql.Types.INTEGER); else ps.setInt(1, ruleID);
			ps.setString(2, deviceID);
			ps.setString(3, deviceName == null || deviceName.length() <= 20 ? deviceName : deviceName.substring(0, 20));
			ps.setString(4, r.userID);
			ps.setString(5, r.email);
			ps.setString(6, subject);
			if (value == null) ps.setNull(7, java.sql.Types.DECIMAL); else ps.setDouble(7, value);
			ps.setString(8, status);
			ps.setString(9, error == null || error.length() <= 500 ? error : error.substring(0, 500));
			ps.executeUpdate();
		}
		catch (SQLException e)
		{
			System.out.println("Notifications: could not write notification_log: " + e);
		}
	}

	// ------------------------------------------------------------------ helpers

	private static String deviceName(Connection con, String deviceID, String deviceType) throws SQLException
	{
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT deviceName FROM device WHERE deviceID = ? AND deviceType = ? LIMIT 1"))
		{
			ps.setString(1, deviceID);
			ps.setString(2, deviceType);
			try (ResultSet rs = ps.executeQuery())
			{
				if (!rs.next()) return null;
				String n = rs.getString(1);
				return n == null ? deviceID : n;
			}
		}
	}

	/** The user's role ("" if they have none), or null if there is no such user. */
	public static String userRole(String userID) throws SQLException
	{
		try (Connection con = Db.connect();
			 PreparedStatement ps = con.prepareStatement("SELECT role FROM user WHERE userID = ?"))
		{
			ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				if (!rs.next()) return null;
				String role = rs.getString(1);
				return role == null ? "" : role;
			}
		}
	}

	private static boolean userExists(Connection con, String userID) throws SQLException
	{
		try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM user WHERE userID = ?"))
		{
			ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				return rs.next();
			}
		}
	}

	static String serverName()
	{
		try
		{
			String n = Db.config().get("XCISSERVER_NAME");
			return n == null || n.isBlank() ? "XCIS" : n.trim();
		}
		catch (Exception e)
		{
			return "XCIS";
		}
	}

	static int configInt(String key, int def)
	{
		try
		{
			Map<String, String> cfg = Db.config();
			String v = cfg.get(key);
			return v == null || v.isBlank() ? def : Integer.parseInt(v.trim());
		}
		catch (Exception e)
		{
			return def;
		}
	}

	/** A DATETIME column as "yyyy-MM-dd HH:mm:ss" (the driver appends ".0"). */
	private static String time(ResultSet rs, String column) throws SQLException
	{
		String t = rs.getString(column);
		return t != null && t.endsWith(".0") ? t.substring(0, t.length() - 2) : t;
	}

	private static Object nullable(Object o)
	{
		return o == null ? JSONObject.NULL : o;
	}

	/** A trimmed string field, or def when missing, null or blank. */
	static String text(JSONObject in, String key, String def)
	{
		if (!in.has(key) || in.isNull(key)) return def;
		String s = String.valueOf(in.get(key)).trim();
		return s.isEmpty() ? def : s;
	}

	/** A numeric field given as a number or a string; def when missing; NaN when not a number. */
	static double number(JSONObject in, String key, double def)
	{
		String s = text(in, key, null);
		if (s == null) return def;
		try
		{
			return Double.parseDouble(s);
		}
		catch (NumberFormatException e)
		{
			return Double.NaN;
		}
	}

	/** A boolean field given as true/false, 1/0, Y/N or yes/no. */
	static boolean bool(JSONObject in, String key, boolean def)
	{
		String s = text(in, key, null);
		if (s == null) return def;
		s = s.toLowerCase();
		return s.equals("true") || s.equals("1") || s.equals("y") || s.equals("yes");
	}
}
