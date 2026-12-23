package xcispkg;

import java.io.*;
import java.net.*;
import java.sql.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.apache.commons.io.IOUtils;
import org.json.*;

/**
 * Adopt a node that the gateway's scan found: {"deviceID":"15"}.
 *
 * The scan creates the device with no loraID. Adopting asks xcismeshcontroller.cgi (adoptDevice)
 * to give it the next free loraID and queue a SET_SENSOR_LORAID broadcast with the node's deviceUID,
 * the same way bore controls are queued; xmesh then sends it. Adopting a device that already has a
 * loraID sends the same loraID again (for a message that was lost, or a node that was reset).
 *
 * Replies {"deviceID","loraID","responseStatus"}: "success" once the device has a loraID, "noLoraIDs" when
 * every node loraID (1-200, less the gateway's 148) is in use, else "failed".
 */
public class XcisAdoptDeviceRest extends HttpServlet
{
	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		System.out.println("XcisAdoptDeviceRest");
		String jsonString = IOUtils.toString(request.getInputStream());
		JSONObject result = new JSONObject();
		String deviceID = "";
		try
		{
			deviceID = new JSONObject(jsonString).optString("deviceID", "").trim();
		}
		catch (JSONException e)
		{
			deviceID = "";
		}
		result.put("deviceID", deviceID);
		result.put("loraID", "");
		result.put("responseStatus", "failed");

		// deviceID goes into the CGI request and its SQL, so only plain numbers are accepted.
		if (deviceID.matches("\\d{1,10}"))
		{
			System.out.println("Adopting device " + deviceID);
			callController(request.getLocalPort(), deviceID);
			String loraID = readLoraID(deviceID);
			if (loraID != null && !loraID.isEmpty())
			{
				result.put("loraID", loraID);
				result.put("responseStatus", "success");
			}
			else if (nodeLoraIDsLeft() == 0)
			{
				result.put("responseStatus", "noLoraIDs");
			}
		}
		else
		{
			System.out.println("XcisAdoptDeviceRest: bad deviceID");
		}

		response.setContentType("application/json");
		response.setStatus(200);
		PrintWriter out = response.getWriter();
		out.print(result.toString());
		out.flush();
		out.close();
	}

	@Override
	public void doPost(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
	{
		doGet(request, response);
	}

	/** Runs adoptDevice in this gateway's xcismeshcontroller.cgi, the same way BoreSwitch calls it. */
	private void callController(int port, String deviceID)
	{
		if (port <= 0) port = 8080;
		try
		{
			URL url = new URL("http://127.0.0.1:" + port + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?adoptDevice," + deviceID);
			System.out.println(url);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(15000);
			try (InputStream in = connection.getInputStream())
			{
				IOUtils.toString(in); // the CGI's reply is not used
			}
		}
		catch (IOException ioe)
		{
			System.err.println("XcisAdoptDeviceRest: " + ioe);
		}
	}

	/** Node loraIDs (1-200, less the gateway's own 148) not yet given to a device; -1 if unknown. */
	private int nodeLoraIDsLeft()
	{
		String sql = "select count(distinct CAST(loraID AS UNSIGNED)) from device"
			+ " where CAST(loraID AS UNSIGNED) between 1 and 200 and CAST(loraID AS UNSIGNED) <> 148";
		try (Connection dbcon = Db.connect();
		     PreparedStatement ps = dbcon.prepareStatement(sql);
		     ResultSet rs = ps.executeQuery())
		{
			return rs.next() ? 199 - rs.getInt(1) : -1;
		}
		catch (SQLException se)
		{
			se.printStackTrace();
			return -1;
		}
	}

	private String readLoraID(String deviceID)
	{
		try (Connection dbcon = Db.connect();
		     PreparedStatement ps = dbcon.prepareStatement("select loraID from device where deviceID=?"))
		{
			ps.setString(1, deviceID);
			try (ResultSet rs = ps.executeQuery())
			{
				return rs.next() ? rs.getString("loraID") : null;
			}
		}
		catch (SQLException se)
		{
			se.printStackTrace();
			return null;
		}
	}
}
