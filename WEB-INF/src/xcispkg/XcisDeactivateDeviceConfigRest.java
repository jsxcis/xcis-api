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
 
public class XcisDeactivateDeviceConfigRest extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
        System.out.println("XcisDeactivateDeviceConfigRest");        
	String jsonString = IOUtils.toString(request.getInputStream());
	JSONObject obj = new JSONObject(jsonString);
	System.out.println(jsonString);
	String deviceID = obj.getString("deviceID");
	String deviceComm = obj.getString("deviceComm");
	String req = obj.getString("req");
	System.out.println(deviceID);
	System.out.println(deviceComm);
	System.out.println(req);

	try
	{
		DeviceWriter device = new DeviceWriter();
		System.out.println("Deactivating Device");
		device.deactivateDevice(deviceID,deviceComm);
		device.close();
	}
	catch(Exception e)
	{
		//Handle errors for Class.forName
		e.printStackTrace();
	}
	
	PrintWriter out = response.getWriter();
        
	//api.getWeatherStnListJSON(out);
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
