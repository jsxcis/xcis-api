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

public class DeviceWriter
{
	String loginUser;
	String loginPassword;
	String loginUrl;
	Connection dbcon;
	Statement stmt = null;
	public void close()
	{
		//System.out.println("API closing");
		try
		{
			dbcon.close();
		}
		catch(Exception e)
		{
				//Handle errors for Class.forName
				e.printStackTrace();
		}
	}
	public DeviceWriter()
	{
		loginUser = "xcisdb";
		loginPassword = "xcisdb1967";
		loginUrl = "jdbc:mysql://localhost:3306/XCIS_CENTRAL?useSSL=false";
		try
		{
			Class.forName("com.mysql.jdbc.Driver");
                	//System.out.println("Connecting to database...");
			dbcon = DriverManager.getConnection(loginUrl,loginUser,loginPassword);
		}
		catch(Exception e)
        	{
                	//Handle errors for Class.forName
                	e.printStackTrace();
        	}	
	}
	public void displayDetails()
	{
		//System.out.println("Diaplay Details");	

	}
	public void writeDevice(String deviceID,String deviceComm) throws SQLException, Exception
	{
			System.out.println("writeDevice:" + deviceID + "," + deviceComm);	
			writeDeviceMesh(deviceID);
	}
	public void writeDeviceMesh(String deviceID)
        {
                try
                {
                        URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?writeDevice," + deviceID);
			//http://10.141.109.36/xcis-api/cgi-bin/xcismeshcontroller.cgi?turnOn,B6
                        System.out.println(url);
                        URLConnection connection = url.openConnection();
                        connection.setDoOutput(true);
                        PrintStream outStream =
                                new PrintStream(connection.getOutputStream());

                        outStream.flush();
                        outStream.close();

                        // reading from URL
                        DataInputStream inStream;
                        String inputLine;
                        inStream = new DataInputStream(connection.getInputStream());
                        while (null != (inputLine = inStream.readLine()))
                        {
                                // Throw away the response in this instance
                                //System.out.println(inputLine);
                        }
                        inStream.close();
                }
                catch (MalformedURLException me)
                {
                        System.err.println("MalformedURLException: " + me);
                }
                catch (IOException ioe)
                {
                        System.err.println("IOException: " + ioe);
                }
        }
	public void activateDevice(String deviceID,String deviceComm) throws SQLException, Exception
	{
			System.out.println("activateDevice:" + deviceID + "," + deviceComm);	
			activateDeviceMesh(deviceID);
	}
	public void activateDeviceMesh(String deviceID)
        {
                try
                {
                        URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?activateDevice," + deviceID);
                        //http://10.141.109.36/xcis-api/cgi-bin/xcismeshcontroller.cgi?turnOn,B6
                        System.out.println(url);
                        URLConnection connection = url.openConnection();
                        connection.setDoOutput(true);
                        PrintStream outStream =
                                new PrintStream(connection.getOutputStream());

                        outStream.flush();
                        outStream.close();

                        // reading from URL
                        DataInputStream inStream;
                        String inputLine;
                        inStream = new DataInputStream(connection.getInputStream());
                        while (null != (inputLine = inStream.readLine()))
                        {
                                // Throw away the response in this instance
                                //System.out.println(inputLine);
                        }
                        inStream.close();
                }
                catch (MalformedURLException me)
                {
                        System.err.println("MalformedURLException: " + me);
                }
                catch (IOException ioe)
                {
                        System.err.println("IOException: " + ioe);
                }
        }
	public void deactivateDevice(String deviceID,String deviceComm) throws SQLException, Exception
	{
			System.out.println("deactivateDevice:" + deviceID + "," + deviceComm);	
			deactivateDeviceMesh(deviceID);
	}
	public void deactivateDeviceMesh(String deviceID)
        {
                try
                {
                        URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?deactivateDevice," + deviceID);
                        //http://10.141.109.36/xcis-api/cgi-bin/xcismeshcontroller.cgi?turnOn,B6
                        System.out.println(url);
                        URLConnection connection = url.openConnection();
                        connection.setDoOutput(true);
                        PrintStream outStream =
                                new PrintStream(connection.getOutputStream());

                        outStream.flush();
                        outStream.close();

                        // reading from URL
                        DataInputStream inStream;
                        String inputLine;
                        inStream = new DataInputStream(connection.getInputStream());
                        while (null != (inputLine = inStream.readLine()))
                        {
                                // Throw away the response in this instance
                                //System.out.println(inputLine);
                        }
                        inStream.close();
                }
                catch (MalformedURLException me)
                {
                        System.err.println("MalformedURLException: " + me);
                }
                catch (IOException ioe)
                {
                        System.err.println("IOException: " + ioe);
                }
        }

	public String getDeviceIP(String deviceID)
	{

		try
                {
			String deviceIP = null;
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceIP FROM device where deviceID = '" + deviceID + "'";
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                deviceIP = rs.getString("deviceIP");
                        }
                        rs.close();
                        stmt.close();
                        return deviceIP; 
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
		}
		return null;
	}

}

