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
 
public class XcisAPIServlet extends HttpServlet
{
 
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
        //System.out.println("XcisAPIServlet");
        String api_request = request.getParameter("api");
        //System.out.println("xcisapi got api:" + api_request);
        String params = request.getParameter("params");
        //System.out.println("xcisapi got params:" + params);
        
	response.setHeader("Access-Control-Allow-Origin", "*");		
	response.setContentType("text/xml");
        PrintWriter out = response.getWriter();
        API api = new API();
        
		api.getTankList(out);
		//device.getBoreList(out);
		//device.getWeatherStnList(out);
		//device.getTroughList(out);
		//device.getGateList(out);
        	//device.getFenceList(out);
        
        	    
		out.close();
		api.close();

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
