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
 
public class XcisLoginServletRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		System.out.println("XcisLoginServletRest1");
		String jsonString = IOUtils.toString(request.getInputStream());
		JSONObject obj = new JSONObject(jsonString);
		System.out.println("XcisLoginServletRest - got here");
		System.out.println(jsonString);
		String userID = obj.getString("userID");
		String password = obj.getString("password");
		System.out.println(userID);
		System.out.println(password);
		Login myLogin = new Login();
		myLogin.displayDetails();
		if (myLogin.loginUser(userID,password))
		{
			// Retrieve the current session, create one if not exists
			HttpSession session = request.getSession(true);
			String sessionID = request.getSession().getId();
			session.setAttribute("user", userID);
			session.setAttribute("role",myLogin.getUserRole(userID));

			String ipAddress = request.getRemoteAddr();
			System.out.println("Login from IP:" + ipAddress);
			StringBuffer requestURL = request.getRequestURL();
			String remoteHost = request.getRemoteHost();
			if (myLogin.checkLoginNetwork(ipAddress))
			{
				System.out.println(userID + ":login from internal network");
				session.setAttribute("network", "Internal");
			}
			else
			{
				System.out.println(userID + ":login from external network");
				session.setAttribute("network", "External");
			}
		
			Users users = new Users();
			PrintWriter out = response.getWriter();
			users.getUserDetails(out,userID,sessionID);
			users.close();
			response.setHeader("Access-Control-Allow-Origin", "*");
			response.setContentType("application/json");
			response.setContentType("text/html");
			response.setStatus(200);
			out.flush();
			
		}
		else
		{
			System.out.println("Login failed");
			
			//request.getRequestDispatcher("xcis_login.htm").include(request,response);
			response.setHeader("Access-Control-Allow-Origin", "*");
			response.setContentType("application/json");
			response.setContentType("text/html");
			response.setStatus(200);
			PrintWriter out = response.getWriter();
			out.print("{\"error\":{\"text\":\"Bad request wrong username and password\"}}");
		}
		myLogin.close();//close db connection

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
