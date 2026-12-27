package xcispkg;

import java.io.*;
import java.net.*;
import org.apache.commons.io.IOUtils;

/**
 * Runs an action in this gateway's own xcismeshcontroller.cgi ("<action>,<deviceID>"), which queues
 * the radio message in mesh_command for xmesh to send. Same call BoreSwitch and XcisAdoptDeviceRest make.
 */
public class MeshController
{
	/** Returns true if the CGI answered. deviceID must be a plain number (it goes into the CGI's SQL). */
	public static boolean call(int port, String action, String deviceID)
	{
		if (deviceID == null || !deviceID.matches("\\d{1,10}") || !action.matches("[A-Za-z]+")) return false;
		if (port <= 0) port = 8080;
		try
		{
			URL url = new URL("http://127.0.0.1:" + port + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?" + action + "," + deviceID);
			System.out.println(url);
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(15000);
			try (InputStream in = connection.getInputStream())
			{
				IOUtils.toString(in); // the CGI's reply is not used
			}
			return true;
		}
		catch (IOException ioe)
		{
			System.err.println("MeshController " + action + ": " + ioe);
			return false;
		}
	}
}
