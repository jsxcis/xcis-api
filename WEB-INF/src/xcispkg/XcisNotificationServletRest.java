package xcispkg;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.io.IOUtils;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * /xcisnotificationrest - manage email and SMS notifications. POST (or GET) a JSON body with "req":
 *
 *   {"req":"metrics"}                   readings that can be watched, e.g. Tank level 0-100%
 *   {"req":"list"}                      rules (admins: all; others: their own + all-users rules)
 *   {"req":"get", "ruleID":3}
 *   {"req":"save", "ruleName":"Pool low", "deviceType":"Tank", "deviceID":"4", "metric":"level",
 *    "operator":"BELOW", "threshold":20, "rearmMargin":2, "repeatHours":0,
 *    "allUsers":false, "userID":"pete", "sendEmail":true, "sendSms":false, "enabled":true}
 *                                       creates a rule; include "ruleID" to update one.
 *                                       deviceID omitted/"" = every Tank. allUsers needs admin.
 *   {"req":"delete", "ruleID":3}
 *   {"req":"log", "limit":100}          emails and texts sent (admins: all; others: their own)
 *   {"req":"test"}                      emails the logged-in user a test message
 *   {"req":"testSms"}                   texts the logged-in user a test message
 *   {"req":"smsSettings"}               the logged-in user's mobile, SMS opt-in and today's texts
 *   {"req":"saveSmsSettings", "smsOptIn":true}
 *                                       turns texts on or off for the logged-in user only
 *   {"req":"check"}                     admin: check readings now instead of waiting
 *
 * Login works like the other endpoints: AuthFilter checks the session (cookie or Bearer token).
 * While AuthFilter is in mode=log, a request without a session uses "currentUserID" from the
 * body (as XcisGaugeAiRest does with "userID"). Errors are {"error":{"text":"..."}} with a
 * 4xx/5xx status.
 */
public class XcisNotificationServletRest extends HttpServlet
{
	@Override
	public void doPost(HttpServletRequest request, HttpServletResponse response)
			throws IOException, ServletException
	{
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		PrintWriter out = response.getWriter();

		JSONObject in;
		try
		{
			String body = IOUtils.toString(request.getInputStream(), StandardCharsets.UTF_8);
			in = body == null || body.isBlank() ? new JSONObject() : new JSONObject(body);
		}
		catch (JSONException e)
		{
			error(response, out, 400, "Request body is not valid JSON");
			return;
		}
		String req = NotificationService.text(in, "req", "list");

		// Login is handled by AuthFilter, the same as every other endpoint. When logged in,
		// AuthFilter puts the session's user and role in these attributes.
		String user = (String) request.getAttribute("xcis.user");
		String role = (String) request.getAttribute("xcis.role");
		if (user == null)
		{
			// No session. Only reachable while AuthFilter is in mode=log; in enforce mode
			// the filter rejects the request first. Same fallback as XcisGaugeAiRest: take
			// the caller from the body ("currentUserID", or "userID" except on save, where
			// userID is the recipient) and look up their role. Remove once enforcing.
			user = NotificationService.text(in, "currentUserID", null);
			if (user == null && !"save".equals(req)) user = NotificationService.text(in, "userID", null);
			try
			{
				role = user == null ? null : NotificationService.userRole(user);
			}
			catch (Exception e)
			{
				error(response, out, 500, "Server error: " + e.getMessage());
				return;
			}
			if (role == null)
			{
				error(response, out, 401, "Not logged in");
				return;
			}
			System.out.println("XcisNotificationServletRest no logged-in user; using body user " + user);
		}
		boolean admin = "admin".equalsIgnoreCase(role);

		try
		{
			JSONObject result = new JSONObject();
			switch (req)
			{
				case "metrics":
					result.put("metrics", NotificationMetrics.toJSON());
					break;
				case "list":
					result.put("notifications", NotificationService.listRules(user, admin));
					break;
				case "get":
					result.put("notification", NotificationService.getRule(ruleID(in), user, admin));
					break;
				case "save":
					result.put("notification", NotificationService.saveRule(in, user, admin));
					break;
				case "delete":
					NotificationService.deleteRule(ruleID(in), user, admin);
					result.put("deleted", ruleID(in));
					break;
				case "log":
					result.put("log", NotificationService.getLog(
						(int) NotificationService.number(in, "limit", 100), user, admin));
					break;
				case "test":
					result.put("sentTo", NotificationService.sendTestEmail(user));
					break;
				case "testSms":
					result.put("sentTo", NotificationService.sendTestSms(user));
					break;
				case "smsSettings":
					result.put("sms", NotificationService.smsSettings(user));
					break;
				case "saveSmsSettings":
					result.put("sms", NotificationService.saveSmsSettings(user, in));
					break;
				case "check":
					if (!admin) throw new NotificationService.RequestException(403, "Admin role required");
					result.put("sent", NotificationService.checkAll());
					break;
				default:
					throw new NotificationService.RequestException(400, "Unknown req \"" + req + "\"");
			}
			result.put("status", "ok");
			response.setStatus(200);
			out.print(result.toString());
		}
		catch (NotificationService.RequestException e)
		{
			error(response, out, e.status, e.getMessage());
		}
		catch (Exception e)
		{
			System.out.println("XcisNotificationServletRest " + req + " failed for " + user + ": " + e);
			e.printStackTrace();
			error(response, out, 500, "Server error: " + e.getMessage());
		}
		out.flush();
	}

	/** Same body-based API as the other xcis-api servlets, which also accept GET. */
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
			throws IOException, ServletException
	{
		doPost(request, response);
	}

	private static int ruleID(JSONObject in) throws NotificationService.RequestException
	{
		double id = NotificationService.number(in, "ruleID", 0);
		if (Double.isNaN(id) || id < 1 || id != Math.rint(id))
		{
			throw new NotificationService.RequestException(400, "ruleID is required");
		}
		return (int) id;
	}

	private static void error(HttpServletResponse response, PrintWriter out, int status, String message)
	{
		response.setStatus(status);
		JSONObject text = new JSONObject();
		text.put("text", message == null ? "Error" : message);
		out.print(new JSONObject().put("error", text).toString());
		out.flush();
	}
}
