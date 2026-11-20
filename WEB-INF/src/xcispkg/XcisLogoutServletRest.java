package xcispkg;
 
import java.io.*;
import java.net.*;
import java.sql.*;
import javax.sql.*;
import java.text.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.util.*;
import xcispkg.*;
import org.apache.commons.io.IOUtils;
import org.json.*;
 
public class XcisLogoutServletRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		// The token may come in the JSON body (older clients) or as
		// "Authorization: Bearer <token>"; otherwise use the session cookie.
		String token = null;
		String header = request.getHeader("Authorization");
		if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7))
		{
			token = header.substring(7);
		}
		else
		{
			String jsonString = IOUtils.toString(request.getInputStream());
			if (jsonString != null && !jsonString.isBlank())
			{
				JSONObject obj = new JSONObject(jsonString);
				token = obj.optString("token", null);
			}
		}

		HttpSession session = SessionRegistry.find(token);
		if (session == null)
		{
			session = request.getSession(false);
		}
		if (session != null)
		{
			System.out.println("Logout: " + session.getAttribute("user"));
			session.invalidate();
			response.setContentType("application/json");
			response.setStatus(200);
			PrintWriter out = response.getWriter();
			out.print("{\"message\":{\"text\":\"Logged out\"}}");
                	out.close();
		}
		else
		{
			// This user does not have a session
			response.setContentType("application/json");
			response.setStatus(200);
			PrintWriter out = response.getWriter();
			out.print("{\"message\":{\"text\":\"No session\"}}");
			
		}
		
		
		
	}
 
   	// Redirect POST request to GET request.
   	@Override
   	public void doPost(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
      		doGet(request, response);
   	}
   	// Filter the string for special HTML characters to prevent
   	// command injection attack
	private static String htmlFilter(String message)
	{
      	if (message == null) return null;
      	int len = message.length();
      	StringBuffer result = new StringBuffer(len + 20);
      	char aChar;
 
      	for (int i = 0; i < len; ++i)
	{
         	aChar = message.charAt(i);
         	switch (aChar)
		{
             	case '<': result.append("&lt;"); break;
             	case '>': result.append("&gt;"); break;
             	case '&': result.append("&amp;"); break;
             	case '"': result.append("&quot;"); break;
             	default: result.append(aChar);
         	}
      	}
      	return (result.toString());
   	}
}
