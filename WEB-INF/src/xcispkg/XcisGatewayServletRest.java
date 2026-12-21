package xcispkg;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.json.*;

/**
 * Gateway network settings (wired and WiFi) and restart, for the app's
 * Gateway Management pages.
 *
 * POST /xcisgatewayrest with {"req": ...}. The requests, checks and the
 * automatic undo are in the root-owned helper, WEB-INF/gateway/xcis-gateway;
 * this passes the request to it on stdin and returns its JSON answer. One
 * request is answered here: "addresses", the gateway's current addresses, which
 * any logged-in user may read. Everything else needs role admin.
 *
 * Login and role are checked here as well as in AuthFilter, because AuthFilter
 * may be in mode=log, where it lets every request through. The login must come
 * as an "Authorization: Bearer" token, not just the session cookie, so another
 * web site cannot make a logged-in browser send these requests.
 *
 * Request bodies can hold WiFi passwords: never log them.
 */
public class XcisGatewayServletRest extends HttpServlet
{
	private static final String[] HELPER = { "/usr/bin/sudo", "-n", "/usr/local/sbin/xcis-gateway", "api" };
	private static final int MAX_REQUEST_BYTES = 4096;
	private static final int HELPER_SECONDS = 25;

	@Override
	public void doPost(HttpServletRequest request, HttpServletResponse response)
			throws IOException, ServletException
	{
		String user = (String) request.getAttribute("xcis.user");
		String role = (String) request.getAttribute("xcis.role");
		String header = request.getHeader("Authorization");
		// A Bearer token, or the cloud's signed note (off-farm, checked by AuthFilter): either way the
		// login came in a header, which another web site can't make a browser send.
		boolean hasToken = header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)
			|| Boolean.TRUE.equals(request.getAttribute("xcis.cloud"));

		if (user == null || user.trim().isEmpty() || !hasToken)
		{
			send(response, HttpServletResponse.SC_UNAUTHORIZED, error("Not logged in"));
			return;
		}

		JSONObject obj;
		try
		{
			byte[] body = request.getInputStream().readNBytes(MAX_REQUEST_BYTES + 1);
			if (body.length > MAX_REQUEST_BYTES) throw new JSONException("too long");
			obj = new JSONObject(new String(body, StandardCharsets.UTF_8));
		}
		catch (JSONException e)
		{
			send(response, HttpServletResponse.SC_OK, error("Bad request"));
			return;
		}

		if ("addresses".equals(obj.optString("req")))
		{
			send(response, HttpServletResponse.SC_OK, addresses());
			return;
		}
		if (!"admin".equalsIgnoreCase(role))
		{
			send(response, HttpServletResponse.SC_FORBIDDEN, error("Only an admin can change the gateway"));
			return;
		}
		obj.put("user", user.trim());
		send(response, HttpServletResponse.SC_OK, callHelper(obj));
	}

	private static JSONObject addresses()
	{
		JSONObject status = callHelper(new JSONObject().put("req", "status"));
		if (!"ok".equals(status.optString("result"))) return status;
		JSONObject wired = status.getJSONObject("wired");
		JSONObject wifi = status.getJSONObject("wifi");
		return new JSONObject()
			.put("result", "ok")
			.put("wiredIP", wired.optString("address"))
			.put("wifiIP", wifi.optString("address"));
	}

	private static JSONObject callHelper(JSONObject obj)
	{
		Process process = null;
		try
		{
			process = new ProcessBuilder(HELPER).redirectError(ProcessBuilder.Redirect.DISCARD).start();
			final InputStream stdout = process.getInputStream();
			CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> {
				try { return new String(stdout.readAllBytes(), StandardCharsets.UTF_8); }
				catch (IOException e) { return ""; }
			});
			try (OutputStream stdin = process.getOutputStream())
			{
				stdin.write(obj.toString().getBytes(StandardCharsets.UTF_8));
			}
			catch (IOException e)
			{
				// The helper did not start (not installed, or no sudo rule): handled below.
			}
			String text = output.get(HELPER_SECONDS, TimeUnit.SECONDS);
			if (process.waitFor(2, TimeUnit.SECONDS) && process.exitValue() == 0)
			{
				return new JSONObject(text);
			}
			System.out.println("XcisGatewayServletRest: helper failed. Is it installed? See WEB-INF/gateway/install.sh");
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
		catch (Exception e)
		{
			System.out.println("XcisGatewayServletRest: helper problem: " + e.getClass().getSimpleName());
		}
		finally
		{
			if (process != null) process.destroy();
		}
		return error("Gateway control is not available");
	}

	private static void send(HttpServletResponse response, int status, JSONObject body) throws IOException
	{
		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store");
		PrintWriter out = response.getWriter();
		out.print(body.toString());
		out.flush();
	}

	private static JSONObject error(String text)
	{
		return new JSONObject().put("result", "error").put("text", text);
	}
}
