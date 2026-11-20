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

public class BoreSwitch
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
	public BoreSwitch()
	{
		try
		{
                	//System.out.println("Connecting to database...");
			dbcon = Db.connect();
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
	public void boreSwitchOn(String deviceID,String deviceComm) throws SQLException, Exception
	{
		try
		{
			System.out.println("BoreSwitchOn:" + deviceID + "," + deviceComm);	
			stmt = dbcon.createStatement();
                	String sql;
			sql = "update device set boreState=";
        		sql += "'STARTING',";
        		sql += "deviceStatusDate=";
        		sql += "NOW() ";
        		sql += " where deviceID=";
        		sql += "?";
                	//System.out.println("query:" + sql);
                	PreparedStatement ps78 = dbcon.prepareStatement(sql);
                	stmt = ps78;
                	ps78.setString(1, String.valueOf((Object) deviceID));
                	ps78.executeUpdate();
			if (deviceComm.equals("MESH"))
			{
				boreOnMesh(deviceID);
			}
			else
			{
				boreOn(deviceID);
			}
		}
		catch(SQLException se)
                {
			 //Handle errors for JDBC
			stmt.close();
			dbcon.close();
			throw se;
                }
                catch(Exception e)
                {
			//Handle errors for Class.forName
			stmt.close();
			dbcon.close();
			throw e;
                 }
		stmt.close();
		dbcon.close();
	}
	public void boreOn(String deviceID)
	{
		try
		{
        		URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-bore/cgi-bin/xcisboreswitch.cgi?turnOn");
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
	public void boreOnMesh(String deviceID)
        {
                try
                {
                        URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?turnOn," + deviceID);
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
	public void boreSwitchOff(String deviceID,String deviceComm) throws SQLException, Exception
        {
                try
                {
			System.out.println("BoreSwitchOff:" + deviceID + "," + deviceComm);
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "update device set boreState=";
                        sql += "'STOPPED',";
                        sql += "deviceStatusDate=";
                        sql += "NOW() ";
                        sql += " where deviceID=";
                        sql += "?";
                        //System.out.println("query:" + sql);
                        PreparedStatement ps79 = dbcon.prepareStatement(sql);
                        stmt = ps79;
                        ps79.setString(1, String.valueOf((Object) deviceID));
                        ps79.executeUpdate();
			if (deviceComm.equals("MESH"))
                        {
                                boreOffMesh(deviceID);
                        }
                        else
                        {
                                boreOff(deviceID);
                        }

                }
                catch(SQLException se)
                {
						//Handle errors for JDBC
						stmt.close();
						dbcon.close();
                        throw se;
                }
                catch(Exception e)
                {
						//Handle errors for Class.forName
						stmt.close();
						dbcon.close();
                        throw e;
                }
                stmt.close();
				dbcon.close();
        }
	public void boreOff(String deviceID)
        {
                try
                {
        		URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-bore/cgi-bin/xcisboreswitch.cgi?turnOff");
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
	public void boreOffMesh(String deviceID)
        {
                try
                {
			URL url = new URL("http://" + getDeviceIP(deviceID) + "/xcis-api/cgi-bin/xcismeshcontroller.cgi?turnOff," + deviceID);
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
                        sql = "SELECT deviceIP FROM device where deviceID = ?";
                        PreparedStatement ps80 = dbcon.prepareStatement(sql);
                        stmt = ps80;
                        ps80.setString(1, String.valueOf((Object) deviceID));
                        ResultSet rs = ps80.executeQuery();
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

