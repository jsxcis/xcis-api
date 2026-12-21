package xcispkg;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Requires a logged-in session for every xcis-api endpoint except the ones
 * needed to log in or reset a password, and an admin role for user management.
 *
 * A client is logged in if it sends either
 *   - the JSESSIONID cookie set at login, or
 *   - "Authorization: Bearer <token>" with the token returned by /xcisloginrest, or
 *   - (off the farm, through gauge.xcis.com.au) the cloud's signed note in X-Xcis-Cloud-Assertion,
 *     naming the user on this gateway; see CloudAssertion. A bad note is always refused, even in log mode.
 *
 * web.xml init-params:
 *   mode            "enforce" (reject) or "log" (allow but log what would be rejected)
 *   allowedOrigins  comma-separated list of browser origins allowed to call the API
 *                   from another host (CORS), e.g. "http://localhost:4200,capacitor://localhost".
 *                   Leave empty when the admin UI is served from the same Tomcat.
 */
public class AuthFilter implements Filter
{
	/** Endpoints that must work without being logged in. */
	private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
		"/xcisloginrest",
		"/xcislogoutrest",
		"/xcisforgotpasswordrest",
		"/xcisconfirmpasswordresetrest",
		"/reset-password",
		"/reset-password.jsp"
	));

	/** Endpoints that need role "admin". */
	private static final Set<String> ADMIN_PATHS = new HashSet<>(Arrays.asList(
		"/xcisuserdatarest",
		"/xcisregisterrest"
	));

	private static final String REGISTER_PATH = "/xcisregisterrest";
	/** Used only if web.xml has no session-timeout; matches web.xml's 1440 minutes. */
	private static final int DEFAULT_SESSION_TIMEOUT_MINUTES = 24 * 60;

	private boolean enforce = true;
	private Set<String> allowedOrigins = new HashSet<>();

	@Override
	public void init(FilterConfig config)
	{
		String mode = config.getInitParameter("mode");
		enforce = !"log".equalsIgnoreCase(mode == null ? "" : mode.trim());
		String origins = config.getInitParameter("allowedOrigins");
		if (origins != null)
		{
			for (String o : origins.split(","))
			{
				if (!o.isBlank()) allowedOrigins.add(o.trim());
			}
		}
		System.out.println("AuthFilter: mode=" + (enforce ? "enforce" : "log") + ", allowedOrigins=" + allowedOrigins);
	}

	@Override
	public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
			throws IOException, ServletException
	{
		HttpServletRequest request = (HttpServletRequest) req;
		HttpServletResponse response = (HttpServletResponse) res;

		applyCors(request, response);
		if ("OPTIONS".equalsIgnoreCase(request.getMethod()))
		{
			response.setStatus(HttpServletResponse.SC_NO_CONTENT);
			return;
		}

		String path = request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());

		String note = request.getHeader(CloudAssertion.HEADER);
		if (note != null)
		{
			CloudAssertion.Claims c = CloudAssertion.verify(note);
			String cloudRole = c == null ? null : userRole(c.user());
			if (cloudRole == null)
			{
				if (c != null) System.out.println("AuthFilter: off-farm request for unknown user " + c.user() + " refused");
				response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
				response.setContentType("application/json");
				response.getWriter().print("{\"error\":{\"text\":\"Off-farm login not accepted by the gateway\"}}");
				return;
			}
			if (ADMIN_PATHS.contains(path) && !"admin".equalsIgnoreCase(cloudRole))
			{
				reject(request, response, HttpServletResponse.SC_FORBIDDEN, "Admin role required", path, c.user());
				if (enforce) return;
			}
			request.setAttribute("xcis.user", c.user());
			request.setAttribute("xcis.role", cloudRole);
			request.setAttribute("xcis.cloud", Boolean.TRUE);
			request.setAttribute("xcis.cloudEmail", c.email());
			chain.doFilter(request, response);
			return;
		}

		if (!isProtected(path))
		{
			chain.doFilter(request, response);
			return;
		}

		HttpSession session = resolveSession(request);
		String user = session == null ? null : (String) session.getAttribute("user");
		String role = session == null ? null : (String) session.getAttribute("role");

		if (user == null && REGISTER_PATH.equals(path) && noUsersExist())
		{
			// First-time setup: allow creating the first admin account.
			chain.doFilter(request, response);
			return;
		}

		if (user == null)
		{
			reject(request, response, HttpServletResponse.SC_UNAUTHORIZED, "Not logged in", path, null);
			if (enforce) return;
		}
		else if (ADMIN_PATHS.contains(path) && !"admin".equalsIgnoreCase(role))
		{
			reject(request, response, HttpServletResponse.SC_FORBIDDEN, "Admin role required", path, user);
			if (enforce) return;
		}

		if (user != null)
		{
			request.setAttribute("xcis.user", user);
			request.setAttribute("xcis.role", role);
		}
		chain.doFilter(request, response);
	}

	/** Everything ending in "rest" plus the CGI programs, except the public login/reset endpoints. */
	private static boolean isProtected(String path)
	{
		if (PUBLIC_PATHS.contains(path)) return false;
		return path.endsWith("rest") || path.startsWith("/cgi-bin/");
	}

	private static HttpSession resolveSession(HttpServletRequest request)
	{
		String header = request.getHeader("Authorization");
		if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7))
		{
			HttpSession session = SessionRegistry.find(header.substring(7));
			if (session != null)
			{
				// Token requests don't refresh the session's last-access time the way
				// cookie requests do, so extend the timeout to keep it sliding. Uses the
				// same timeout as cookie sessions (web.xml session-timeout).
				int timeoutMinutes = request.getServletContext().getSessionTimeout();
				if (timeoutMinutes <= 0) timeoutMinutes = DEFAULT_SESSION_TIMEOUT_MINUTES;
				long idleSeconds = (System.currentTimeMillis() - session.getLastAccessedTime()) / 1000;
				session.setMaxInactiveInterval((int) Math.min(Integer.MAX_VALUE, idleSeconds + timeoutMinutes * 60L));
			}
			return session;
		}
		return request.getSession(false);
	}

	private void applyCors(HttpServletRequest request, HttpServletResponse response)
	{
		String origin = request.getHeader("Origin");
		if (origin != null && allowedOrigins.contains(origin))
		{
			response.setHeader("Access-Control-Allow-Origin", origin);
			response.setHeader("Vary", "Origin");
			response.setHeader("Access-Control-Allow-Credentials", "true");
			response.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
			response.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
		}
	}

	private void reject(HttpServletRequest request, HttpServletResponse response, int status,
			String message, String path, String user) throws IOException
	{
		System.out.println("AuthFilter " + (enforce ? "BLOCKED " : "WOULD BLOCK ") + status
				+ " " + path + " from " + request.getRemoteAddr()
				+ (user == null ? "" : " user=" + user) + ": " + message);
		if (!enforce) return;
		response.setStatus(status);
		response.setContentType("application/json");
		response.getWriter().print("{\"error\":{\"text\":\"" + message + "\"}}");
	}

	/** The user's role on this gateway, or null if there's no such user. */
	private static String userRole(String userID)
	{
		try (Connection con = Db.connect();
			 PreparedStatement ps = con.prepareStatement("SELECT role FROM user WHERE userID = ?"))
		{
			ps.setString(1, userID);
			try (ResultSet rs = ps.executeQuery())
			{
				return rs.next() ? (rs.getString(1) == null ? "" : rs.getString(1)) : null;
			}
		}
		catch (Exception e)
		{
			System.out.println("AuthFilter: could not look up user " + userID + ": " + e.getMessage());
			return null;
		}
	}

	private static boolean noUsersExist()
	{
		try (Connection con = Db.connect();
			 Statement st = con.createStatement();
			 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM user"))
		{
			return rs.next() && rs.getInt(1) == 0;
		}
		catch (Exception e)
		{
			System.out.println("AuthFilter: could not count users: " + e.getMessage());
			return false;
		}
	}
}
