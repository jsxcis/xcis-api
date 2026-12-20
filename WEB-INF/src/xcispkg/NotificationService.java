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
 * Notification rules (tables notification_rule, notification_state, notification_log
 * and notification_user; see WEB-INF/sql/notifications.sql) and the check that
 * emails or texts users when a device reading crosses a rule's threshold.
 *
 * A rule watches one reading (e.g. Tank level) on one device or on every
 * device of that type, and notifies either one user or all users, by email,
 * SMS or both. Each breach is sent once; it can be sent again only after the
 * reading recovers past threshold +/- rearmMargin, or every repeatHours if the
 * rule asks for reminders.
 *
 * SMS goes only to users who have turned it on for themselves (notification_user.smsOptIn)
 * and have a valid mobile number, and at most NOTIFY_SMS_DAILY_LIMIT texts a user a day.
 * See SmsService for the ClickSend settings.
 *
 * Optional settings in XCIS_CONFIG.txt (see Db):
 *   NOTIFY_STALE_HOURS      ignore readings older than this (default 24; 0 = never ignore)
 *   NOTIFY_SMS_DAILY_LIMIT  texts per user per day, counting from midnight (default 10; 0 = no limit)
 */
public final class NotificationService
{
	/** Wait this long before retrying a breach whose emails all failed to send. */
	private static final int RETRY_FAILED_MINUTES = 15;
	private static final int MAX_REPEAT_HOURS = 24 * 30;
	private static final int DEFAULT_SMS_DAILY_LIMIT = 10;

	static final String EMAIL = "EMAIL";
	static final String SMS = "SMS";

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
		+ " r.rearmMargin, r.repeatHours, r.allUsers, r.userID, r.sendEmail, r.sendSms, r.enabled, r.createdBy, r.createdAt, r.updatedAt,"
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
		o.put("sendEmail", rs.getBoolean("sendEmail"));
		o.put("sendSms", rs.getBoolean("sendSms"));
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
	 * Non-admins may only create and change rules that notify themselves.
	 * sendEmail / sendSms default to email only for a new rule, and to the rule's
	 * current choice when an update leaves them out.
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
		Boolean sendEmailIn = in.has("sendEmail") && !in.isNull("sendEmail") ? bool(in, "sendEmail", true) : null;
		Boolean sendSmsIn = in.has("sendSms") && !in.isNull("sendSms") ? bool(in, "sendSms", false) : null;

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
			if (ruleID > 0) checkCanEdit(con, ruleID, user, admin);
			boolean[] current = ruleID > 0 && (sendEmailIn == null || sendSmsIn == null)
				? channels(con, ruleID) : new boolean[] { true, false };
			boolean sendEmail = sendEmailIn != null ? sendEmailIn : current[0];
			boolean sendSms = sendSmsIn != null ? sendSmsIn : current[1];
			if (!sendEmail && !sendSms) throw new RequestException(400, "Choose email, SMS or both");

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
				String sql = "UPDATE notification_rule SET ruleName = ?, deviceType = ?, deviceID = ?, metric = ?,"
					+ " operator = ?, threshold = ?, rearmMargin = ?, repeatHours = ?, allUsers = ?, userID = ?,"
					+ " sendEmail = ?, sendSms = ?, enabled = ? WHERE ruleID = ?";
				try (PreparedStatement ps = con.prepareStatement(sql))
				{
					int i = bindRule(ps, ruleName, metric, deviceID, operator, threshold, rearmMargin,
						repeatHours, allUsers, targetUser, sendEmail, sendSms, enabled);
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
					+ " threshold, rearmMargin, repeatHours, allUsers, userID, sendEmail, sendSms, enabled, createdBy)"
					+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
				try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS))
				{
					int i = bindRule(ps, ruleName, metric, deviceID, operator, threshold, rearmMargin,
						repeatHours, allUsers, targetUser, sendEmail, sendSms, enabled);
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
			String userID, boolean sendEmail, boolean sendSms, boolean enabled) throws SQLException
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
		ps.setBoolean(i++, sendEmail);
		ps.setBoolean(i++, sendSms);
		ps.setBoolean(i++, enabled);
		return i;
	}

	/** {sendEmail, sendSms} of a saved rule. */
	private static boolean[] channels(Connection con, int ruleID) throws SQLException
	{
		try (PreparedStatement ps = con.prepareStatement(
				"SELECT sendEmail, sendSms FROM notification_rule WHERE ruleID = ?"))
		{
			ps.setInt(1, ruleID);
			try (ResultSet rs = ps.executeQuery())
			{
				return rs.next() ? new boolean[] { rs.getBoolean(1), rs.getBoolean(2) } : new boolean[] { true, false };
			}
		}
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

	/** Recent emails and texts, newest first. Non-admins see only those sent to them. */
	public static JSONArray getLog(int limit, String user, boolean admin) throws SQLException
	{
		limit = Math.max(1, Math.min(500, limit));
		String sql = "SELECT logID, ruleID, deviceID, deviceName, userID, channel, email, mobile, subject, value,"
			+ " status, error, sentAt"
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
					o.put("channel", rs.getString("channel"));
					o.put("email", nullable(rs.getString("email")));
					o.put("mobile", nullable(rs.getString("mobile")));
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
				log(con, null, null, null, r, EMAIL, subject, null, "SENT", null);
				return r.email;
			}
			catch (Exception e)
			{
				log(con, null, null, null, r, EMAIL, subject, null, "FAILED", e.toString());
				throw new RequestException(502, "Could not send email to " + r.email + ": " + e.getMessage());
			}
		}
	}

	// ------------------------------------------------------------------ SMS

	/**
	 * The user's own SMS settings: their mobile as saved and in the form it is texted to,
	 * whether they have turned texts on, today's count against the daily limit, and whether
	 * this gateway has ClickSend set up.
	 */
	public static JSONObject smsSettings(String user) throws SQLException, RequestException
	{
		try (Connection con = Db.connect())
		{
			Recipient r = recipient(con, user);
			JSONObject o = new JSONObject();
			o.put("mobile", nullable(r.mobileEntered));
			o.put("smsNumber", nullable(r.mobile));
			o.put("mobileValid", r.mobile != null);
			o.put("smsOptIn", r.smsOptIn);
			o.put("smsOptInAt", nullable(r.smsOptInAt));
			o.put("dailyLimit", smsDailyLimit());
			o.put("sentToday", smsSentToday(con, user));
			o.put("configured", SmsService.isConfigured());
			return o;
		}
	}

	/**
	 * Turns texts on or off for the logged-in user. Only users themselves can do this, so
	 * nobody is texted without having agreed to it. Turning on needs a valid mobile number.
	 */
	public static JSONObject saveSmsSettings(String user, JSONObject in) throws SQLException, RequestException
	{
		if (!in.has("smsOptIn")) throw new RequestException(400, "smsOptIn is required");
		boolean optIn = bool(in, "smsOptIn", false);
		try (Connection con = Db.connect())
		{
			Recipient r = recipient(con, user);
			if (optIn && r.mobile == null)
			{
				throw new RequestException(400, r.mobileEntered == null
					? "Add your mobile number to your account first"
					: "Your mobile number " + r.mobileEntered + " isn't a valid mobile number. Fix it in your account first");
			}
			// smsOptInAt records when texts were turned on, for the record of consent.
			try (PreparedStatement ps = con.prepareStatement(
					"INSERT INTO notification_user (userID, smsOptIn, smsOptInAt) VALUES (?, ?, IF(?, NOW(), NULL))"
					+ " ON DUPLICATE KEY UPDATE smsOptInAt = IF(VALUES(smsOptIn), IF(smsOptIn, smsOptInAt, NOW()), NULL),"
					+ " smsOptIn = VALUES(smsOptIn)"))
			{
				ps.setString(1, user);
				ps.setBoolean(2, optIn);
				ps.setBoolean(3, optIn);
				ps.executeUpdate();
			}
			System.out.println("Notifications: " + user + " turned SMS " + (optIn ? "on" : "off"));
		}
		return smsSettings(user);
	}

	/** Texts the user a test message to check their number and the ClickSend settings. Returns the number. */
	public static String sendTestSms(String user) throws SQLException, RequestException
	{
		if (!SmsService.isConfigured()) throw new RequestException(400, "SMS isn't set up on this gateway yet");
		try (Connection con = Db.connect())
		{
			Recipient r = recipient(con, user);
			if (r.mobile == null)
			{
				throw new RequestException(400, r.mobileEntered == null
					? "Add your mobile number to your account first"
					: "Your mobile number " + r.mobileEntered + " isn't a valid mobile number");
			}
			int limit = smsDailyLimit();
			if (limit > 0 && smsSentToday(con, user) >= limit)
			{
				throw new RequestException(429, "You've had the daily limit of " + limit + " texts today");
			}
			String text = SmsService.plain("[XCIS " + serverName() + "] Test text from XCIS notifications."
				+ (r.smsOptIn ? " Notification texts will reach you on this number."
					: " Turn on texts in Notifications to get alerts by SMS."));
			try
			{
				SmsService.send(r.mobile, text);
				log(con, null, null, null, r, SMS, text, null, "SENT", null);
				return r.mobile;
			}
			catch (Exception e)
			{
				log(con, null, null, null, r, SMS, text, null, "FAILED", e.getMessage());
				throw new RequestException(502, "Could not send the text: " + e.getMessage());
			}
		}
	}

	/** Texts per user per day; 0 = no limit. */
	static int smsDailyLimit()
	{
		return Math.max(0, configInt("NOTIFY_SMS_DAILY_LIMIT", DEFAULT_SMS_DAILY_LIMIT));
	}

	/** Texts sent to the user since midnight (gateway time), test texts included. */
	private static int smsSentToday(Connection con, String userID) throws SQLException
	{
		try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM notification_log"
				+ " WHERE userID = ? AND channel = 'SMS' AND status = 'SENT' AND sentAt >= CURDATE()"))
		{
			ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				rs.next();
				return rs.getInt(1);
			}
		}
	}

	/** One user, who must exist. */
	private static Recipient recipient(Connection con, String userID) throws SQLException, RequestException
	{
		for (Recipient r : recipients(con, false, userID)) return r;
		throw new RequestException(404, "No user with userID " + userID);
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
		boolean sendEmail;
		boolean sendSms;
	}

	private static final class Recipient
	{
		String userID;
		String userName;
		String email;
		/** The mobile as saved on the account, and in E.164 form (null if it isn't a valid number). */
		String mobileEntered;
		String mobile;
		boolean smsOptIn;
		String smsOptInAt;

		String displayName()
		{
			return userName != null && !userName.isBlank() ? userName : userID;
		}
	}

	/**
	 * Checks every enabled rule against the current device readings and notifies
	 * any new breaches. Called by NotificationScheduler; returns emails and texts sent.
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
			+ " repeatHours, allUsers, userID, sendEmail, sendSms FROM notification_rule WHERE enabled = 1";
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
				r.sendEmail = rs.getBoolean("sendEmail");
				r.sendSms = rs.getBoolean("sendSms");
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
		// After a send that failed for everyone (every email and text), wait before trying again.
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

	/** Returns {emails and texts sent, emails and texts attempted}. */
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

		// The text: the subject line with the reading time, e.g.
		// "[XCIS Pymble] Pool tank level is 18% (below 20%) at 14:05".
		String smsText = null;
		if (rule.sendSms)
		{
			String at = readingTime != null && readingTime.length() >= 16 ? " at " + readingTime.substring(11, 16) : "";
			smsText = SmsService.plain(subject + at + (metric.band != null ? ". A guide only: follow the product label." : ""));
		}
		int smsLimit = smsDailyLimit();

		List<Recipient> recipients = recipients(con, rule.allUsers, rule.userID);
		int sent = 0;
		int attempted = 0;
		EmailService email = new EmailService();
		for (Recipient r : recipients)
		{
			if (rule.sendSms)
			{
				int[] s = textRecipient(con, rule, r, deviceID, deviceName, smsText, logged, smsLimit);
				sent += s[0];
				attempted += s[1];
			}
			if (!rule.sendEmail) continue;
			if (r.email == null)
			{
				// All-users emails skip accounts without an address rather than logging each one.
				if (!rule.allUsers)
				{
					log(con, rule.ruleID, deviceID, deviceName, r, EMAIL, subject, logged, "SKIPPED", "User has no email address");
				}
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
				log(con, rule.ruleID, deviceID, deviceName, r, EMAIL, subject, logged, "SENT", null);
				sent++;
			}
			catch (Exception e)
			{
				System.out.println("Notifications: email to " + r.email + " failed: " + e);
				log(con, rule.ruleID, deviceID, deviceName, r, EMAIL, subject, logged, "FAILED", e.toString());
			}
		}
		if (recipients.isEmpty())
		{
			System.out.println("Notifications: rule " + rule.ruleID + " has no one to notify");
		}
		return new int[] { sent, attempted };
	}

	/**
	 * Texts one recipient if they have turned texts on, have a valid number and are under
	 * today's limit; otherwise logs why not. Returns {sent, attempted}.
	 */
	private static int[] textRecipient(Connection con, Rule rule, Recipient r, String deviceID, String deviceName,
			String text, double logged, int limit) throws SQLException
	{
		String skip = null;
		if (!r.smsOptIn)
		{
			// An all-users rule texts only those who have turned texts on; say so for a one-user rule.
			if (rule.allUsers) return new int[] { 0, 0 };
			skip = "User hasn't turned on texts";
		}
		else if (r.mobile == null)
		{
			skip = r.mobileEntered == null ? "User has no mobile number" : "Mobile number isn't valid";
		}
		else if (!SmsService.isConfigured())
		{
			skip = "SMS isn't set up on this gateway";
		}
		else if (limit > 0 && smsSentToday(con, r.userID) >= limit)
		{
			skip = "Daily limit of " + limit + " texts reached";
		}
		if (skip != null)
		{
			log(con, rule.ruleID, deviceID, deviceName, r, SMS, text, logged, "SKIPPED", skip);
			return new int[] { 0, 0 };
		}
		try
		{
			SmsService.send(r.mobile, text);
			log(con, rule.ruleID, deviceID, deviceName, r, SMS, text, logged, "SENT", null);
			return new int[] { 1, 1 };
		}
		catch (Exception e)
		{
			System.out.println("Notifications: SMS to " + r.userID + " (" + SmsService.masked(r.mobile) + ") failed: "
				+ e.getMessage());
			log(con, rule.ruleID, deviceID, deviceName, r, SMS, text, logged, "FAILED", e.getMessage());
			return new int[] { 0, 1 };
		}
	}

	/** One user, or every user when allUsers. email and mobile are null when the user has none. */
	private static List<Recipient> recipients(Connection con, boolean allUsers, String userID) throws SQLException
	{
		List<Recipient> list = new ArrayList<>();
		String sql = "SELECT u.userID, u.userName, u.email, u.mobile, n.smsOptIn, n.smsOptInAt"
			+ " FROM user u LEFT JOIN notification_user n ON n.userID = u.userID"
			+ (allUsers ? " WHERE u.userID IS NOT NULL" : " WHERE u.userID = ?");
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
					String m = rs.getString("mobile");
					r.mobileEntered = m == null || m.isBlank() ? null : m.trim();
					r.mobile = SmsService.normalise(r.mobileEntered);
					r.smsOptIn = rs.getBoolean("smsOptIn");
					r.smsOptInAt = time(rs, "smsOptInAt");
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

	/** channel EMAIL records the address and subject; SMS records the number and the text. */
	private static void log(Connection con, Integer ruleID, String deviceID, String deviceName, Recipient r,
			String channel, String subject, Double value, String status, String error)
	{
		boolean sms = SMS.equals(channel);
		String number = r.mobile != null ? r.mobile : r.mobileEntered;
		String sql = "INSERT INTO notification_log (ruleID, deviceID, deviceName, userID, channel, email, mobile, subject,"
			+ " value, status, error) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement ps = con.prepareStatement(sql))
		{
			if (ruleID == null) ps.setNull(1, java.sql.Types.INTEGER); else ps.setInt(1, ruleID);
			ps.setString(2, deviceID);
			ps.setString(3, deviceName == null || deviceName.length() <= 20 ? deviceName : deviceName.substring(0, 20));
			ps.setString(4, r.userID);
			ps.setString(5, channel);
			ps.setString(6, sms ? null : r.email);
			ps.setString(7, !sms || number == null ? null : number.length() <= 20 ? number : number.substring(0, 20));
			ps.setString(8, subject == null || subject.length() <= 200 ? subject : subject.substring(0, 200));
			if (value == null) ps.setNull(9, java.sql.Types.DECIMAL); else ps.setDouble(9, value);
			ps.setString(10, status);
			ps.setString(11, error == null || error.length() <= 500 ? error : error.substring(0, 500));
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
