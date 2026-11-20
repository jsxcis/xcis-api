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
 
public class XcisConfirmPasswordResetServletRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		System.out.println("XcisConfirmPasswordResetServletRest");
         String token = request.getParameter("token");
        String newPassword = request.getParameter("newPassword");
        System.out.println("Received token: " + token);
        System.out.println("Received newPassword: " + newPassword);

        if (token == null || token.isBlank() || newPassword == null || newPassword.length() < 8) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "token and a newPassword (min 8 chars) are required");
            return;
        }
        try {
            PasswordResetService passwordResetService = new PasswordResetService();
            boolean success = passwordResetService.resetPassword(token, newPassword);
            if (success) {
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write("{\"message\": \"Password reset successful.\"}");
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid or expired token");
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "An error occurred while processing the request");
        }

			
		response.setHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json");
		response.setContentType("text/html");
		response.setStatus(200);
		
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