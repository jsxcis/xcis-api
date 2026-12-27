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
 
public class XcisTroughServletRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		System.out.println("XcisTroughServlet");
		
		String jsonString = IOUtils.toString(request.getInputStream());
		JSONObject obj = new JSONObject(jsonString);
		System.out.println(jsonString);
		String deviceID = obj.getString("deviceID");
		String req = obj.getString("req");
		System.out.println(deviceID);
		System.out.println(req);

        
        PrintWriter out = response.getWriter();
		API api = new API();
		api.setLocalPort(request.getLocalPort()); // a save may call xcismeshcontroller.cgi (sensor interval)
		if (req.equals("settings"))
		{
			api.getTroughSettingsJSON(out,deviceID,req);
		}
		else if (req.equals("all"))
		{
			api.getTroughListJSON(out);
		}
		else if (req.equals("status"))
        	{
               	 	api.getTroughListByStatusJSON(out,obj);
        	}
		else if (req.equals("save"))
		{
			api.saveTroughSettings(out,obj);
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
