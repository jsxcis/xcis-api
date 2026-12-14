package xcispkg;

import java.io.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.apache.commons.io.IOUtils;
import org.json.*;

/**
 * Emails a CSV file (built by the app from a history page) to the logged-in
 * user's own email address, as an attachment.
 *
 * POST /xcisemailcsvrest
 *   {"fileName": "Tank1-history-2026-12-01-to-2026-12-07.csv",
 *    "subject":  "Tank1 history",
 *    "csv":      "Date,Level\n..."}
 *
 * Answers {"result":"sent","email":"j***@example.com"} or {"result":"error","text":"..."}.
 *
 * The address always comes from the user table for the session's user (the
 * "xcis.user" attribute set by AuthFilter), never from the request, so this
 * cannot be used to send mail to anyone else.
 */
public class XcisEmailCsvServletRest extends HttpServlet
{
	/** Largest CSV accepted, in characters (about 5 MB). */
	private static final int MAX_CSV_CHARS = 5 * 1024 * 1024;

	@Override
	public void doPost(HttpServletRequest request, HttpServletResponse response)
			throws IOException, ServletException
	{
		JSONObject result;
		try
		{
			String jsonString = IOUtils.toString(request.getInputStream(), "UTF-8");
			result = handle(new JSONObject(jsonString), (String) request.getAttribute("xcis.user"));
		}
		catch (JSONException e)
		{
			System.out.println("XcisEmailCsvServletRest bad request JSON: " + e.getMessage());
			result = error("Bad request");
		}

		response.setStatus(200);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		PrintWriter out = response.getWriter();
		out.print(result.toString());
		out.flush();
		out.close();
	}

	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
			throws IOException, ServletException
	{
		doPost(request, response);
	}

	private JSONObject handle(JSONObject obj, String sessionUser)
	{
		if (sessionUser == null || sessionUser.trim().isEmpty())
		{
			// Only reachable while AuthFilter is in mode=log.
			return error("Not logged in");
		}
		String userID = sessionUser.trim();

		String csv = obj.optString("csv", "");
		if (csv.isEmpty()) return error("No data to send");
		if (csv.length() > MAX_CSV_CHARS) return error("The file is too large to email");

		String fileName = safeFileName(obj.optString("fileName", "history.csv"));
		String subject = oneLine(obj.optString("subject", "History export"));
		if (subject.length() > 150) subject = subject.substring(0, 150);

		String email;
		API api = new API();
		try
		{
			email = api.findEmailByUserID(userID);
		}
		finally
		{
			api.close();
		}
		if (email == null || email.trim().isEmpty())
		{
			return error("Your account has no email address. Add one on the Account page.");
		}
		email = email.trim();

		try
		{
			new EmailService().sendCsvEmail(email, subject,
				"Attached is " + fileName + ", exported from Gauge.\n", fileName, csv);
		}
		catch (RuntimeException e)
		{
			System.out.println("XcisEmailCsvServletRest send failed for " + userID + ": " + e.getMessage());
			return error("The email could not be sent");
		}

		System.out.println("XcisEmailCsvServletRest sent " + fileName + " (" + csv.length() + " chars) to user " + userID);
		JSONObject ok = new JSONObject();
		ok.put("result", "sent");
		ok.put("email", mask(email));
		return ok;
	}

	/** Letters, digits, dot, dash and underscore only; always ends in .csv. */
	private static String safeFileName(String name)
	{
		String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
		if (safe.length() > 100) safe = safe.substring(0, 100);
		if (safe.isEmpty() || safe.startsWith(".")) safe = "history" + safe;
		if (!safe.toLowerCase().endsWith(".csv")) safe += ".csv";
		return safe;
	}

	private static String oneLine(String s)
	{
		return s.replaceAll("[\\r\\n\\t]+", " ").trim();
	}

	/** "jonathan@example.com" -> "j***@example.com", for the app's confirmation message. */
	private static String mask(String email)
	{
		int at = email.indexOf('@');
		if (at <= 1) return email;
		return email.charAt(0) + "***" + email.substring(at);
	}

	private static JSONObject error(String text)
	{
		JSONObject e = new JSONObject();
		e.put("result", "error");
		e.put("text", text);
		return e;
	}
}
