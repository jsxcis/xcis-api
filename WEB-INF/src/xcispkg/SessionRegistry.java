package xcispkg;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps track of live sessions by ID so that clients which cannot use cookies
 * (e.g. a Capacitor app, or the admin UI during development on another host)
 * can authenticate by sending the token returned at login in an
 * "Authorization: Bearer <token>" header.
 *
 * Registered in web.xml as a listener. Sessions are removed when Tomcat
 * expires or invalidates them, so a token stops working at the same time the
 * session does.
 */
public class SessionRegistry implements HttpSessionListener, HttpSessionIdListener
{
	private static final ConcurrentHashMap<String, HttpSession> SESSIONS = new ConcurrentHashMap<>();

	@Override
	public void sessionCreated(HttpSessionEvent se)
	{
		SESSIONS.put(se.getSession().getId(), se.getSession());
	}

	@Override
	public void sessionDestroyed(HttpSessionEvent se)
	{
		SESSIONS.remove(se.getSession().getId());
	}

	@Override
	public void sessionIdChanged(HttpSessionEvent se, String oldSessionId)
	{
		SESSIONS.remove(oldSessionId);
		SESSIONS.put(se.getSession().getId(), se.getSession());
	}

	/** Returns the live session for a token, or null if unknown or expired. */
	public static HttpSession find(String token)
	{
		if (token == null || token.isBlank()) return null;
		HttpSession session = SESSIONS.get(token.trim());
		if (session == null) return null;
		try
		{
			session.getLastAccessedTime(); // throws if the session was invalidated
			return session;
		}
		catch (IllegalStateException e)
		{
			SESSIONS.remove(token.trim());
			return null;
		}
	}
}
