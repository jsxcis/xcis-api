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

public class Login
{
	String loginUser;
	String loginPassword;
	String loginUrl;
	Connection dbcon;
	Statement stmt = null;
	Boolean loggedIn = false;
	String sessionId = null;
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
	public Login()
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
	public boolean checkLoginStatus()
	{
		return loggedIn;
	}	
	public boolean checkSessionId(String s)
	{
		if (s.equals(sessionId))
			return true;
		else
			return false;
	}
	public boolean checkLoginNetwork(String ipaddress)
	{
        try
        {
          	stmt = dbcon.createStatement();
     		String sql;
            sql = "SELECT networkAddress FROM sysconfig";
            //System.out.println(sql);
            ResultSet rs = stmt.executeQuery(sql);
			String networkAddress = "NULL";
            while(rs.next())
            {
                    networkAddress = rs.getString("networkAddress");
            }
            rs.close();
            stmt.close();
			String remoteNetworkAddress = ipaddress.substring(0,7);
			if (remoteNetworkAddress.equals(networkAddress))
			{
				return true;
			}
                        return false;
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return false;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
        }
	public String getUserRole(String userID)
	{
		String role = "NULL";
		try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT role FROM user where userID = '" + userID + "'";
			//System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                role = rs.getString("role");
                        }
                        rs.close();
                        stmt.close();
                        return role;
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return "NULL";
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return "NULL";
                }
	}
	public boolean loginUser(String userName, String password)
	{
		System.out.println("login:" + userName + "," + password);
		try
		{
            stmt = dbcon.createStatement();
            String sql;
            sql = "SELECT userID,password_hash FROM user";
            ResultSet rs = stmt.executeQuery(sql);
            while(rs.next())
            {
                String usrName = rs.getString("userID");
                String hash = rs.getString("password_hash");
				if (usrName.equals(userName))
				{
					//System.out.println("Found user");
					if (PasswordHasher.verify(hash, password.toCharArray()))
					{
						loggedIn = true;
						System.out.print("Logged in:" + userName);
						System.out.println(",time:" + new java.util.Date());
						rs.close();
						stmt.close();
						return true;
					}
				}
            }
            rs.close();
            stmt.close();
			return false;
		}
		catch(SQLException se)
        {
            //Handle errors for JDBC
            se.printStackTrace();
			return false;
        	}
        	catch(Exception e)
        	{
                	//Handle errors for Class.forName
                	e.printStackTrace();
			return false;
        	}
	}
}

