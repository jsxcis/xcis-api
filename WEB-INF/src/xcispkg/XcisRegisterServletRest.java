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
 
public class XcisRegisterServletRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		System.out.println("XcisRegisterServletRest1");
		String jsonString = IOUtils.toString(request.getInputStream());
		JSONObject obj = new JSONObject(jsonString);
		System.out.println("XcisRegisterServletRest - got here");
		System.out.println(jsonString);
		String userID = obj.getString("userID");
		String password = obj.getString("password");
        String userName = obj.getString("userName");
        String email = obj.getString("email");
        String gatewayID = obj.getString("gatewayID");
		String gatewayName = obj.getString("gatewayName");


		System.out.println(userID);
		System.out.println(password);
		System.out.println(email);
		System.out.println(gatewayID);
		System.out.println(gatewayName);
		
        PrintWriter out = response.getWriter();
        API api = new API();
        Boolean result = api.registerUser(out, userID, userName, gatewayID,gatewayName, email, password, "admin");
        Boolean result2 = api.registerGateway(out, gatewayID, gatewayName, "", "", "");
		api.close();

		response.setHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json");
		response.setContentType("text/html");
		response.setStatus(200);
		
		out.flush();
		out.close();	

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