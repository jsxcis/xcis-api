package xcispkg;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sends text messages through ClickSend (POST https://rest.clicksend.com/v3/sms/send).
 *
 * Settings, in /opt/tomcat/bin/setenv.sh like the SMTP ones:
 *   CLICKSEND_USERNAME  the ClickSend account username
 *   CLICKSEND_API_KEY   the API key from ClickSend's API Credentials page
 *   CLICKSEND_FROM      optional sender: a dedicated number, or an alphanumeric sender ID
 *                       registered with ACMA. Leave unset to use ClickSend's shared numbers.
 */
public final class SmsService
{
	/** One standard SMS: longer texts are cut so each notification costs a single message. */
	public static final int MAX_LENGTH = 160;

	private static final URI SEND_URL = URI.create("https://rest.clicksend.com/v3/sms/send");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	private SmsService() { }

	/** True when the ClickSend username and API key are set. */
	public static boolean isConfigured()
	{
		return !blank(System.getenv("CLICKSEND_USERNAME")) && !blank(System.getenv("CLICKSEND_API_KEY"));
	}

	/**
	 * Sends one text to an E.164 number (see {@link #normalise}). Returns ClickSend's message ID,
	 * or null if it didn't give one. Throws IOException with a readable reason if it wasn't accepted.
	 */
	public static String send(String to, String text) throws IOException
	{
		if (!isConfigured())
		{
			throw new IOException("SMS isn't set up on this gateway (CLICKSEND_USERNAME and CLICKSEND_API_KEY)");
		}
		JSONObject message = new JSONObject().put("to", to).put("body", text).put("source", "xcis");
		String from = System.getenv("CLICKSEND_FROM");
		if (!blank(from)) message.put("from", from.trim());
		String payload = new JSONObject().put("messages", new JSONArray().put(message)).toString();
		String credentials = System.getenv("CLICKSEND_USERNAME").trim() + ":" + System.getenv("CLICKSEND_API_KEY").trim();

		HttpRequest request = HttpRequest.newBuilder(SEND_URL)
			.timeout(Duration.ofSeconds(20))
			.header("Content-Type", "application/json")
			.header("Accept", "application/json")
			.header("Authorization", "Basic "
				+ Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8)))
			.POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
			.build();
		HttpResponse<String> response;
		try
		{
			response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
			throw new IOException("Interrupted while sending the SMS");
		}

		JSONObject json = null;
		try
		{
			json = new JSONObject(response.body());
		}
		catch (Exception e)
		{
			// Not JSON: the HTTP status below is all there is to go on.
		}
		if (response.statusCode() / 100 != 2)
		{
			String reason = json == null ? "" : json.optString("response_msg", json.optString("response_code", ""));
			throw new IOException("ClickSend refused the SMS (HTTP " + response.statusCode() + ")"
				+ (reason.isBlank() ? "" : ": " + reason));
		}
		// Each message in the reply has its own status, e.g. SUCCESS or INVALID_RECIPIENT.
		JSONObject data = json == null ? null : json.optJSONObject("data");
		JSONArray messages = data == null ? null : data.optJSONArray("messages");
		JSONObject sent = messages == null ? null : messages.optJSONObject(0);
		if (sent == null) return null;
		String status = sent.optString("status", "");
		if (!status.isBlank() && !"SUCCESS".equalsIgnoreCase(status))
		{
			throw new IOException("ClickSend didn't send the SMS: " + status);
		}
		String id = sent.optString("message_id", "");
		return id.isBlank() ? null : id;
	}

	/**
	 * A mobile number in E.164 form for ClickSend, or null if it isn't one. Australian numbers
	 * may be written 0412 345 678, 412 345 678, 61412345678 or +61 412 345 678; other countries
	 * need the + form.
	 */
	public static String normalise(String mobile)
	{
		if (mobile == null) return null;
		String s = mobile.trim();
		String digits = s.replaceAll("[^0-9]", "");
		if (s.startsWith("+"))
		{
			if (digits.startsWith("610")) digits = "61" + digits.substring(3); // +61 0412 ...
			return digits.length() >= 8 && digits.length() <= 15 ? "+" + digits : null;
		}
		if (digits.length() == 10 && digits.startsWith("04")) return "+61" + digits.substring(1);
		if (digits.length() == 9 && digits.startsWith("4")) return "+61" + digits;
		if (digits.length() == 11 && digits.startsWith("614")) return "+" + digits;
		return null;
	}

	/** The number with all but its last 3 digits hidden, for server logs. */
	public static String masked(String number)
	{
		if (number == null) return "(none)";
		String digits = number.replaceAll("[^0-9]", "");
		return digits.length() <= 3 ? "***" : "***" + digits.substring(digits.length() - 3);
	}

	/**
	 * The text in plain characters a phone sends as a standard SMS. A single character outside
	 * that set (such as the degree sign) would make the whole text use a format that fits only
	 * 70 characters a message. Cut to MAX_LENGTH.
	 */
	public static String plain(String text)
	{
		String s = text
			.replace("°C", "C").replace("°", " deg")
			.replace('–', '-').replace('—', '-')
			.replace('‘', '\'').replace('’', '\'')
			.replace('“', '"').replace('”', '"')
			.replace("…", "...");
		StringBuilder out = new StringBuilder(s.length());
		for (char c : s.toCharArray())
		{
			out.append(c >= 32 && c < 127 || c == '\n' ? c : '?');
		}
		s = out.toString().trim();
		return s.length() <= MAX_LENGTH ? s : s.substring(0, MAX_LENGTH - 3).trim() + "...";
	}

	private static boolean blank(String s)
	{
		return s == null || s.isBlank();
	}
}
