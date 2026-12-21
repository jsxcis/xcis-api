package xcispkg;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Off-farm access: this gateway's link to xcis.com.au, for the app's Settings > Off-farm Access page.
 * See CloudLink.
 *
 * POST /xciscloudrest with {"req": ...}:
 *   whoami                          any logged-in user: userID, role, and whether the request came off-farm
 *   status                          any logged-in user: linked or not, last check-in (admins also get who has access)
 *   link     {code, gatewayUserID?, name?}   admin: link an xcis.com.au account; it acts as gatewayUserID
 *                                    (default: the admin doing it) when it reaches this gateway from off the farm
 *   checkNow                        admin: check in now
 *   unlink   {email}                admin: remove an account's off-farm access
 *
 * Answers {"status":"ok", ...}; errors {"error":{"text":"..."}} with an HTTP status.
 * Login and role are checked here as well as in AuthFilter (which may be in log mode), and the login
 * must come as a Bearer token, as for XcisGatewayServletRest.
 */
public class XcisCloudServletRest extends HttpServlet
{
	private static final long serialVersionUID = 1L;
	private static final int MAX_REQUEST_BYTES = 4096;

	@Override
	public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException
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
			error(response, 401, "Not logged in");
			return;
		}
		user = user.trim();
		boolean admin = "admin".equalsIgnoreCase(role);

		JSONObject in;
		try
		{
			byte[] body = request.getInputStream().readNBytes(MAX_REQUEST_BYTES + 1);
			if (body.length > MAX_REQUEST_BYTES) throw new JSONException("too long");
			in = new JSONObject(new String(body, StandardCharsets.UTF_8));
		}
		catch (JSONException e)
		{
			error(response, 400, "Request body is not valid JSON");
			return;
		}

		String req = in.optString("req");
		try
		{
			if ("whoami".equals(req))
			{
				boolean viaCloud = Boolean.TRUE.equals(request.getAttribute("xcis.cloud"));
				ok(response, new JSONObject()
					.put("userID", user)
					.put("role", role == null ? "" : role)
					.put("viaCloud", viaCloud)
					.put("email", viaCloud ? String.valueOf(request.getAttribute("xcis.cloudEmail")) : "")
					.put("gatewayID", CloudLink.gatewayID() == null ? "" : CloudLink.gatewayID()));
				return;
			}
			if ("status".equals(req))
			{
				ok(response, new JSONObject().put("cloud", CloudLink.status(admin)));
				return;
			}
			if (!admin)
			{
				error(response, 403, "Only an admin can change off-farm access");
				return;
			}
			switch (req)
			{
				case "link":
				{
					String actAs = in.optString("gatewayUserID", "").trim();
					if (actAs.isEmpty()) actAs = user;
					if (!userExists(actAs))
					{
						error(response, 400, "There's no user \"" + actAs + "\" on this gateway");
						return;
					}
					JSONObject res = CloudLink.link(in.optString("code"), actAs, in.optString("name", null));
					System.out.println("XcisCloudServletRest: link done by " + user);
					ok(response, new JSONObject().put("linked", res.optJSONObject("linked")).put("cloud", CloudLink.status(true)));
					return;
				}
				case "checkNow":
					CloudLink.checkin();
					ok(response, new JSONObject().put("cloud", CloudLink.status(true)));
					return;
				case "unlink":
					CloudLink.unlink(in.optString("email"));
					System.out.println("XcisCloudServletRest: unlink done by " + user);
					ok(response, new JSONObject().put("cloud", CloudLink.status(true)));
					return;
				default:
					error(response, 400, "Unknown request");
			}
		}
		catch (CloudLink.CloudException e)
		{
			error(response, e.status, e.getMessage());
		}
		catch (SQLException e)
		{
			error(response, 500, "Database error: " + e.getMessage());
		}
	}

	private static boolean userExists(String userID) throws SQLException
	{
		try (Connection con = Db.connect();
			PreparedStatement ps = con.prepareStatement("SELECT 1 FROM user WHERE userID = ?"))
		{
			ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				return rs.next();
			}
		}
	}

	private static void ok(HttpServletResponse response, JSONObject body) throws IOException
	{
		send(response, 200, body.put("status", "ok"));
	}

	private static void error(HttpServletResponse response, int status, String message) throws IOException
	{
		send(response, status, new JSONObject().put("error", new JSONObject().put("text", message)));
	}

	private static void send(HttpServletResponse response, int status, JSONObject body) throws IOException
	{
		response.setStatus(status);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		try (PrintWriter out = response.getWriter())
		{
			out.print(body.toString());
		}
	}
}
