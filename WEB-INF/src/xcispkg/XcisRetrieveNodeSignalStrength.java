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

public class XcisRetrieveNodeSignalStrength extends HttpServlet
{

  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
  {
    System.out.println("XcisRetrieveNodeSignalStrength");
    String jsonString = IOUtils.toString(request.getInputStream());
    JSONObject obj = new JSONObject(jsonString);
    System.out.println(jsonString);
    String deviceID = obj.getString("deviceID");
    System.out.println(deviceID);

    PrintWriter out = response.getWriter();
    API api = new API();
    api.getNodeSignalStrengthJSON(out, deviceID);
    api.close();
    response.setContentType("application/json");
    response.setContentType("text/html");
    response.setStatus(200);
    out.flush();
    out.close();
  }

  // The apps send POST requests; without this Tomcat answers 405 Method Not Allowed.
  @Override
  public void doPost(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
  {
    doGet(request, response);
  }
}