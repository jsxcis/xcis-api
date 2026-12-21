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
 
public class XcisUserServletRest extends HttpServlet
{
 
    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
    {
        System.out.println("XcisUserServlet!");

        String jsonString = IOUtils.toString(request.getInputStream());
        JSONObject obj = new JSONObject(jsonString);
        // (removed: logged the request body, which contains the password)
        String req = obj.getString("req");
        String state = obj.getString("state");
        String selection = obj.getString("selection");
        // Only a delete uses it; other requests may leave it out.
        String userIDtoDelete = obj.optString("userIDtoDelete", "");
        System.out.println("Got here");
        System.out.println(req);
        System.out.println(state);
        System.out.println(selection);

        PrintWriter out = response.getWriter();
        
        API api = new API();
        if (selection.equals("All"))
        {
            api.getUserListJSON(out);
        }
        if (req.equals("add"))
        {
            System.out.println("Adding user");
            String userID = obj.getString("userID");
            String userName = obj.getString("userName");
            String userEmail = obj.getString("email");
            String userPassword = obj.getString("password");
            String userRole = obj.getString("role");
            // Optional: the app's Add User page didn't send a mobile, and every add failed with a 500.
            String mobile = obj.optString("mobile", "").trim();
            api.addUser(out,state,userID,userName,userEmail,userPassword,userRole,mobile);
        }
        if (req.equals("update"))
        {
            System.out.println("Updating user");
            String userID = obj.getString("userID");
            String userName = obj.getString("userName");
            String userEmail = obj.getString("email");
            String mobile = obj.getString("mobile");
            String userRole = obj.getString("role");
            String userPassword = obj.getString("password");
            api.updateUser(out,state,userID,userName,userEmail,userRole,userPassword,mobile);
            System.out.println("Update request sent for userID: " + userID);
        }
        if (req.equals("delete"))
        {
            api.deleteUser(out,userIDtoDelete);
        }
        api.close();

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