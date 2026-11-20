package xcispkg;

import java.io.*;
import java.net.*;
import java.sql.*;
import javax.sql.*;
import java.text.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.util.*;
import org.json.*;
import org.apache.commons.io.IOUtils;

import org.w3c.dom.Document;

import xcispkg.*;

public class API
{
	String loginUser;
	String loginPassword;
        String loginUrl;
        String loginParams;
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
	public API()
	{
		loginUser = "xcisdb";
                loginPassword = "xcisdb1967";
                loginParams = "-X";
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
	public String getCompassPoint(String direction)
        {

                if (direction.equals("22.5"))
                {
                        return "NNE";
                }
                if (direction.equals("45"))
                {
                        return "NE";
                }
                if (direction.equals("67.7"))
                {
                        return "ENE";
                }
                if (direction.equals("90"))
                {
                        return "E";
                }
                if (direction.equals("112.5"))
                {
                        return "ESE";
                }
                if (direction.equals("135"))
                {
                        return "SE";
                }
                if (direction.equals("157.5"))
                {
                        return "SSE";
                }
                if (direction.equals("180"))
                {
                        return "S";
                }
                if (direction.equals("202.5"))
                {
                        return "SSW";
                }
                if (direction.equals("225"))
                {
                        return "SW";
                }
                if (direction.equals("247.5"))
                {
                        return "WSW";
                }
                if (direction.equals("270"))
                {
                        return "W";
                }
		        if (direction.equals("292.5"))
                {
                        return "WNW";
                }
                if (direction.equals("315"))
                {
                        return "NW";
                }
                if (direction.equals("337.5"))
                {
                        return "NNW";
                }
                if (direction.equals("360"))
                {
                        return "N";
                }
                if (direction.equals("0"))
                {
                        return "N";
                }
                return "NA";
        }
        public Boolean getUserListJSON(PrintWriter out)
	{
		try
		{
                JSONArray userData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
           	sql = "SELECT userID,userName,role,email,mobile,updates,alarms,events from user";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String userID = rs.getString("userID");
                        String userName = rs.getString("userName");
                        String role = rs.getString("role");
                        String email = rs.getString("email");
                        String mobile = rs.getString("mobile");
                        String updates = rs.getString("updates");
                        String alarms = rs.getString("alarms");
                        String events = rs.getString("events");
                        
                        JSONObject userdetails = new JSONObject();
                        userdetails.put("userID", userID);
                        userdetails.put("userName", userName);
                        userdetails.put("role", role);
                        userdetails.put("email", email);
                        userdetails.put("mobile", mobile);
                        userdetails.put("updates", updates);
                        userdetails.put("alarms", alarms);
                        userdetails.put("events", events);
                        
                        userData.put(userdetails);
                }
                JSONObject users = new JSONObject();
                users.put("userData", userData);
                out.print(users.toString());
                //System.out.println(users.toString());
        
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTroughIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate)
        {
                try
		{
                JSONArray troughDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                //sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from trough_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate() order by levelTime asc";
                sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from trough_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = '" + selectedDate + "' order by levelTime asc";


                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String averageLevel = rs.getString("averageLevel");
                        String levelDateTime = rs.getString("levelDateTime");
                        String levelTime = rs.getString("levelTime");
                        String levelDate = rs.getString("levelDate");
                       
                        JSONObject troughHistory = new JSONObject();
                        
                        troughHistory.put("averageLevel",averageLevel);
                        troughHistory.put("levelDateTime",levelDateTime);
                        troughHistory.put("levelTime",levelTime);
                        troughHistory.put("levelDate",levelDate);

                        troughDailyHistory.put(troughHistory);
                }
                JSONObject troughHistory = new JSONObject();
                troughHistory.put("troughDailyHistory", troughDailyHistory);
                out.print(troughHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFenceIntraDayHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray fenceDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from fence_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate() order by levelTime asc";

                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String averageLevel = rs.getString("averageLevel");
                        String levelDateTime = rs.getString("levelDateTime");
                        String levelTime = rs.getString("levelTime");
                        String levelDate = rs.getString("levelDate");
                       
                        JSONObject fenceHistory = new JSONObject();
                        
                        fenceHistory.put("averageLevel",averageLevel);
                        fenceHistory.put("levelDateTime",levelDateTime);
                        fenceHistory.put("levelTime",levelTime);
                        fenceHistory.put("levelDate",levelDate);

                        fenceDailyHistory.put(fenceHistory);
                }
                JSONObject fenceHistory = new JSONObject();
                fenceHistory.put("fenceDailyHistory", fenceDailyHistory);
                out.print(fenceHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTroughDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray troughDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                selector = " and levelDate = CURDATE()";
                // Weekly
                if (req.equals("Weekly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (week(levelDate) = week(CURDATE()))";
                }

                // Monthly
                if (req.equals("Monthly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (month(levelDate) = month(CURDATE()))";
                }        
                // Quarterly
                if (req.equals("Quarterly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (quarter(levelDate) = quarter(CURDATE()))";
                }
                // Yearly
                if (req.equals("Yearly"))
                {
                        selector = "and year(levelDate) = year(CURDATE())";
                }
                // All Time
                if (req.equals("AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily"))
                 {
                         selector = " and levelDate = CURDATE()" ;
                 }


                sql = "SELECT averageLevel, levelDate,deviceID from trough_daily_history where deviceID = '" + deviceID + "' " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        
                        deviceID = rs.getString("deviceID");
                        String averageLevel = rs.getString("averageLevel"); 
                        String levelDate = rs.getString("levelDate");

                        JSONObject troughHistory = new JSONObject();
                        
                        troughHistory.put("deviceID",deviceID);
                        troughHistory.put("averageLevel",averageLevel);
                        troughHistory.put("levelDate",levelDate);
                
                        troughDailyHistory.put(troughHistory);
                }
                JSONObject troughHistory = new JSONObject();
                troughHistory.put("troughDailyHistory", troughDailyHistory);
                out.print(troughHistory.toString());
                //System.out.println("Output:");
                //System.out.println(tankHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFenceDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray fenceDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                selector = " and levelDate = CURDATE()";
                // Weekly
                if (req.equals("Weekly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (week(levelDate) = week(CURDATE()))";
                }

                // Monthly
                if (req.equals("Monthly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (month(levelDate) = month(CURDATE()))";
                }        
                // Quarterly
                if (req.equals("Quarterly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (quarter(levelDate) = quarter(CURDATE()))";
                }
                // Yearly
                if (req.equals("Yearly"))
                {
                        selector = "and year(levelDate) = year(CURDATE())";
                }
                // All Time
                if (req.equals("AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily"))
                 {
                         selector = " and levelDate = CURDATE()" ;
                 }


                sql = "SELECT averageLevel, levelDate,deviceID from fence_daily_history where deviceID = '" + deviceID + "' " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        
                        deviceID = rs.getString("deviceID");
                        String averageLevel = rs.getString("averageLevel"); 
                        String levelDate = rs.getString("levelDate");

                        JSONObject fenceHistory = new JSONObject();
                        
                        fenceHistory.put("deviceID",deviceID);
                        fenceHistory.put("averageLevel",averageLevel);
                        fenceHistory.put("levelDate",levelDate);
                
                        fenceDailyHistory.put(fenceHistory);
                }
                JSONObject fenceHistory = new JSONObject();
                fenceHistory.put("fenceDailyHistory", fenceDailyHistory);
                out.print(fenceHistory.toString());
                //System.out.println("Output:");
                //System.out.println(tankHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFenceAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray fenceData = new JSONArray();       
                stmt = dbcon.createStatement();
                String sql;
                ResultSet rs;
                JSONObject fencedetails = new JSONObject();

                // fenceDailyAverage
                //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as fenceDailyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate()";
                sql = "select avg(averageLevel) as fenceDailyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate()";
                
                System.out.println(sql);
                rs = stmt.executeQuery(sql);

                while (rs.next())
                {
                        String fenceDailyAverage = rs.getString("fenceDailyAverage");
                        System.out.println(fenceDailyAverage);                        
                        fencedetails.put("fenceDailyAverage",fenceDailyAverage);
                }

                // fenceWeeklyAverage
                //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as fenceWeeklyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                sql = "select avg(averageLevel) as fenceWeeklyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                
                System.out.println(sql);
                rs = stmt.executeQuery(sql);
                while (rs.next())
                {
                        String fenceWeeklyAverage = rs.getString("fenceWeeklyAverage");
                        System.out.println(fenceWeeklyAverage);                        
                        fencedetails.put("fenceWeeklyAverage",fenceWeeklyAverage);
                }
                 // fenceMonthlyAverage
                 //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as fenceMonthlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 sql = "select avg(averageLevel) as fenceMonthlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 
                 System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String fenceMonthlyAverage = rs.getString("fenceMonthlyAverage");
                        System.out.println(fenceMonthlyAverage);                        
                        fencedetails.put("fenceMonthlyAverage",fenceMonthlyAverage);
                 }
                 // fenceQuarterlyAverage
                 //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceQuarterlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 sql = "select avg(averageLevel) as  fenceQuarterlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 
                 System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String fenceQuarterlyAverage = rs.getString("fenceQuarterlyAverage");
                       System.out.println(fenceQuarterlyAverage);                        
                        fencedetails.put("fenceQuarterlyAverage",fenceQuarterlyAverage);
                 }
                 // fenceYearlyAverage
                 ///sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceYearlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and year(cast(levelDate as DATE)) = year(CURDATE())";
                 sql = "select avg(averageLevel) as  fenceYearlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and year(cast(levelDate as DATE)) = year(CURDATE())";
                 
                 System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String fenceYearlyAverage = rs.getString("fenceYearlyAverage");
                        System.out.println(fenceYearlyAverage);                        
                        fencedetails.put("fenceYearlyAverage",fenceYearlyAverage);
                 }
                 // fenceAllTimeAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceAllTimeAverage from fence_hourly_history where deviceID = '" + deviceID + "'";
                 System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String fenceAllTimeAverage = rs.getString("fenceAllTimeAverage");
                       System.out.println(fenceAllTimeAverage);                        
                        fencedetails.put("fenceAllTimeAverage",fenceAllTimeAverage);      
                 }
         
                fenceData.put(fencedetails);
                JSONObject fenceLevels = new JSONObject();
                fenceLevels.put("fenceDetail", fenceData);
                out.print(fenceLevels.toString());
                System.out.println("Output:");
                System.out.println(fenceLevels.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTroughAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray troughData = new JSONArray();       
                stmt = dbcon.createStatement();
                String sql;
                ResultSet rs;
                JSONObject troughdetails = new JSONObject();

                // tankDailyAverage
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughDailyAverage from trough_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate()";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);

                while (rs.next())
                {
                        String troughDailyAverage = rs.getString("troughDailyAverage");
                        //System.out.println(troughDailyAverage);                        
                        troughdetails.put("troughDailyAverage",troughDailyAverage);
                }

                // troughWeeklyAverage
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughWeeklyAverage from trough_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);
                while (rs.next())
                {
                        String troughWeeklyAverage = rs.getString("troughWeeklyAverage");
                        //System.out.println(troughWeeklyAverage);                        
                        troughdetails.put("troughWeeklyAverage",troughWeeklyAverage);
                }
                 // troughMonthlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughMonthlyAverage from trough_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String troughMonthlyAverage = rs.getString("troughMonthlyAverage");
                        System.out.println(troughMonthlyAverage);                        
                        troughdetails.put("troughMonthlyAverage",troughMonthlyAverage);
                 }
                 // troughQuarterlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughQuarterlyAverage from trough_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String troughQuarterlyAverage = rs.getString("troughQuarterlyAverage");
                        //System.out.println(troughQuarterlyAverage);                        
                        troughdetails.put("troughQuarterlyAverage",troughQuarterlyAverage);
                 }
                 // troughYearlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughYearlyAverage from trough_hourly_history where deviceID = '" + deviceID + "' and year(cast(levelDate as DATE)) = year(CURDATE())";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String troughYearlyAverage = rs.getString("troughYearlyAverage");
                       // System.out.println(troughYearlyAverage);                        
                        troughdetails.put("troughYearlyAverage",troughYearlyAverage);
                 }
                 // troughAllTimeAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughAllTimeAverage from trough_hourly_history where deviceID = '" + deviceID + "'";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String troughAllTimeAverage = rs.getString("troughAllTimeAverage");
                        //System.out.println(troughAllTimeAverage);                        
                        troughdetails.put("troughAllTimeAverage",troughAllTimeAverage);      
                 }
         
                troughData.put(troughdetails);
                JSONObject troughLevels = new JSONObject();
                troughLevels.put("troughDetail", troughData);
                out.print(troughLevels.toString());
                //System.out.println("Output:");
                //System.out.println(troughLevels.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTankIntraDayHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray tankDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from tank_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate() order by levelTime asc";

                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String averageLevel = rs.getString("averageLevel");
                        String levelDateTime = rs.getString("levelDateTime");
                        String levelTime = rs.getString("levelTime");
                        String levelDate = rs.getString("levelDate");
                       
                        JSONObject tankHistory = new JSONObject();
                        
                        tankHistory.put("averageLevel",averageLevel);
                        tankHistory.put("levelDateTime",levelDateTime);
                        tankHistory.put("levelTime",levelTime);
                        tankHistory.put("levelDate",levelDate);

                        tankDailyHistory.put(tankHistory);
                }
                JSONObject tankHistory = new JSONObject();
                tankHistory.put("tankDailyHistory", tankDailyHistory);
                out.print(tankHistory.toString());
                System.out.println("Output:");
		System.out.println(tankHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTankDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray tankDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                selector = " and levelDate = CURDATE()";
                // Weekly
                if (req.equals("Weekly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (week(levelDate) = week(CURDATE()))";
                }

                // Monthly
                if (req.equals("Monthly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (month(levelDate) = month(CURDATE()))";
                }        
                // Quarterly
                if (req.equals("Quarterly"))
                {
                        selector = " and (year(levelDate) = year(curdate())) and (quarter(levelDate) = quarter(CURDATE()))";
                }
                // Yearly
                if (req.equals("Yearly"))
                {
                        selector = "and year(levelDate) = year(CURDATE())";
                }
                // All Time
                if (req.equals("AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily"))
                 {
                         selector = " and levelDate = CURDATE()";
                 }


                sql = "SELECT averageLevel, levelDate,deviceID from tank_daily_history where deviceID = '" + deviceID + "' " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        
                        deviceID = rs.getString("deviceID");
                        String averageLevel = rs.getString("averageLevel"); 
                        String levelDate = rs.getString("levelDate");

                        JSONObject tankHistory = new JSONObject();
                        
                        tankHistory.put("deviceID",deviceID);
                        tankHistory.put("averageLevel",averageLevel);
                        tankHistory.put("levelDate",levelDate);
                
                        tankDailyHistory.put(tankHistory);
                }
                JSONObject tankHistory = new JSONObject();
                tankHistory.put("tankDailyHistory", tankDailyHistory);
                out.print(tankHistory.toString());
                //System.out.println("Output:");
                //System.out.println(tankHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFlowMeterIntraDayHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray flowMeterDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;


                sql = "SELECT flowLPerScan as flowDailyL, time(deviceStatusDate) as flowDate, flowingFlag,flowRate from flow_history where deviceID = '" + deviceID + "' and date(deviceStatusDate) = curdate() order by deviceStatusDate asc";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
        
                        String flowDailyL = rs.getString("flowDailyL");
                        String flowDate = rs.getString("flowDate");
                        String flowingFlag = rs.getString("flowingFlag");
                        String flowRate = rs.getString("flowRate");

                        JSONObject flowMeterHistory = new JSONObject();
                        
                        flowMeterHistory.put("flowDailyL",flowDailyL);
                        flowMeterHistory.put("flowDate",flowDate);
                        flowMeterHistory.put("flowingFlag",flowingFlag);
                        flowMeterHistory.put("flowRate",flowRate);


                        flowMeterDailyHistory.put(flowMeterHistory);
                }
                JSONObject flowMeterHistory = new JSONObject();
                flowMeterHistory.put("flowMeterDailyHistory", flowMeterDailyHistory);
                out.print(flowMeterHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFlowMeterDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray flowMeterDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                selector = " and flowDate = CURDATE()";
                // Weekly
                if (req.equals("Weekly"))
                {
                        selector = " and (year(flowDate) = year(curdate())) and (week(flowDate) = week(CURDATE()))";
                }

                // Monthly
                if (req.equals("Monthly"))
                {
                        selector = " and (year(flowDate) = year(curdate())) and (month(flowDate) = month(CURDATE()))";
                }        
                // Quarterly
                if (req.equals("Quarterly"))
                {
                        selector = " and (year(flowDate) = year(curdate())) and (quarter(flowDate) = quarter(CURDATE()))";
                }
                // Yearly
                if (req.equals("Yearly"))
                {
                        selector = "and year(flowDate) = year(CURDATE())";
                }
                // All Time
                if (req.equals("AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily"))
                 {
                         selector = " and flowDate = CURDATE()";
                 }


                sql = "SELECT deviceID,deviceName, deviceType,loraID,flowDailyL,flowDate from flow_daily_history where deviceID = '" + deviceID + "' " + selector + " order by flowDate asc limit 365";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName"); 
                        String deviceType = rs.getString("deviceType");
                        String loraID = rs.getString("loraID");
                        String flowDailyL = rs.getString("flowDailyL");
                        String flowDate = rs.getString("flowDate");

                        JSONObject flowMeterHistory = new JSONObject();
                        
                        flowMeterHistory.put("flowDailyL",flowDailyL);
                        flowMeterHistory.put("flowDate",flowDate);
                
                        flowMeterDailyHistory.put(flowMeterHistory);
                }
                JSONObject flowMeterHistory = new JSONObject();
                flowMeterHistory.put("flowMeterDailyHistory", flowMeterDailyHistory);
                out.print(flowMeterHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getRainGaugeIntraDayHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray rainGaugeDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;


                sql = "SELECT rainMMPerScan as rainDailyMM, time(deviceStatusDate) as rainDate, rainingFlag from rain_history where deviceID = '" + deviceID + "' and date(deviceStatusDate) = curdate() order by deviceStatusDate asc";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
        
                        String rainDailyMM = rs.getString("rainDailyMM");
                        String rainDate = rs.getString("rainDate");
                        String rainingFlag = rs.getString("rainingFlag");

                        JSONObject rainGaugeHistory = new JSONObject();
                        
                        rainGaugeHistory.put("rainDailyMM",rainDailyMM);
                        rainGaugeHistory.put("rainDate",rainDate);
                        rainGaugeHistory.put("rainingFlag",rainingFlag);


                        rainGaugeDailyHistory.put(rainGaugeHistory);
                }
                JSONObject rainGaugeHistory = new JSONObject();
                rainGaugeHistory.put("rainGaugeDailyHistory", rainGaugeDailyHistory);
                out.print(rainGaugeHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getRainGaugeDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray rainGaugeDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                selector = " and rainDate = CURDATE()";
                // Weekly
                if (req.equals("Weekly"))
                {
                        selector = " and (year(rainDate) = year(curdate())) and (week(rainDate) = week(CURDATE()))";
                }

                // Monthly
                if (req.equals("Monthly"))
                {
                        selector = " and (year(rainDate) = year(curdate())) and (month(rainDate) = month(CURDATE()))";
                }        
                // Quarterly
                if (req.equals("Quarterly"))
                {
                        selector = " and (year(rainDate) = year(curdate())) and (quarter(rainDate) = quarter(CURDATE()))";
                }
                // Yearly
                if (req.equals("Yearly"))
                {
                        selector = "and year(rainDate) = year(CURDATE())";
                }
                // All Time
                if (req.equals("AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily"))
                 {
                         selector = " and rainDate = CURDATE()";
                 }


                sql = "SELECT deviceID,deviceName, deviceType,loraID,rainDailyMM,rainDate from rain_daily_history where deviceID = '" + deviceID + "' " + selector + " order by rainDate asc limit 365";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName"); 
                        String deviceType = rs.getString("deviceType");
                        String loraID = rs.getString("loraID");
                        String rainDailyMM = rs.getString("rainDailyMM");
                        String rainDate = rs.getString("rainDate");

                        JSONObject rainGaugeHistory = new JSONObject();
                        
                        rainGaugeHistory.put("rainDailyMM",rainDailyMM);
                        rainGaugeHistory.put("rainDate",rainDate);
                
                        rainGaugeDailyHistory.put(rainGaugeHistory);
                }
                JSONObject rainGaugeHistory = new JSONObject();
                rainGaugeHistory.put("rainGaugeDailyHistory", rainGaugeDailyHistory);
                out.print(rainGaugeHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getTankAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray tankData = new JSONArray();       
                stmt = dbcon.createStatement();
                String sql;
                ResultSet rs;
                JSONObject tankdetails = new JSONObject();

                // tankDailyAverage
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as tankDailyAverage from tank_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate()";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);

                while (rs.next())
                {
                        String tankDailyAverage = rs.getString("tankDailyAverage");
                        //System.out.println(tankDailyAverage);                        
                        tankdetails.put("tankDailyAverage",tankDailyAverage);
                }

                // tankWeeklyAverage
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as tankWeeklyAverage from tank_daily_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);
                while (rs.next())
                {
                        String tankWeeklyAverage = rs.getString("tankWeeklyAverage");
                        //System.out.println(tankWeeklyAverage);                        
                        tankdetails.put("tankWeeklyAverage",tankWeeklyAverage);
                }
                 // tankMonthlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as tankMonthlyAverage from tank_daily_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String tankMonthlyAverage = rs.getString("tankMonthlyAverage");
                        //System.out.println(tankMonthlyAverage);                        
                        tankdetails.put("tankMonthlyAverage",tankMonthlyAverage);
                 }
                 // tankQuarterlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  tankQuarterlyAverage from tank_daily_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String tankQuarterlyAverage = rs.getString("tankQuarterlyAverage");
                        //System.out.println(tankQuarterlyAverage);                        
                        tankdetails.put("tankQuarterlyAverage",tankQuarterlyAverage);
                 }
                 // tankYearlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  tankYearlyAverage from tank_daily_history where deviceID = '" + deviceID + "' and year(cast(levelDate as DATE)) = year(CURDATE())";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String tankYearlyAverage = rs.getString("tankYearlyAverage");
                        //System.out.println(tankYearlyAverage);                        
                        tankdetails.put("tankYearlyAverage",tankYearlyAverage);
                 }
                 // tankAllTimeAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  tankAllTimeAverage from tank_daily_history where deviceID = '" + deviceID + "'";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String tankAllTimeAverage = rs.getString("tankAllTimeAverage");
                        //System.out.println(tankAllTimeAverage);                        
                        tankdetails.put("tankAllTimeAverage",tankAllTimeAverage);      
                 }
         
                tankData.put(tankdetails);
                JSONObject tankLevels = new JSONObject();
                tankLevels.put("tankDetail", tankData);
                out.print(tankLevels.toString());
               // System.out.println("Output:");
                //System.out.println(tankLevels.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getFlowMeterAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray flowMeterData = new JSONArray();       
                stmt = dbcon.createStatement();
                String sql;
                ResultSet rs;
                JSONObject flowMeterdetails = new JSONObject();

                // rainDailyMM
                sql = "SELECT flowDailyL from flow_daily_history where deviceID = '" + deviceID + "' and flowDate = CURDATE()";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);

                while (rs.next())
                {
                        String flowDailyL = rs.getString("flowDailyL");
                        //System.out.println(flowDailyL);                        
                        flowMeterdetails.put("flowDailyL",flowDailyL);
                }
                // rainWeeklyTotal
                sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowWeeklyTotal from flow_daily_history where deviceID = '" + deviceID + "' and (year(flowDate) = year(curdate())) and (week(flowDate) = week(CURDATE()))";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);
                while (rs.next())
                {
                        String flowWeeklyTotal = rs.getString("flowWeeklyTotal");
                       // System.out.println(flowWeeklyTotal);                        
                        flowMeterdetails.put("flowWeeklyTotal",flowWeeklyTotal);
                }
                 // rainMonthlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowMonthlyTotal from flow_daily_history where deviceID = '" + deviceID + "' and (year(flowDate) = year(curdate())) and (month(flowDate) = month(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String flowMonthlyTotal = rs.getString("flowMonthlyTotal");
                        //System.out.println(flowMonthlyTotal);                        
                        flowMeterdetails.put("flowMonthlyTotal",flowMonthlyTotal);
                 }
                 // rainQuarterlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowQuarterlyTotal from flow_daily_history where deviceID = '" + deviceID + "' and (year(flowDate) = year(curdate())) and (quarter(flowDate) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String flowQuarterlyTotal = rs.getString("flowQuarterlyTotal");
                        //System.out.println(flowQuarterlyTotal);                        
                        flowMeterdetails.put("flowQuarterlyTotal",flowQuarterlyTotal);
                 }
                 // rainYearlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowYearlyTotal from flow_daily_history where deviceID = '" + deviceID + "' and year(flowDate) = year(CURDATE())";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String flowYearlyTotal = rs.getString("flowYearlyTotal");
                        //System.out.println(flowYearlyTotal);                        
                        flowMeterdetails.put("flowYearlyTotal",flowYearlyTotal);
                 }
                 // rainAllTimeTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowAllTimeTotal from flow_daily_history where deviceID = '" + deviceID + "'";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String flowAllTimeTotal = rs.getString("flowAllTimeTotal");
                        //System.out.println(flowAllTimeTotal);                        
                        flowMeterdetails.put("flowAllTimeTotal",flowAllTimeTotal);      
                 }

                flowMeterData.put(flowMeterdetails);
                JSONObject flowMeters = new JSONObject();
                flowMeters.put("flowMeterDetail", flowMeterData);
                out.print(flowMeters.toString());
                //System.out.println("Output:");
                //System.out.println(rainGauges.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getRainGaugeAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray rainGaugeData = new JSONArray();       
                stmt = dbcon.createStatement();
                String sql;
                ResultSet rs;
                JSONObject rainGaugedetails = new JSONObject();

                // rainDailyMM
                sql = "SELECT rainDailyMM from rain_daily_history where deviceID = '" + deviceID + "' and rainDate = CURDATE()";
                //System.out.println(sql);
                rs = stmt.executeQuery(sql);

                while (rs.next())
                {
                        String rainDailyMM = rs.getString("rainDailyMM");
                        //System.out.println(rainDailyMM);                        
                        rainGaugedetails.put("rainDailyMM",rainDailyMM);
                }
                // rainWeeklyTotal
                sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainWeeklyTotal from rain_daily_history where deviceID = '" + deviceID + "' and (year(rainDate) = year(curdate())) and (week(rainDate) = week(CURDATE()))";
               // System.out.println(sql);
                rs = stmt.executeQuery(sql);
                while (rs.next())
                {
                        String rainWeeklyTotal = rs.getString("rainWeeklyTotal");
                       // System.out.println(rainWeeklyTotal);                        
                        rainGaugedetails.put("rainWeeklyTotal",rainWeeklyTotal);
                }
                 // rainMonthlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainMonthlyTotal from rain_daily_history where deviceID = '" + deviceID + "' and (year(rainDate) = year(curdate())) and (month(rainDate) = month(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String rainMonthlyTotal = rs.getString("rainMonthlyTotal");
                       // System.out.println(rainMonthlyTotal);                        
                        rainGaugedetails.put("rainMonthlyTotal",rainMonthlyTotal);
                 }
                 // rainQuarterlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainQuarterlyTotal from rain_daily_history where deviceID = '" + deviceID + "' and (year(rainDate) = year(curdate())) and (quarter(rainDate) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String rainQuarterlyTotal = rs.getString("rainQuarterlyTotal");
                        //System.out.println(rainQuarterlyTotal);                        
                        rainGaugedetails.put("rainQuarterlyTotal",rainQuarterlyTotal);
                 }
                 // rainYearlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainYearlyTotal from rain_daily_history where deviceID = '" + deviceID + "' and year(rainDate) = year(CURDATE())";
                // System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String rainYearlyTotal = rs.getString("rainYearlyTotal");
                       // System.out.println(rainYearlyTotal);                        
                        rainGaugedetails.put("rainYearlyTotal",rainYearlyTotal);
                 }
                 // rainAllTimeTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainAllTimeTotal from rain_daily_history where deviceID = '" + deviceID + "'";
                 //System.out.println(sql);
                 rs = stmt.executeQuery(sql);
                 while (rs.next())
                 {
                        String rainAllTimeTotal = rs.getString("rainAllTimeTotal");
                        //System.out.println(rainAllTimeTotal);                        
                        rainGaugedetails.put("rainAllTimeTotal",rainAllTimeTotal);      
                 }

                rainGaugeData.put(rainGaugedetails);
                JSONObject rainGauges = new JSONObject();
                rainGauges.put("rainGaugeDetail", rainGaugeData);
                out.print(rainGauges.toString());
                //System.out.println("Output:");
                //System.out.println(rainGauges.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean saveRainGaugeSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray rainGaugeData = new JSONArray();
                        //System.out.println("saveRainGaugeSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                        //System.out.println(deviceID);
                       // System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceStatus = obj.getString("deviceStatus");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
			/*
                        String loraID = "";
                        if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        {
                                loraID = "0" + loraID_orig;
                        }
                        else
                        {
                                loraID = loraID_orig;
                        }
			*/
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        String rainAccumFreq = String.valueOf(obj.getInt("rainAccumFreq"));
                        String rainMMPerPulse = String.valueOf(obj.getFloat("rainMMPerPulse"));   
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "',rainAccumFreq='" + rainAccumFreq + "',rainMMPerPulse='" + rainMMPerPulse + "'  where deviceID='" + deviceID + "'";
                        //System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject rainGaugedetails = new JSONObject();
                                rainGaugedetails.put("deviceID", deviceID);
                                rainGaugedetails.put("deviceStatus", deviceStatus);
                                rainGaugedetails.put("deviceName", deviceName);                  
                                rainGaugedetails.put("deviceIP",deviceIP);
                                rainGaugedetails.put("loraID",loraID);
                                rainGaugedetails.put("deviceLAT",deviceLAT);
                                rainGaugedetails.put("deviceLONG",deviceLONG);
                                rainGaugedetails.put("rainAccumFreq",rainAccumFreq);
                                rainGaugedetails.put("rainMMPerPulse",rainMMPerPulse);
                                rainGaugedetails.put("responseStatus","success");
                                rainGaugeData.put(rainGaugedetails);

                        JSONObject rainGauges = new JSONObject();
                        rainGauges.put("rainGaugeData", rainGaugeData);
                        out.print(rainGauges.toString());
                        stmt.close();
                        return true;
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
        public Boolean saveFlowMeterSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray flowMeterData = new JSONArray();
                       // System.out.println("saveFlowMeterSettings");
                        String deviceID = obj.getString("deviceID");
                        String deviceStatus = obj.getString("deviceStatus");
                        String req = obj.getString("req");
                       // System.out.println(deviceID);
                      //  System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
			/*
                        String loraID = "";
                        if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        {
                                loraID = "0" + loraID_orig;
                        }
                        else
                        {
                                loraID = loraID_orig;
                        }
			*/
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        String flowAccumFreq = String.valueOf(obj.getInt("flowAccumFreq"));
                        String flowLPerPulse = String.valueOf(obj.getFloat("flowLPerPulse"));   
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "',flowAccumFreq='" + flowAccumFreq + "',flowLPerPulse='" + flowLPerPulse + "'  where deviceID='" + deviceID + "'";
                      //  System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject flowMeterdetails = new JSONObject();
                                flowMeterdetails.put("deviceID", deviceID);
                                flowMeterdetails.put("deviceStatus", deviceStatus);
                                flowMeterdetails.put("deviceName", deviceName);                  
                                flowMeterdetails.put("deviceIP",deviceIP);
                                flowMeterdetails.put("loraID",loraID);
                                flowMeterdetails.put("deviceLAT",deviceLAT);
                                flowMeterdetails.put("deviceLONG",deviceLONG);
                                flowMeterdetails.put("rainAccumFreq",flowAccumFreq);
                                flowMeterdetails.put("rainMMPerPulse",flowLPerPulse);
                                flowMeterdetails.put("responseStatus","success");
                                flowMeterData.put(flowMeterdetails);

                        JSONObject flowMeters = new JSONObject();
                        flowMeters.put("flowMeterData", flowMeterData);
                        out.print(flowMeters.toString());
                        stmt.close();
                        return true;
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
        public Boolean saveBoreSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray boreData = new JSONArray();
                        System.out.println("saveBoreSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                        System.out.println(deviceID);
                        System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceIP = obj.getString("deviceIP");
                        String deviceStatus = obj.getString("deviceStatus");
                        String loraID = String.valueOf(obj.getInt("loraID"));
			/*
                        String loraID = "";
                        if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        {
                                loraID = "0" + loraID_orig;
                        }
                        else
                        {
                                loraID = loraID_orig;
                        }
			*/
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        String flowAccumFreq = String.valueOf(obj.getInt("flowAccumFreq"));
                        String flowLPerPulse = String.valueOf(obj.getFloat("flowLPerPulse"));
                        String deviceVersion = obj.getString("deviceVersion");
                        String boreOnPulseDuration = String.valueOf(obj.getInt("boreOnPulseDuration"));
                        String deviceComm = obj.getString("deviceComm");
                        
                        
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG +  "',flowAccumFreq='" + flowAccumFreq + "',flowLPerPulse='" + flowLPerPulse;
                        sql += "',deviceVersion='" + deviceVersion;
                        sql += "',boreOnPulseDuration='" + boreOnPulseDuration;
                        sql += "',deviceComm='" + deviceComm;
                        sql += "'  where deviceID='" + deviceID + "'";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                        JSONObject boredetails = new JSONObject();
                        boredetails.put("deviceID", deviceID);
                        boredetails.put("deviceName", deviceName);                  
                        boredetails.put("deviceStatus", deviceStatus);                  
                        boredetails.put("deviceIP",deviceIP);
                        boredetails.put("loraID",loraID);
                        boredetails.put("deviceLAT",deviceLAT);
                        boredetails.put("deviceLONG",deviceLONG);
                        boredetails.put("flowAccumFreq",flowAccumFreq);
                        boredetails.put("flowLPerPulse",flowLPerPulse);
                        boredetails.put("deviceVersion",deviceVersion);
                        boredetails.put("boreOnPulseDuration",boreOnPulseDuration);
                        boredetails.put("deviceComm",deviceComm);
                        boredetails.put("responseStatus","success");
                        boreData.put(boredetails);

                        JSONObject bores = new JSONObject();
                        bores.put("boreData", boreData);
                        out.print(bores.toString());
                        stmt.close();
                        return true;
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
	public Boolean deleteDeviceJSON(PrintWriter out, String deviceID, String req)
	{
		System.out.print("deleteDeviceJSON:");
		System.out.println(deviceID);
		try
                {
                        JSONArray deviceData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
			sql = "delete from device where deviceID = '" + deviceID + "'"; 
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
		   	//Should read back the update to confirm success
                        JSONObject deviceDetails = new JSONObject();
                        deviceDetails.put("deviceID", deviceID);
                        deviceData.put(deviceDetails);
                        JSONObject devices = new JSONObject();
                        devices.put("deviceData", deviceData);
                        out.print(devices.toString());
                        stmt.close();
                        return true;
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
        public Boolean deleteUser(PrintWriter out, String userID)
	{
		System.out.print("deleteUser:");
		System.out.println(userID);
		try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
			sql = "delete from user where userID = '" + userID + "'"; 
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
		   	//Should read back the update to confirm success
                        JSONObject userDetails = new JSONObject();
                        userDetails.put("userID", userID);
                        userData.put(userDetails);
                        JSONObject users = new JSONObject();
                        users.put("userData", userData);
                        out.print(users.toString());
                        stmt.close();
                        return true;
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
        public Boolean addUser(PrintWriter out, String state, String userID, String userName, String userEmail, String userPassword, String userRole)
        {
                System.out.print("addUser:");
                System.out.println(userID);
                char[] pw = userPassword.toCharArray();
                String hash;
                try
                {
                        hash = PasswordHasher.hash(pw);
                        System.out.println("Hashed password: " + hash);
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "INSERT INTO user (userID, userName, email, password_hash, role) VALUES ('" + userID + "', '" + userName + "', '" + userEmail + "','" + hash + "', '" + userRole + "')";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        //Should read back the update to confirm success
                        JSONObject userDetails = new JSONObject();
                        userDetails.put("userID", userID);
                        userData.put(userDetails);
                        JSONObject users = new JSONObject();
                        users.put("userData", userData);
                        out.print(users.toString());
                        stmt.close();
                        return true;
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
        public Boolean registerGateway(PrintWriter out, String gatewayID, String gatewayName, String gatewayIP, String gatewayLAT, String gatewayLONG)
        {
                System.out.print("registerGateway:");
                System.out.println(gatewayID);

                try
                {
                        JSONArray gatewayData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "INSERT INTO gateway (gatewayID, gatewayName, gatewayIP, gatewayLAT, gatewayLONG) VALUES ('" + gatewayID + "', '" + gatewayName + "', '" + gatewayIP + "','" + gatewayLAT + "', '" + gatewayLONG + "')";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        //Should read back the update to confirm success
                        JSONObject gatewayDetails = new JSONObject();
                        gatewayDetails.put("gatewayID", gatewayID);
                        gatewayData.put(gatewayDetails);
                        JSONObject gateways = new JSONObject();

                        gateways.put("gatewayData", gatewayData);
                        out.print(gateways.toString());
                        stmt.close();
                        return true;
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
        public Boolean registerUser(PrintWriter out, String userID, String userName, String gatewayID, String gatewayName, String userEmail, String userPassword, String userRole)
        {
                System.out.print("addUser:");
                System.out.println(userID);
                char[] pw = userPassword.toCharArray();
                String hash;
                try
                {
                        hash = PasswordHasher.hash(pw);
                        System.out.println("Hashed password: " + hash);
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "INSERT INTO user (userID, userName, email, password_hash, gateway_hash,gatewayName, role) VALUES ('" + userID + "', '" + userName + "', '" + userEmail + "','" + hash + "', '" + gatewayID + "', '" + gatewayName + "', '" + userRole + "')";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        //Should read back the update to confirm success
                        JSONObject userDetails = new JSONObject();
                        userDetails.put("userID", userID);
                        userData.put(userDetails);
                        JSONObject users = new JSONObject();
                        users.put("userData", userData);
                        out.print(users.toString());
                        stmt.close();
                        return true;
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
        public Boolean finduserIdByEmail(PrintWriter out, String email, String req)
        {
               
                return true;
        }
        public String findEmailByUserID(String userID)
        {
                String email = "";
                try
		{      
                        stmt = dbcon.createStatement();
        	        String sql;
                
                        sql = "SELECT email from user where userID='" + userID + "'";
                        System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                email = rs.getString("email");
                        }
                        rs.close();
                        stmt.close();
		}
		catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return "";
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
			return  "";
                }
                return email;
        }
        public String findUserIDByEmail(String email)
        {
                String userID = "";
                try
		{      
                        stmt = dbcon.createStatement();
        	        String sql;
                
                        sql = "SELECT userID from user where email='" + email + "'";
                        System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                userID = rs.getString("userID");
                        }
                        rs.close();
                        stmt.close();
		}
		catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return "";
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
			return  "";
                }
                return userID;
        }
        public Boolean updatePassword(String userID, String newPassword)
        {
                char[] pw = newPassword.toCharArray();
                String hash;
                try
                {
                        hash = PasswordHasher.hash(pw);
                        System.out.println("Hashed password: " + hash);
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "UPDATE user SET password_hash='" + hash + "' WHERE userID='" + userID + "'";
                        System.out.println(sql);
                        stmt.executeUpdate(sql);        
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                        return false;
                }
                return true;
        }
        public Boolean isValidPasswordResetToken(String tokenHash)
        {
                return true;
        }
        public void deletePasswordResetTokenByUserId(String userID)
        {
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "DELETE FROM password_reset_tokens WHERE userId='" + userID + "'";
                        stmt.executeUpdate(sql);
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
        }
        public void savePasswordResetToken(PasswordResetToken token)
        {
                try
                {
                        //stmt = dbcon.createStatement();
                        String sql = "INSERT INTO password_reset_tokens (token_hash, userId, expires_at, used) VALUES (?, ?, ?, ?)";
                        PreparedStatement stmt = dbcon.prepareStatement(sql);
                        stmt.setString(1, token.getTokenHash());
                        stmt.setString(2, token.getUserId());
                        stmt.setTimestamp(3, Timestamp.from(token.getExpiresAt()));
                        stmt.setBoolean(4, token.isUsed());
                        stmt.executeUpdate();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
        }
        public PasswordResetToken getPasswordResetTokenByHash(String tokenHash)
        {
                PasswordResetToken token = null;
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "SELECT * FROM password_reset_tokens WHERE token_hash='" + tokenHash + "'";
                        ResultSet rs = stmt.executeQuery(sql);
                        if (rs.next())
                        {
                                token = new PasswordResetToken();
                                token.setId(rs.getLong("id"));
                                token.setTokenHash(rs.getString("token_hash"));
                                token.setUserId(rs.getString("userId"));
                                token.setExpiresAt(rs.getTimestamp("expires_at").toInstant());
                                token.setUsed(rs.getBoolean("used"));
                        }
                        rs.close();
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
                return token;
        }
        public void markPasswordResetTokenAsUsed(long id)
        {
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "UPDATE password_reset_tokens SET used=1 WHERE id=" + id;
                        stmt.executeUpdate(sql);
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
        }
        public Boolean getRainGaugeSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray rainGaugeData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate from device where deviceID='" + deviceID + "'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String rainMMPerPulse = rs.getString("rainMMPerPulse");
                        String rainMMPerScan = rs.getString("rainMMPerScan");
                        String rainPulsesPerScan = rs.getString("rainPulsesPerScan");
                        String rainingFlag = rs.getString("rainingFlag");
                        String rainTimeStamp = rs.getString("rainTimeStamp");
                        String rainAccumFreq = rs.getString("rainAccumFreq");
                        String rainDate = rs.getString("rainDate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject rainGaugedetails = new JSONObject();
                        rainGaugedetails.put("deviceID", deviceID);
                        rainGaugedetails.put("deviceStatus", deviceStatus);
                        rainGaugedetails.put("deviceName", deviceName);
                        rainGaugedetails.put("deviceMode",deviceMode);
                        rainGaugedetails.put("deviceStatusDate",deviceStatusDate);
                        rainGaugedetails.put("deviceType",deviceType);
                        rainGaugedetails.put("deviceIP",deviceIP);
                        rainGaugedetails.put("loraID",loraID);
                        rainGaugedetails.put("deviceLAT",deviceLAT);
                        rainGaugedetails.put("deviceLONG",deviceLONG);

                        rainGaugedetails.put("rainMMPerPulse",rainMMPerPulse);
                        rainGaugedetails.put("rainMMPerScan",rainMMPerScan);
                        rainGaugedetails.put("rainPulsesPerScan",rainPulsesPerScan);
                        rainGaugedetails.put("rainingFlag",rainingFlag);
                        rainGaugedetails.put("rainTimeStamp",rainTimeStamp);
                        rainGaugedetails.put("rainAccumFreq",rainAccumFreq);
                        rainGaugedetails.put("rainDate",rainDate);
                         
                        rainGaugeData.put(rainGaugedetails);
                }
                JSONObject rainGauges = new JSONObject();
                rainGauges.put("rainGaugeData", rainGaugeData);
                out.print(rainGauges.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWindSensorSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray windSensorData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceVersion,deviceBattery,deviceUID,deviceStatus deviceStatusDate from device where deviceID='" + deviceID + "'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String windSpeed = rs.getString("windSpeed");
                        String windDirection = rs.getString("windDirection");
                        String windCompassDirection = rs.getString("windCompassDirection");
                        String windGust = rs.getString("windGust");
                        String windTimeStamp = rs.getString("windTimeStamp");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject windSensordetails = new JSONObject();
                        windSensordetails.put("deviceID", deviceID);
                        windSensordetails.put("deviceStatus", deviceStatus);
                        windSensordetails.put("deviceName", deviceName);
                        windSensordetails.put("deviceMode",deviceMode);
                        windSensordetails.put("deviceStatusDate",deviceStatusDate);
                        windSensordetails.put("deviceType",deviceType);
                        windSensordetails.put("deviceIP",deviceIP);
                        windSensordetails.put("loraID",loraID);
                        windSensordetails.put("deviceLAT",deviceLAT);
                        windSensordetails.put("deviceLONG",deviceLONG);

                        windSensordetails.put("windSpeed",windSpeed);
                        windSensordetails.put("windDirection",windDirection);
                        windSensordetails.put("windCompassDirection",windCompassDirection);
                        windSensordetails.put("windGust",windGust);
                        windSensordetails.put("windTimeStamp",windTimeStamp);
                        windSensordetails.put("deviceBattery",deviceBattery);
                        windSensordetails.put("deviceUID",deviceUID);
                        windSensordetails.put("deviceVersion",deviceVersion);
                        windSensordetails.put("deviceStatus",deviceStatus);
                         
                        windSensorData.put(windSensordetails);
                }
                JSONObject windSensors = new JSONObject();
                windSensors.put("windSensorData", windSensorData);
                out.print(windSensors.toString());
                //System.out.println(windSensors.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWindSensorListJSON(PrintWriter out)
	{
		try
		{
                JSONArray windSensorData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp, deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion from device where deviceType = 'WindSensor'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");

                        String windSpeed = rs.getString("windSpeed");
                        String windDirection = rs.getString("windDirection");
                        String windCompassDirection = rs.getString("windCompassDirection");
                        String windGust = rs.getString("windGust");
                        String windTimeStamp = rs.getString("windTimeStamp");
                      

                        String deviceStatusDate = rs.getString("deviceStatusDate");
			String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
        
                        JSONObject windSensordetails = new JSONObject();
                        windSensordetails.put("deviceID", deviceID);
                        windSensordetails.put("deviceStatus", deviceStatus);
                        windSensordetails.put("deviceName", deviceName);
                        windSensordetails.put("deviceMode",deviceMode);
                        windSensordetails.put("deviceStatusDate",deviceStatusDate);
                        windSensordetails.put("deviceType",deviceType);
                        windSensordetails.put("deviceIP",deviceIP);
                        windSensordetails.put("loraID",loraID);
                        windSensordetails.put("deviceLAT",deviceLAT);
                        windSensordetails.put("deviceLONG",deviceLONG);

                        windSensordetails.put("windSpeed",windSpeed);
                        windSensordetails.put("windDirection",windDirection);
                        windSensordetails.put("windCompassDirection",windCompassDirection);
                        windSensordetails.put("windGust",windGust);
                        windSensordetails.put("windTimeStamp",windTimeStamp);
                      
			windSensordetails.put("deviceComm",deviceComm);
                        windSensordetails.put("deviceBattery",deviceBattery);
                        windSensordetails.put("deviceUID",deviceUID);
                        windSensordetails.put("deviceVersion",deviceVersion);
                         
                        windSensorData.put(windSensordetails);
                }
                JSONObject windSensors = new JSONObject();
                windSensors.put("windSensorData", windSensorData);
                out.print(windSensors.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWindSensorListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray windSensorData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion from device where deviceType = 'WindSensor'";
		sql+= " and deviceStatus = '" + state + "'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");

                        String windSpeed = rs.getString("windSpeed");
                        String windDirection = rs.getString("windDirection");
                        String windCompassDirection = rs.getString("windCompassDirection");
                        String windGust = rs.getString("windGust");
                        String windTimeStamp = rs.getString("windTimeStamp");
                     
                     

                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");

			JSONObject windSensordetails = new JSONObject();
                        windSensordetails.put("deviceID", deviceID);
                        windSensordetails.put("deviceStatus", deviceStatus);
                        windSensordetails.put("deviceName", deviceName);
                        windSensordetails.put("deviceMode",deviceMode);
                        windSensordetails.put("deviceStatusDate",deviceStatusDate);
                        windSensordetails.put("deviceType",deviceType);
                        windSensordetails.put("deviceIP",deviceIP);
                        windSensordetails.put("loraID",loraID);
                        windSensordetails.put("deviceLAT",deviceLAT);
                        windSensordetails.put("deviceLONG",deviceLONG);

                        windSensordetails.put("windSpeed",windSpeed);
                        windSensordetails.put("windDirection",windDirection);
                        windSensordetails.put("windCompassDirection",windCompassDirection);
                        windSensordetails.put("windGust",windGust);
                        windSensordetails.put("windTimeStamp",windTimeStamp);
                        
                        windSensordetails.put("deviceComm",deviceComm);
                        windSensordetails.put("deviceBattery",deviceBattery);
                        windSensordetails.put("deviceUID",deviceUID);
                        windSensordetails.put("deviceVersion",deviceVersion);

                        windSensorData.put(windSensordetails);
                }
                JSONObject windSensors = new JSONObject();
                windSensors.put("windSensorData", windSensorData);
                out.print(windSensors.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
                return true;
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
        public Boolean saveWindSensorSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray windSensorData = new JSONArray();
                        //System.out.println("saveRainGaugeSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                        //System.out.println(deviceID);
                       // System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceStatus = obj.getString("deviceStatus");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
			/*
                        String loraID = "";
                        if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        {
                                loraID = "0" + loraID_orig;
                        }
                        else
                        {
                                loraID = loraID_orig;
                        }
			*/
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                      
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "'  where deviceID='" + deviceID + "'";
                        //System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject windSensordetails = new JSONObject();
                                windSensordetails.put("deviceID", deviceID);
                                windSensordetails.put("deviceStatus", deviceStatus);
                                windSensordetails.put("deviceName", deviceName);                  
                                windSensordetails.put("deviceIP",deviceIP);
                                windSensordetails.put("loraID",loraID);
                                windSensordetails.put("deviceLAT",deviceLAT);
                                windSensordetails.put("deviceLONG",deviceLONG);
                                windSensordetails.put("responseStatus","success");
                                windSensorData.put(windSensordetails);

                        JSONObject windSensors = new JSONObject();
                        windSensors.put("windSensorData", windSensorData);
                        out.print(windSensors.toString());
                        stmt.close();
                        return true;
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
        public Boolean getWindSensorAllDetailJSON(PrintWriter out, String deviceID)
        {
		try
                {
                JSONArray windSensorData = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceVersion,deviceBattery,deviceUID,deviceStatus deviceStatusDate from device where deviceID='" + deviceID + "'";
                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
		{
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String windSpeed = rs.getString("windSpeed");
                        String windDirection = rs.getString("windDirection");
                        String windCompassDirection = rs.getString("windCompassDirection");
                        String windGust = rs.getString("windGust");
                        String windTimeStamp = rs.getString("windTimeStamp");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
		
			
                        JSONObject windSensordetails = new JSONObject();
                        windSensordetails.put("deviceID", deviceID);
                        windSensordetails.put("deviceStatus", deviceStatus);
                        windSensordetails.put("deviceName", deviceName);
                        windSensordetails.put("deviceMode",deviceMode);
                        windSensordetails.put("deviceStatusDate",deviceStatusDate);
                        windSensordetails.put("deviceType",deviceType);
                        windSensordetails.put("deviceIP",deviceIP);
                        windSensordetails.put("loraID",loraID);
                        windSensordetails.put("deviceLAT",deviceLAT);
                        windSensordetails.put("deviceLONG",deviceLONG);

                        windSensordetails.put("windSpeed",windSpeed);
                        windSensordetails.put("windDirection",windDirection);
                        windSensordetails.put("windCompassDirection",windCompassDirection);
                        windSensordetails.put("windGust",windGust);
                        windSensordetails.put("windTimeStamp",windTimeStamp);
                        windSensordetails.put("deviceBattery",deviceBattery);
                        windSensordetails.put("deviceUID",deviceUID);
                        windSensordetails.put("deviceVersion",deviceVersion);
                        windSensordetails.put("deviceStatus",deviceStatus);

                        windSensorData.put(windSensordetails);

		}
                JSONObject windSensors = new JSONObject();
                windSensors.put("windSensorData", windSensorData);
                out.print(windSensors.toString());
                //System.out.println(windSensors.toString());
                rs.close();
                stmt.close();
                return true;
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
	public Boolean getWindSensorIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate)
        {
                try
                {
                JSONArray windSensorDailyHistory = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;
                String selector;


		//sql = "select windSpeed,windDirection,windCompassDirection,windTimeStamp, cast(deviceStatusDate as TIME) as windTime, cast(deviceStatusDate as DATE) as deviceStatusDate, deviceStatusDate as windDateTime from wind_history where deviceID = '" + deviceID + "' and cast(deviceStatusDate as DATE) = curdate() order by windTime desc";
		//sql += " limit 100 "; // temporary limit to stop errors on the ap
                sql = "SELECT DATE_FORMAT(deviceStatusDate, '%H:00:00') AS hour,";
                sql += " ROUND(MAX(windSpeed), 0) AS max_wind_speed,";
                sql += " ROUND(MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360), 0) AS avg_wind_direction,";
                sql += " CASE";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 0 AND 22.5 THEN 'N'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 22.5 AND 67.5 THEN 'NE'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 67.5 AND 112.5 THEN 'E'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 112.5 AND 157.5 THEN 'SE'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 157.5 AND 202.5 THEN 'S'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 202.5 AND 247.5 THEN 'SW'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 247.5 AND 292.5 THEN 'W'";
                sql += " WHEN MOD(DEGREES(ATAN2(";
                sql += " AVG(SIN(RADIANS(windDirection))),";
                sql += " AVG(COS(RADIANS(windDirection)))";
                sql += ")) + 360, 360) BETWEEN 292.5 AND 337.5 THEN 'NW'";
                sql += " ELSE 'N'";
                sql += " END AS compass_heading";
                sql += " FROM wind_history";
                sql += " WHERE DATE(deviceStatusDate) = '" + selectedDate + "'"; 
                sql += " GROUP BY DATE_FORMAT(deviceStatusDate, '%H')";
                
               
        
                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String windSpeed = rs.getString("max_wind_speed");
                        String windDirection = rs.getString("avg_wind_direction");
                        String windCompassDirection = rs.getString("compass_heading");
                        String windDateTime = rs.getString("hour");

                        JSONObject windHistoryRecord = new JSONObject();

                        windHistoryRecord.put("windSpeed",windSpeed);
                        windHistoryRecord.put("windDirection",windDirection);
                        windHistoryRecord.put("windCompassDirection",windCompassDirection);
                        windHistoryRecord.put("windDateTime",windDateTime);

                        windSensorDailyHistory.put(windHistoryRecord);
                }
		JSONObject windHistory = new JSONObject();
                windHistory.put("windSensorDailyHistory",windSensorDailyHistory);
                out.print(windHistory.toString());
                //System.out.println("Output:");
                //System.out.println(windHistory.toString());
                rs.close();
                stmt.close();
                return true;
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
	public Boolean getWindSensorDirectionHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate)
        {
		try
                {
                JSONArray windSensorDailyHistory = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;
		String selector = " WHERE cast(deviceStatusDate as DATE) = curdate()";
		
		if (req.equals("Daily_Speed_Direction_Weekly"))
                {
                        selector = " WHERE year(cast(deviceStatusDate as DATE)) = year(curdate()) and week(cast(deviceStatusDate as DATE)) = week(curdate())";
                }
                // Monthly
                if (req.equals("Daily_Speed_Direction_Monthly"))
                {
			selector = " WHERE year(cast(deviceStatusDate as DATE)) = year(curdate()) and month(cast(deviceStatusDate as DATE)) = month(curdate())";	
                }
                // Quarterly
                if (req.equals("Daily_Speed_Direction_Quarterly"))
                {
			selector = " WHERE year(cast(deviceStatusDate as DATE)) = year(curdate()) and quarter(cast(deviceStatusDate as DATE)) = quarter(curdate())";
                }
                // Yearly
                if (req.equals("Daily_Speed_Direction_Yearly"))
                {
			 selector = " WHERE year(cast(deviceStatusDate as DATE)) = year(curdate())";
                }
                // All Time
                if (req.equals("Daily_Speed_Direction_AllTime"))
                {
                        selector = " ";
                }
                 // Daily
                 if (req.equals("Daily_Speed_Direction"))
                 {
                         //selector = "  WHERE cast(deviceStatusDate as DATE) = curdate() ";
                         selector = "  WHERE date(deviceStatusDate) = '" + selectedDate + "'"; 
                 }

		sql = "select";
		sql+= " CASE WHEN windSpeed = '0' THEN '0'";
		sql+= " WHEN windSpeed > '0' AND windSpeed <= '5' THEN '0-5'";
            	sql+= " WHEN windSpeed > '5' AND windSpeed <= '10' THEN '5-10'";
            	sql+= " WHEN windSpeed > '10' AND windSpeed <= '15' THEN '10-15'";
            	sql+= " WHEN windSpeed > '15' AND windSpeed <= '20' THEN '15-20'";
            	sql+= " WHEN windSpeed > '20' AND windSpeed <= '25' THEN '20-25'";
            	sql+= " ELSE '>25'";
        	sql+= " END AS speedBin,";
		sql+= " CASE";
		sql+= " WHEN windCompassDirection = 'N' THEN 'N'";
            	sql+= " WHEN windCompassDirection = 'NE' THEN 'NE'";
            	sql+= " WHEN windCompassDirection = 'E' THEN 'E'";
            	sql+= " WHEN windCompassDirection = 'SE' THEN 'SE'";
            	sql+= " WHEN windCompassDirection = 'S' THEN 'S'";
            	sql+= " WHEN windCompassDirection = 'SW' THEN 'SW'";
            	sql+= " WHEN windCompassDirection = 'W' THEN 'W'";
            	sql+= " WHEN windCompassDirection = 'NW' THEN 'NW'";
            	sql+= " ELSE 'Unknown'";
        	sql+= " END AS directionSector,";
       		sql+= " COUNT(*) AS frequency";
    		sql+= " FROM wind_history";
		//sql+= " WHERE cast(deviceStatusDate as DATE) = curdate()";
		sql+= selector;
    		sql+= " GROUP BY speedBin, directionSector order by frequency desc";
			

                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String speedBin = rs.getString("speedBin");
                        String directionSector = rs.getString("directionSector");
                        String frequency = rs.getString("frequency");

                        JSONObject windHistoryRecord = new JSONObject();

                        windHistoryRecord.put("speedBin",speedBin);
                        windHistoryRecord.put("directionSector",directionSector);
                        windHistoryRecord.put("frequency",frequency);

                        windSensorDailyHistory.put(windHistoryRecord);
                }


		JSONObject windHistory = new JSONObject();
                windHistory.put("windSensorDailyHistory",windSensorDailyHistory);
                out.print(windHistory.toString());
                //System.out.println("Output:");
                //System.out.println(windHistory.toString());
                //rs.close();
                stmt.close();
                return true;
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

        public Boolean getFlowMeterSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray flowMeterData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate from device where deviceID='" + deviceID + "'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowingFlag = rs.getString("flowingFlag");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
                        String flowDate = rs.getString("flowDate");
                        String flowRate = rs.getString("flowRate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject flowMeterdetails = new JSONObject();
                        flowMeterdetails.put("deviceID", deviceID);
                        flowMeterdetails.put("deviceStatus", deviceStatus);
                        flowMeterdetails.put("deviceName", deviceName);
                        flowMeterdetails.put("deviceMode",deviceMode);
                        flowMeterdetails.put("deviceStatusDate",deviceStatusDate);
                        flowMeterdetails.put("deviceType",deviceType);
                        flowMeterdetails.put("deviceIP",deviceIP);
                        flowMeterdetails.put("loraID",loraID);
                        flowMeterdetails.put("deviceLAT",deviceLAT);
                        flowMeterdetails.put("deviceLONG",deviceLONG);

                        flowMeterdetails.put("flowLPerPulse",flowLPerPulse);
                        flowMeterdetails.put("flowLPerScan",flowLPerScan);
                        flowMeterdetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        flowMeterdetails.put("flowingFlag",flowingFlag);
                        flowMeterdetails.put("flowTimeStamp",flowTimeStamp);
                        flowMeterdetails.put("flowAccumFreq",flowAccumFreq);
                        flowMeterdetails.put("flowDate",flowDate);
                        flowMeterdetails.put("flowRate",flowRate);
                         
                        flowMeterData.put(flowMeterdetails);
                }
                JSONObject flowMeters = new JSONObject();
                flowMeters.put("flowMeterData", flowMeterData);
                out.print(flowMeters.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
	 public Boolean getFlowMeterListByStatusJSON(PrintWriter out,JSONObject obj)
        {
                try
                {
                JSONArray flowMeterData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion from device where deviceType = 'FlowMeter'";
		sql+= " and deviceStatus = '" + state + "'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowingFlag = rs.getString("flowingFlag");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
                        String flowDate = rs.getString("flowDate");
                        String flowRate = rs.getString("flowRate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");

			 JSONObject flowMeterdetails = new JSONObject();
                        flowMeterdetails.put("deviceID", deviceID);
                        flowMeterdetails.put("deviceStatus", deviceStatus);
                        flowMeterdetails.put("deviceName", deviceName);
                        flowMeterdetails.put("deviceMode",deviceMode);
                        flowMeterdetails.put("deviceStatusDate",deviceStatusDate);
                        flowMeterdetails.put("deviceType",deviceType);
                        flowMeterdetails.put("deviceIP",deviceIP);
                        flowMeterdetails.put("loraID",loraID);
                        flowMeterdetails.put("deviceLAT",deviceLAT);
                        flowMeterdetails.put("deviceLONG",deviceLONG);

                        flowMeterdetails.put("flowLPerPulse",flowLPerPulse);
                        flowMeterdetails.put("flowLPerScan",flowLPerScan);
                        flowMeterdetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        flowMeterdetails.put("flowingFlag",flowingFlag);
                        flowMeterdetails.put("flowTimeStamp",flowTimeStamp);
                        flowMeterdetails.put("flowAccumFreq",flowAccumFreq);
                        flowMeterdetails.put("flowDate",flowDate);
                        flowMeterdetails.put("flowRate",flowRate);
                        flowMeterdetails.put("deviceComm",deviceComm);
                        flowMeterdetails.put("deviceBattery",deviceBattery);
                        flowMeterdetails.put("deviceUID",deviceUID);
                        flowMeterdetails.put("deviceVersion",deviceVersion);

                        flowMeterData.put(flowMeterdetails);
                }
                JSONObject flowMeters = new JSONObject();
                flowMeters.put("flowMeterData", flowMeterData);
                out.print(flowMeters.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
                return true;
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

        public Boolean getFlowMeterListJSON(PrintWriter out)
	{
		try
		{
                JSONArray flowMeterData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion from device where deviceType = 'FlowMeter'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowingFlag = rs.getString("flowingFlag");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
                        String flowDate = rs.getString("flowDate");
                        String flowRate = rs.getString("flowRate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
        
                        JSONObject flowMeterdetails = new JSONObject();
                        flowMeterdetails.put("deviceID", deviceID);
                        flowMeterdetails.put("deviceStatus", deviceStatus);
                        flowMeterdetails.put("deviceName", deviceName);
                        flowMeterdetails.put("deviceMode",deviceMode);
                        flowMeterdetails.put("deviceStatusDate",deviceStatusDate);
                        flowMeterdetails.put("deviceType",deviceType);
                        flowMeterdetails.put("deviceIP",deviceIP);
                        flowMeterdetails.put("loraID",loraID);
                        flowMeterdetails.put("deviceLAT",deviceLAT);
                        flowMeterdetails.put("deviceLONG",deviceLONG);

                        flowMeterdetails.put("flowLPerPulse",flowLPerPulse);
                        flowMeterdetails.put("flowLPerScan",flowLPerScan);
                        flowMeterdetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        flowMeterdetails.put("flowingFlag",flowingFlag);
                        flowMeterdetails.put("flowTimeStamp",flowTimeStamp);
                        flowMeterdetails.put("flowAccumFreq",flowAccumFreq);
                        flowMeterdetails.put("flowDate",flowDate);
                        flowMeterdetails.put("flowRate",flowRate);
                        flowMeterdetails.put("deviceComm",deviceComm);
                        flowMeterdetails.put("deviceBattery",deviceBattery);
                        flowMeterdetails.put("deviceUID",deviceUID);
                        flowMeterdetails.put("deviceVersion",deviceVersion);
                        
                        flowMeterData.put(flowMeterdetails);
                }
                JSONObject flowMeters = new JSONObject();
                flowMeters.put("flowMeterData", flowMeterData);
                out.print(flowMeters.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
	public Boolean getRainGaugeListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray rainGaugeData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion,rainDailyMM from device where deviceType = 'RainGauge'";
		sql+= " and deviceStatus = '" + state + "'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String rainMMPerPulse = rs.getString("rainMMPerPulse");
                        String rainMMPerScan = rs.getString("rainMMPerScan");
                        String rainPulsesPerScan = rs.getString("rainPulsesPerScan");
                        String rainingFlag = rs.getString("rainingFlag");
                        String rainTimeStamp = rs.getString("rainTimeStamp");
                        String rainAccumFreq = rs.getString("rainAccumFreq");
                        String rainDate = rs.getString("rainDate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
                        String rainDailyMM = rs.getString("rainDailyMM");


			JSONObject rainGaugedetails = new JSONObject();
                        rainGaugedetails.put("deviceID", deviceID);
                        rainGaugedetails.put("deviceStatus", deviceStatus);
                        rainGaugedetails.put("deviceName", deviceName);
                        rainGaugedetails.put("deviceMode",deviceMode);
                        rainGaugedetails.put("deviceStatusDate",deviceStatusDate);
                        rainGaugedetails.put("deviceType",deviceType);
                        rainGaugedetails.put("deviceIP",deviceIP);
                        rainGaugedetails.put("loraID",loraID);
                        rainGaugedetails.put("deviceLAT",deviceLAT);
                        rainGaugedetails.put("deviceLONG",deviceLONG);

                        rainGaugedetails.put("rainMMPerPulse",rainMMPerPulse);
                        rainGaugedetails.put("rainMMPerScan",rainMMPerScan);
                        rainGaugedetails.put("rainPulsesPerScan",rainPulsesPerScan);
                        rainGaugedetails.put("rainingFlag",rainingFlag);
                        rainGaugedetails.put("rainTimeStamp",rainTimeStamp);
                        rainGaugedetails.put("rainAccumFreq",rainAccumFreq);
                        rainGaugedetails.put("rainDate",rainDate);
                        rainGaugedetails.put("deviceComm",deviceComm);
                        rainGaugedetails.put("deviceBattery",deviceBattery);
                        rainGaugedetails.put("deviceUID",deviceUID);
                        rainGaugedetails.put("deviceVersion",deviceVersion);
                        rainGaugedetails.put("rainDailyMM",rainDailyMM);

                        rainGaugeData.put(rainGaugedetails);
                }
                JSONObject rainGauges = new JSONObject();
                rainGauges.put("rainGaugeData", rainGaugeData);
                out.print(rainGauges.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
                return true;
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

        public Boolean getRainGaugeListJSON(PrintWriter out)
	{
		try
		{
                JSONArray rainGaugeData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion,rainDailyMM from device where deviceType = 'RainGauge'";
                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String rainMMPerPulse = rs.getString("rainMMPerPulse");
                        String rainMMPerScan = rs.getString("rainMMPerScan");
                        String rainPulsesPerScan = rs.getString("rainPulsesPerScan");
                        String rainingFlag = rs.getString("rainingFlag");
                        String rainTimeStamp = rs.getString("rainTimeStamp");
                        String rainAccumFreq = rs.getString("rainAccumFreq");
                        String rainDate = rs.getString("rainDate");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
			String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceVersion = rs.getString("deviceVersion");
                        String rainDailyMM = rs.getString("rainDailyMM");
        
                        JSONObject rainGaugedetails = new JSONObject();
                        rainGaugedetails.put("deviceID", deviceID);
                        rainGaugedetails.put("deviceStatus", deviceStatus);
                        rainGaugedetails.put("deviceName", deviceName);
                        rainGaugedetails.put("deviceMode",deviceMode);
                        rainGaugedetails.put("deviceStatusDate",deviceStatusDate);
                        rainGaugedetails.put("deviceType",deviceType);
                        rainGaugedetails.put("deviceIP",deviceIP);
                        rainGaugedetails.put("loraID",loraID);
                        rainGaugedetails.put("deviceLAT",deviceLAT);
                        rainGaugedetails.put("deviceLONG",deviceLONG);

                        rainGaugedetails.put("rainMMPerPulse",rainMMPerPulse);
                        rainGaugedetails.put("rainMMPerScan",rainMMPerScan);
                        rainGaugedetails.put("rainPulsesPerScan",rainPulsesPerScan);
                        rainGaugedetails.put("rainingFlag",rainingFlag);
                        rainGaugedetails.put("rainTimeStamp",rainTimeStamp);
                        rainGaugedetails.put("rainAccumFreq",rainAccumFreq);
                        rainGaugedetails.put("rainDate",rainDate);
			rainGaugedetails.put("deviceComm",deviceComm);
                        rainGaugedetails.put("deviceBattery",deviceBattery);
                        rainGaugedetails.put("deviceUID",deviceUID);
                        rainGaugedetails.put("deviceVersion",deviceVersion);
                        rainGaugedetails.put("rainDailyMM",rainDailyMM);
                         
                        rainGaugeData.put(rainGaugedetails);
                }
                JSONObject rainGauges = new JSONObject();
                rainGauges.put("rainGaugeData", rainGaugeData);
                out.print(rainGauges.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
         public Boolean saveWeatherStnSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray weatherStnData = new JSONArray();
                        //System.out.println("saveWeatherStnSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                        //System.out.println(deviceID);
                       // System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceStatus = obj.getString("deviceStatus");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                      
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "'  where deviceID='" + deviceID + "'";
                        //System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);                  
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        weatherStndetails.put("responseStatus","success");
                        weatherStnData.put(weatherStndetails);

                        JSONObject weatherStns = new JSONObject();
                        weatherStns.put("weatherStnData", weatherStnData);
                        out.print(weatherStns.toString());
                        stmt.close();
                        return true;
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
         public Boolean getWeatherStnAllDetailJSON(PrintWriter out, String deviceID)
        {
                try
		{
                JSONArray weatherStnData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,pressure,altitude, deviceBattery,deviceStatusDate from device where deviceID='" + deviceID + "'";

                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceMode = rs.getString("deviceMode");
                        String temperature = rs.getString("temperature");
                        String humidity = rs.getString("humidity");
                        String altitude = rs.getString("altitude");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String pressure = rs.getString("pressure");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",temperature);
                        weatherStndetails.put("humidity",humidity);
                        weatherStndetails.put("altitude",altitude);
                        weatherStndetails.put("pressure",pressure);
                        weatherStndetails.put("deviceStatusDate",deviceStatusDate);
                        weatherStndetails.put("deviceType",deviceType);
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        
                        weatherStnData.put(weatherStndetails);
                }
                JSONObject weatherStns = new JSONObject();
                weatherStns.put("weatherStnData", weatherStnData);
                out.print(weatherStns.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWeatherStnListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray weatherStnData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,temperature,pressure,humidity,altitude,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceStatusDate,deviceComm,deviceBattery,deviceUID,deviceVersion from device where deviceType = 'WSTN'";
		sql+= " and deviceStatus = '" + state + "'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceMode = rs.getString("deviceMode");
                        String temperature = rs.getString("temperature");
                        String pressure = rs.getString("pressure");
                        String humidity = rs.getString("humidity");
                        String altitude = rs.getString("altitude");

                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");

                       
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",temperature);
                        weatherStndetails.put("humidity",humidity);
                        weatherStndetails.put("altitude",altitude);
                      
                        weatherStndetails.put("pressure",pressure);

                        weatherStndetails.put("deviceStatusDate",deviceStatusDate);
                        weatherStndetails.put("deviceType",deviceType);
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        
                        weatherStnData.put(weatherStndetails);
                }
                JSONObject weatherStns = new JSONObject();
                weatherStns.put("weatherStnData", weatherStnData);
                out.print(weatherStns.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWeatherStnSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray weatherStnData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,pressure,windSpeed,direction, rainInchesPerHour,rainTotalInches, deviceBattery,deviceStatusDate from device where deviceID='" + deviceID + "'";

                //System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceMode = rs.getString("deviceMode");
                        String temperature = rs.getString("temperature");
                        String humidity = rs.getString("humidity");
                        String windSpeed = rs.getString("windSpeed");
                        String direction = rs.getString("direction");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");

                        String rainInchesPerHour = rs.getString("rainInchesPerHour");
                        float rainMMPerHour = Float.valueOf(rainInchesPerHour) * 25.4f;
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        //String rainMMPerHour_string = Float.toString(rainMMPerHour);
                        String rainMMPerHour_string = decimalFormat.format(rainMMPerHour);

                        String rainTotalInches = rs.getString("rainTotalInches");
                        float rainTotalMM = Float.valueOf(rainTotalInches) * 25.4f;
                        //String rainTotalMM_string = Float.toString(rainTotalMM);
                        String rainTotalMM_string = decimalFormat.format(rainTotalMM);

                        String pressure = rs.getString("pressure");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",temperature);
                        weatherStndetails.put("humidity",humidity);
                        weatherStndetails.put("windSpeed",windSpeed);
                        weatherStndetails.put("direction",getCompassPoint(direction));
                        weatherStndetails.put("pressure",pressure);
                        weatherStndetails.put("rainMMPerHour",rainMMPerHour_string);
                        weatherStndetails.put("rainTotalMM",rainTotalMM_string);
                        weatherStndetails.put("deviceStatusDate",deviceStatusDate);
                        weatherStndetails.put("deviceType",deviceType);
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        
                        weatherStnData.put(weatherStndetails);
                }
                JSONObject weatherStns = new JSONObject();
                weatherStns.put("weatherStnData", weatherStnData);
                out.print(weatherStns.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWeatherStnListJSON(PrintWriter out)
	{
		try
		{
                JSONArray weatherStnData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,windSpeed,direction, rainInchesPerHour,rainTotalInches,pressure, deviceBattery, deviceStatusDate from device where deviceType = 'WSTN'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceMode = rs.getString("deviceMode");
                        String temperature = rs.getString("temperature");
                        String humidity = rs.getString("humidity");
                        String windSpeed = rs.getString("windSpeed");
                        String direction = rs.getString("direction");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");

                        String rainInchesPerHour = rs.getString("rainInchesPerHour");
                        float rainMMPerHour = Float.valueOf(rainInchesPerHour) * 25.4f;
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        //String rainMMPerHour_string = Float.toString(rainMMPerHour);
                        String rainMMPerHour_string = decimalFormat.format(rainMMPerHour);

                        String rainTotalInches = rs.getString("rainTotalInches");
                        float rainTotalMM = Float.valueOf(rainTotalInches) * 25.4f;
                        //String rainTotalMM_string = Float.toString(rainTotalMM);
                        String rainTotalMM_string = decimalFormat.format(rainTotalMM);

                        String pressure = rs.getString("pressure");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",temperature);
                        weatherStndetails.put("humidity",humidity);
                        weatherStndetails.put("windSpeed",windSpeed);
                        weatherStndetails.put("direction",getCompassPoint(direction));
                        weatherStndetails.put("pressure",pressure);
                        weatherStndetails.put("rainMMPerHour",rainMMPerHour_string);
                        weatherStndetails.put("rainTotalMM",rainTotalMM_string);
                        weatherStndetails.put("deviceStatusDate",deviceStatusDate);
                        weatherStndetails.put("deviceType",deviceType);
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        
                        weatherStnData.put(weatherStndetails);
                }
                JSONObject weatherStns = new JSONObject();
                weatherStns.put("weatherStnData", weatherStnData);
                out.print(weatherStns.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWeatherStnIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate)
        {
                try
		{
                JSONArray weatherStnDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;
                
                sql =  "SELECT DATE_FORMAT(deviceStatusDate, '%H:00:00') AS hour_bucket,";
                sql += " ROUND(AVG(temperature),2) AS avg_temperature";
                sql += ", ROUND(AVG(humidity),0) AS avg_humidity";
                sql += ", ROUND(AVG(pressure),0) AS avg_pressure"; 
                //sql += " FROM weather_history WHERE date(deviceStatusDate) = CURDATE()";
                sql += " FROM weather_history WHERE date(deviceStatusDate) = '" + selectedDate + "'";                                                                                                                                                                                                                          
                sql += " AND deviceID = '" + deviceID + "'";
                sql += " GROUP BY DATE_FORMAT(deviceStatusDate, '%Y-%m-%d %H:00:00')";
                sql += " ORDER BY hour_bucket;";

                System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
        
                        String temperature = rs.getString("avg_temperature");
                        String humidity = rs.getString("avg_humidity");
                        String pressure = rs.getString("avg_pressure");
                        String hour = rs.getString("hour_bucket");
                        JSONObject weatherStnHistory = new JSONObject();

                        weatherStnHistory.put("temperature",temperature);
                        weatherStnHistory.put("humidity",humidity);
                        weatherStnHistory.put("pressure",pressure);
                        weatherStnHistory.put("hour",hour);

                        weatherStnDailyHistory.put(weatherStnHistory);
                }
                
                JSONObject weatherStnHistory = new JSONObject();
                weatherStnHistory.put("weatherStnDailyHistory", weatherStnDailyHistory);
                out.print(weatherStnHistory.toString());
                //System.out.println("Output:");
                //System.out.println(rainGaugeHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean getWeatherStnDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
               
                return true;

        }
        public Boolean saveFenceSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray fenceData = new JSONArray();
                       // System.out.println("saveFenceSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                       // System.out.println(deviceID);
                       // System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceIP = obj.getString("deviceIP");
                        String deviceStatus = obj.getString("deviceStatus");
                        String loraID = String.valueOf(obj.getInt("loraID"));
			/*
                        String loraID = "";
                        if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        {
                                loraID = "0" + loraID_orig;
                        }
                        else
                        {
                                loraID = loraID_orig;
                        }
			*/
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");

                        String fenceMultiplier = String.valueOf(obj.getFloat("fenceMultiplier"));
                        String fenceOnValue = String.valueOf(obj.getInt("fenceOnValue"));
                        String fenceLowValue = String.valueOf(obj.getInt("fenceLowValue"));
                        String fenceOffValue = String.valueOf(obj.getInt("fenceOffValue"));

                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "',fenceMultiplier='" + fenceMultiplier + "',fenceOnValue='" + fenceOnValue + "',fenceLowValue='" + fenceLowValue + "',fenceOffValue='" + fenceOffValue + "'  where deviceID='" + deviceID + "'";
                       // System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject fencedetails = new JSONObject();
                                fencedetails.put("deviceID", deviceID);
                                fencedetails.put("deviceStatus", deviceStatus);
                                fencedetails.put("deviceName", deviceName);                  
                                fencedetails.put("deviceIP",deviceIP);
                                fencedetails.put("loraID",loraID);
                                fencedetails.put("deviceLAT",deviceLAT);
                                fencedetails.put("deviceLONG",deviceLONG);
                                fencedetails.put("fenceMultiplier",fenceMultiplier);
                                fencedetails.put("fenceOnValue",fenceOnValue);
                                fencedetails.put("fenceLowValue",fenceLowValue);
                                fencedetails.put("fenceOffValue",fenceOffValue);
                                fencedetails.put("responseStatus","success");
                                fenceData.put(fencedetails);

                        JSONObject fences = new JSONObject();
                        fences.put("fenceData", fenceData);
                        out.print(fences.toString());
                        stmt.close();
                        return true;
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
        public Boolean getFenceSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray fenceData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus from device where deviceID='" + deviceID + "'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String fenceOffValue = rs.getString("fenceOffValue");
                        String fenceLowValue = rs.getString("fenceLowValue");
                        String fenceOnValue = rs.getString("fenceOnValue");
                        String fenceValue = rs.getString("fenceValue");
                        String fenceVoltageRAW = rs.getString("fenceVoltage");
                        
                        float fenceVoltageFloat = Float.valueOf(fenceVoltageRAW) / 1000.0f;
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        String fenceVoltageFloat_string = decimalFormat.format(fenceVoltageFloat);
                        
                        String fenceMultiplier = rs.getString("fenceMultiplier");
                        String fenceStatus = rs.getString("fenceStatus");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
        
                        JSONObject fencedetails = new JSONObject();
                        fencedetails.put("deviceID", deviceID);
                        fencedetails.put("deviceName", deviceName);
                        fencedetails.put("deviceStatus", deviceStatus);
                        fencedetails.put("deviceMode",deviceMode);
                        fencedetails.put("fenceOffValue",fenceOffValue);
                        fencedetails.put("fenceLowValue",fenceLowValue);
                        fencedetails.put("fenceOnValue",fenceOnValue);
                        fencedetails.put("fenceValue",fenceValue);
                        fencedetails.put("fenceVoltage",fenceVoltageFloat_string);
                        fencedetails.put("fenceMultiplier",fenceMultiplier);
                        fencedetails.put("fenceStatus",fenceStatus);
                        fencedetails.put("deviceStatusDate",deviceStatusDate);
                        fencedetails.put("deviceType",deviceType);
                        fencedetails.put("deviceIP",deviceIP);
                        fencedetails.put("loraID",loraID);
                        fencedetails.put("deviceLAT",deviceLAT);
                        fencedetails.put("deviceLONG",deviceLONG);
                        
                        fenceData.put(fencedetails);
                }
                JSONObject fences = new JSONObject();
                fences.put("fenceData", fenceData);
                out.print(fences.toString());
                //System.out.println(fences.toString());
                rs.close();
                stmt.close();
		return true;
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
	 public Boolean getFenceListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray fenceData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus,deviceComm,deviceBattery,deviceVersion,deviceUID from device where deviceType = 'Fence'";
		sql+= " and deviceStatus = '" + state + "'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String fenceOffValue = rs.getString("fenceOffValue");
                        String fenceLowValue = rs.getString("fenceLowValue");
                        String fenceOnValue = rs.getString("fenceOnValue");
                        String fenceValue = rs.getString("fenceValue");
                        String fenceVoltageRAW = rs.getString("fenceVoltage");

                        float fenceVoltageFloat = Float.valueOf(fenceVoltageRAW) / 1000.0f;
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        String fenceVoltageFloat_string = decimalFormat.format(fenceVoltageFloat);

                        String fenceMultiplier = rs.getString("fenceMultiplier");
                        String fenceStatus = rs.getString("fenceStatus");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
			 JSONObject fencedetails = new JSONObject();
                        fencedetails.put("deviceID", deviceID);
                        fencedetails.put("deviceStatus", deviceStatus);
                        fencedetails.put("deviceName", deviceName);
                        fencedetails.put("deviceMode",deviceMode);
                        fencedetails.put("fenceOffValue",fenceOffValue);
                        fencedetails.put("fenceLowValue",fenceLowValue);
                        fencedetails.put("fenceOnValue",fenceOnValue);
                        fencedetails.put("fenceValue",fenceValue);
                        fencedetails.put("fenceVoltage",fenceVoltageFloat_string);
                        fencedetails.put("fenceMultiplier",fenceMultiplier);
                        fencedetails.put("fenceStatus",fenceStatus);
                        fencedetails.put("deviceStatusDate",deviceStatusDate);
                        fencedetails.put("deviceType",deviceType);
                        fencedetails.put("deviceIP",deviceIP);
                        fencedetails.put("loraID",loraID);
                        fencedetails.put("deviceLAT",deviceLAT);
                        fencedetails.put("deviceLONG",deviceLONG);
                        fencedetails.put("deviceComm",deviceComm);
                        fencedetails.put("deviceBattery",deviceBattery);
                        fencedetails.put("deviceVersion",deviceVersion);
                        fencedetails.put("deviceUID",deviceUID);

                        fenceData.put(fencedetails);
                }
                JSONObject fences = new JSONObject();
                fences.put("fenceData", fenceData);
                out.print(fences.toString());
                //System.out.println(fences.toString());
                rs.close();
                stmt.close();
                return true;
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

        public Boolean getFenceListJSON(PrintWriter out)
	{
		try
		{
                JSONArray fenceData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus,deviceComm,deviceBattery,deviceVersion,deviceUID from device where deviceType = 'Fence'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String fenceOffValue = rs.getString("fenceOffValue");
                        String fenceLowValue = rs.getString("fenceLowValue");
                        String fenceOnValue = rs.getString("fenceOnValue");
                        String fenceValue = rs.getString("fenceValue");
                        String fenceVoltageRAW = rs.getString("fenceVoltage");
                        
                        float fenceVoltageFloat = Float.valueOf(fenceVoltageRAW) / 1000.0f;
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        String fenceVoltageFloat_string = decimalFormat.format(fenceVoltageFloat);
                        
                        String fenceMultiplier = rs.getString("fenceMultiplier");
                        String fenceStatus = rs.getString("fenceStatus");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
        
                        JSONObject fencedetails = new JSONObject();
                        fencedetails.put("deviceID", deviceID);
                        fencedetails.put("deviceStatus", deviceStatus);
                        fencedetails.put("deviceName", deviceName);
                        fencedetails.put("deviceMode",deviceMode);
                        fencedetails.put("fenceOffValue",fenceOffValue);
                        fencedetails.put("fenceLowValue",fenceLowValue);
                        fencedetails.put("fenceOnValue",fenceOnValue);
                        fencedetails.put("fenceValue",fenceValue);
                        fencedetails.put("fenceVoltage",fenceVoltageFloat_string);
                        fencedetails.put("fenceMultiplier",fenceMultiplier);
                        fencedetails.put("fenceStatus",fenceStatus);
                        fencedetails.put("deviceStatusDate",deviceStatusDate);
                        fencedetails.put("deviceType",deviceType);
                        fencedetails.put("deviceIP",deviceIP);
                        fencedetails.put("loraID",loraID);
                        fencedetails.put("deviceLAT",deviceLAT);
                        fencedetails.put("deviceLONG",deviceLONG);
                        fencedetails.put("deviceComm",deviceComm);
                        fencedetails.put("deviceBattery",deviceBattery);
                        fencedetails.put("deviceVersion",deviceVersion);
                        fencedetails.put("deviceUID",deviceUID);
                        
                        fenceData.put(fencedetails);
                }
                JSONObject fences = new JSONObject();
                fences.put("fenceData", fenceData);
                out.print(fences.toString());
                //System.out.println(fences.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean saveTroughSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray troughData = new JSONArray();
                       // System.out.println("saveTroughSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                       // System.out.println(deviceID);
                       // System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceStatus = obj.getString("deviceStatus");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
                        //String loraID = "";
                        //if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        //{
                        //        loraID = "0" + loraID_orig;
                        //}
                        //else
                        //{
                        //        loraID = loraID_orig;
                        //}
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        String troughOverFlowHeight = String.valueOf(obj.getInt("troughOverFlowHeight"));
                        String troughFullHeight = String.valueOf(obj.getInt("troughFullHeight"));
                        String troughEmptyHeight = String.valueOf(obj.getInt("troughEmptyHeight"));       
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "',troughOverFlowHeight='" + troughOverFlowHeight + "',troughFullHeight='" + troughFullHeight + "',troughEmptyHeight='" + troughEmptyHeight + "'  where deviceID='" + deviceID + "'";
                       	System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject troughdetails = new JSONObject();
                                troughdetails.put("deviceID", deviceID);
                                troughdetails.put("deviceStatus", deviceStatus);
                                troughdetails.put("deviceName", deviceName);                  
                                troughdetails.put("deviceIP",deviceIP);
                                troughdetails.put("loraID",loraID);
                                troughdetails.put("deviceLAT",deviceLAT);
                                troughdetails.put("deviceLONG",deviceLONG);
                                troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                                troughdetails.put("troughFullHeight",troughFullHeight);
                                troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                                troughdetails.put("responseStatus","success");
                                troughData.put(troughdetails);

                        JSONObject troughs = new JSONObject();
                        troughs.put("troughData", troughData);
                        out.print(troughs.toString());
                        stmt.close();
                        return true;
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
        public Boolean getTroughSettingsJSON(PrintWriter out,String deviceID, String req)
        {
                try
		{
                JSONArray troughData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName,deviceLevel,deviceMode, availDepth, totalDepth, troughStatus, troughValue, deviceStatusDate, deviceType, deviceIP,loraID,deviceLAT,deviceLONG,troughOverFlowHeight,troughFullHeight,troughEmptyHeight from device where deviceID='" + deviceID + "'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String totalDepth = rs.getString("totalDepth");
                        String troughOverFlowHeight = rs.getString("troughOverFlowHeight");
                        String troughFullHeight = rs.getString("troughFullHeight");
                        String troughEmptyHeight = rs.getString("troughEmptyHeight");
                        String troughStatus = rs.getString("troughStatus");
                        String troughValue = rs.getString("troughValue");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
        
                        JSONObject troughdetails = new JSONObject();
                        troughdetails.put("deviceID", deviceID);
                        troughdetails.put("deviceStatus", deviceStatus);
                        troughdetails.put("deviceName", deviceName);
                        troughdetails.put("deviceLevel",deviceLevel);
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",availDepth);
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",troughStatus);
                        troughdetails.put("troughValue",troughValue);
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        
                        troughData.put(troughdetails);
                }
                JSONObject troughs = new JSONObject();
                troughs.put("troughData", troughData);
                out.print(troughs.toString());
                //System.out.println(troughs.toString());
                rs.close();
                stmt.close();
		return true;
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
	 public Boolean getTroughListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray troughData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,totalDepth,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,troughStatus,troughValue,deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID from device where deviceType = 'Trough'";
		sql+= " and deviceStatus = '" + state + "'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String totalDepth = rs.getString("totalDepth");
                        String troughOverFlowHeight = rs.getString("troughOverFlowHeight");
                        String troughFullHeight = rs.getString("troughFullHeight");
                        String troughEmptyHeight = rs.getString("troughEmptyHeight");
                        String troughStatus = rs.getString("troughStatus");
                        String troughValue = rs.getString("troughValue");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
			 JSONObject troughdetails = new JSONObject();
                        troughdetails.put("deviceID", deviceID);
                        troughdetails.put("deviceStatus", deviceStatus);
                        troughdetails.put("deviceName", deviceName);
                        troughdetails.put("deviceLevel",deviceLevel);
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",availDepth);
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",troughStatus);
                        troughdetails.put("troughValue",troughValue);
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        troughdetails.put("deviceComm",deviceComm);
                        troughdetails.put("deviceBattery",deviceBattery);
                        troughdetails.put("deviceVersion",deviceVersion);
                        troughdetails.put("deviceUID",deviceUID);

                        troughData.put(troughdetails);
                }
                JSONObject troughs = new JSONObject();
                troughs.put("troughData", troughData);
                out.print(troughs.toString());
                //System.out.println(troughs.toString());
                rs.close();
                stmt.close();
                return true;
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


        public Boolean getTroughListJSON(PrintWriter out)
	{
		try
		{
                JSONArray troughData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,totalDepth,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,troughStatus,troughValue,deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID from device where deviceType = 'Trough'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String totalDepth = rs.getString("totalDepth");
                        String troughOverFlowHeight = rs.getString("troughOverFlowHeight");
                        String troughFullHeight = rs.getString("troughFullHeight");
                        String troughEmptyHeight = rs.getString("troughEmptyHeight");
                        String troughStatus = rs.getString("troughStatus");
                        String troughValue = rs.getString("troughValue");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
        
                        JSONObject troughdetails = new JSONObject();
                        troughdetails.put("deviceID", deviceID);
                        troughdetails.put("deviceStatus", deviceStatus);
                        troughdetails.put("deviceName", deviceName);
                        troughdetails.put("deviceLevel",deviceLevel);
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",availDepth);
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",troughStatus);
                        troughdetails.put("troughValue",troughValue);
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        troughdetails.put("deviceComm",deviceComm);
                        troughdetails.put("deviceBattery",deviceBattery);
                        troughdetails.put("deviceVersion",deviceVersion);
                        troughdetails.put("deviceUID",deviceUID);
                        
                        troughData.put(troughdetails);
                }
                JSONObject troughs = new JSONObject();
                troughs.put("troughData", troughData);
                out.print(troughs.toString());
                //System.out.println(troughs.toString());
                rs.close();
                stmt.close();
		return true;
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
	 public Boolean getBoreListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                try
                {
                JSONArray boreData = new JSONArray();
		String state = obj.getString("state");
                stmt = dbcon.createStatement();
                String sql;
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceType = 'Bore'";
               	sql+= " and deviceStatus = '" + state + "'"; 
		ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceMode = rs.getString("deviceMode");
                        String boreStatus = rs.getString("boreStatus");
                        String boreCurrent = rs.getString("boreCurrent");
                        String boreFlowRate = rs.getString("boreFlowRate");
                        String boreVolume = rs.getString("boreVolume");
                        String boreState = rs.getString("boreState");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
                        String boreOnPulseDuration = rs.getString("boreOnPulseDuration");

                        String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
			 JSONObject boredetails = new JSONObject();
                        boredetails.put("deviceID", deviceID);
                        boredetails.put("deviceStatus", deviceStatus);
                        boredetails.put("deviceName", deviceName);
                        boredetails.put("deviceMode",deviceMode);
                        boredetails.put("boreStatus",boreStatus);
                        boredetails.put("boreCurrent",boreCurrent);
                        boredetails.put("boreFlowRate",boreFlowRate);
                        boredetails.put("boreVolume",boreVolume);
                        boredetails.put("boreState",boreState);
                        boredetails.put("deviceStatusDate",deviceStatusDate);
                        boredetails.put("deviceType",deviceType);
                        boredetails.put("deviceIP",deviceIP);
                        boredetails.put("loraID",loraID);
                        boredetails.put("deviceLAT",deviceLAT);
                        boredetails.put("deviceLONG",deviceLONG);
                        boredetails.put("deviceComm",deviceComm);
                        boredetails.put("deviceBattery",deviceBattery);
                        boredetails.put("deviceVersion",deviceVersion);
                        boredetails.put("deviceUID",deviceUID);
                        boredetails.put("boreOnPulseDuration",boreOnPulseDuration);

                        boredetails.put("flowLPerPulse",flowLPerPulse);
                        boredetails.put("flowLPerScan",flowLPerScan);
                        boredetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        boredetails.put("flowTimeStamp",flowTimeStamp);
                        boredetails.put("flowAccumFreq",flowAccumFreq);

                        boreData.put(boredetails);
                }
                JSONObject bores = new JSONObject();
                bores.put("boreData", boreData);
                out.print(bores.toString());
                //System.out.println(bores.toString());
                rs.close();
                stmt.close();
                return true;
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

        public Boolean getBoreListJSON(PrintWriter out)
	{
		try
		{
                JSONArray boreData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceType = 'Bore'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceName = rs.getString("deviceName");
                        String deviceMode = rs.getString("deviceMode");
                        String boreStatus = rs.getString("boreStatus");
                        String boreCurrent = rs.getString("boreCurrent");
                        String boreFlowRate = rs.getString("boreFlowRate");
                        String boreVolume = rs.getString("boreVolume");
                        String boreState = rs.getString("boreState");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
			String boreOnPulseDuration = rs.getString("boreOnPulseDuration");

			String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
                        
                        JSONObject boredetails = new JSONObject();
                        boredetails.put("deviceID", deviceID);
                        boredetails.put("deviceStatus", deviceStatus);
                        boredetails.put("deviceName", deviceName);
                        boredetails.put("deviceMode",deviceMode);
                        boredetails.put("boreStatus",boreStatus);
                        boredetails.put("boreCurrent",boreCurrent);
                        boredetails.put("boreFlowRate",boreFlowRate);
                        boredetails.put("boreVolume",boreVolume);
                        boredetails.put("boreState",boreState);
                        boredetails.put("deviceStatusDate",deviceStatusDate);
                        boredetails.put("deviceType",deviceType);
                        boredetails.put("deviceIP",deviceIP);
                        boredetails.put("loraID",loraID);
                        boredetails.put("deviceLAT",deviceLAT);
                        boredetails.put("deviceLONG",deviceLONG);
                        boredetails.put("deviceComm",deviceComm);
                        boredetails.put("deviceBattery",deviceBattery);
                        boredetails.put("deviceVersion",deviceVersion);
                        boredetails.put("deviceUID",deviceUID);
                        boredetails.put("boreOnPulseDuration",boreOnPulseDuration);

                        boredetails.put("flowLPerPulse",flowLPerPulse);
                        boredetails.put("flowLPerScan",flowLPerScan);
                        boredetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        boredetails.put("flowTimeStamp",flowTimeStamp);
                        boredetails.put("flowAccumFreq",flowAccumFreq);
                        
                        boreData.put(boredetails);
                }
                JSONObject bores = new JSONObject();
                bores.put("boreData", boreData);
                out.print(bores.toString());
                //System.out.println(bores.toString());
                rs.close();
                stmt.close();
		return true;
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
	public Boolean getBoreSettingsJSON(PrintWriter out, String deviceID, String req)
        {
                try
                {
                JSONArray boreData = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceID='" + deviceID + "'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceMode = rs.getString("deviceMode");
                        String boreStatus = rs.getString("boreStatus");
                        String boreCurrent = rs.getString("boreCurrent");
                        String boreFlowRate = rs.getString("boreFlowRate");
                        String boreVolume = rs.getString("boreVolume");
                        String boreState = rs.getString("boreState");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
			String boreOnPulseDuration = rs.getString("boreOnPulseDuration");

			String flowLPerPulse = rs.getString("flowLPerPulse");
                        String flowLPerScan = rs.getString("flowLPerScan");
                        String flowPulsesPerScan = rs.getString("flowPulsesPerScan");
                        String flowTimeStamp = rs.getString("flowTimeStamp");
                        String flowAccumFreq = rs.getString("flowAccumFreq");
                        
                        JSONObject boredetails = new JSONObject();
                        boredetails.put("deviceID", deviceID);
                        boredetails.put("deviceStatus", deviceStatus);
                        boredetails.put("deviceName", deviceName);
                        boredetails.put("deviceMode",deviceMode);
                        boredetails.put("boreStatus",boreStatus);
                        boredetails.put("boreCurrent",boreCurrent);
                        boredetails.put("boreFlowRate",boreFlowRate);
                        boredetails.put("boreVolume",boreVolume);
                        boredetails.put("boreState",boreState);
                        boredetails.put("deviceStatusDate",deviceStatusDate);
                        boredetails.put("deviceType",deviceType);
                        boredetails.put("deviceIP",deviceIP);
                        boredetails.put("loraID",loraID);
                        boredetails.put("deviceLAT",deviceLAT);
                        boredetails.put("deviceLONG",deviceLONG);
                        boredetails.put("deviceComm",deviceComm);
                        boredetails.put("deviceBattery",deviceBattery);
                        boredetails.put("deviceVersion",deviceVersion);
                        boredetails.put("deviceUID",deviceUID);
                        boredetails.put("boreOnPulseDuration",boreOnPulseDuration);

                        boredetails.put("flowLPerPulse",flowLPerPulse);
                        boredetails.put("flowLPerScan",flowLPerScan);
                        boredetails.put("flowPulsesPerScan",flowPulsesPerScan);
                        boredetails.put("flowTimeStamp",flowTimeStamp);
                        boredetails.put("flowAccumFreq",flowAccumFreq);

                        boreData.put(boredetails);
                }
                JSONObject bores = new JSONObject();
                bores.put("boreData", boreData);
                out.print(bores.toString());
                //System.out.println(weatherStns.toString());
                rs.close();
                stmt.close();
                return true;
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
        public Boolean getBoreControllerIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate)
        {
                try
		{
                JSONArray boreControllerDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                sql = "SELECT "; 
                sql += " DATE_FORMAT(FROM_UNIXTIME(FLOOR(UNIX_TIMESTAMP(deviceStatusDate) / 600) * 600), '%H:%i:%s') AS timeStamp,";
                sql += " ROUND(AVG(boreCurrent), 2) AS avg_boreCurrent,";
                sql += " CASE"; 
                sql += " WHEN AVG(boreCurrent) > 0 THEN 'RUNNING'";
                sql += " ELSE 'STOPPED'";
                sql += " END AS boreState";
                sql += " FROM XCIS_CENTRAL.bore_history";
                sql += " WHERE date(deviceStatusDate) = '" + selectedDate + "'";
                sql += " AND deviceID = '" + deviceID + "'";
                sql += " GROUP BY timeStamp";
                sql += " ORDER BY timeStamp;";

                
                //sql = "SELECT DATE_FORMAT(deviceStatusDate, '%H:%i:00') as minute,";
                //sql += " AVG(boreCurrent) AS avg_boreCurrent, boreState ";
                //sql += " FROM bore_history WHERE date(deviceStatusDate) = '" + selectedDate + "'";                                                                                                                                                                                                                          
                //sql += " AND deviceID = '" + deviceID + "'";
                //sql += " GROUP BY minute";
                //sql += " ORDER BY minute";
                //sql += " limit 100";
        
            
                System.out.println(sql);
                
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
        
                        String boreState = rs.getString("boreState");
                        String boreCurrent = rs.getString("avg_boreCurrent");
                        String timeStamp = rs.getString("timeStamp");
                        JSONObject boreControllerHistory = new JSONObject();

                        boreControllerHistory.put("boreState",boreState);
                        boreControllerHistory.put("boreCurrent",boreCurrent);
                        boreControllerHistory.put("timeStamp",timeStamp);

                        boreControllerDailyHistory.put(boreControllerHistory);
                }
                
                JSONObject boreControllerHistory = new JSONObject();
                boreControllerHistory.put("boreControllerDailyHistory", boreControllerDailyHistory);
                out.print(boreControllerHistory.toString());
                //System.out.println("Output:");
                //System.out.println(boreControllerHistory.toString());
                rs.close();
                stmt.close();
		return true;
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
        public Boolean saveTankSettings(PrintWriter out,JSONObject obj)
        {
                try
		{
                        JSONArray tankData = new JSONArray();
                      //  System.out.println("saveTankSettings");
                        String deviceID = obj.getString("deviceID");
                        String req = obj.getString("req");
                      //  System.out.println(deviceID);
                     //   System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = String.valueOf(obj.getInt("loraID"));
                        //String loraID = "";
                        //if (loraID_orig.length()  < 2) // Add a 0 in front if less than 10
                        //{
                        //        loraID = "0" + loraID_orig;
                        //}
                        //else
                        //{
                        //        loraID = loraID_orig;
                        //}
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        String deviceStatus = obj.getString("deviceStatus");
                        String totalVolume = String.valueOf(obj.getInt("totalVolume"));
                        String totalDepth = String.valueOf(obj.getFloat("totalDepth"));
                        String reserveDepth = String.valueOf(obj.getFloat("reserveDepth"));       
			String deviceSensorGap = String.valueOf(obj.getFloat("deviceSensorGap"));
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName='" + deviceName + "',deviceStatus='" + deviceStatus + "',deviceIP='" + deviceIP + "',loraID='";
                        sql += loraID + "', deviceLAT='"+ deviceLAT + "',deviceLONG='" +deviceLONG + "',totalVolume='" + totalVolume + "',totalDepth='" + totalDepth + "',reserveDepth='" + reserveDepth + "',deviceSensorGap='" + deviceSensorGap + "'   where deviceID='" + deviceID + "'";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
                                JSONObject tankdetails = new JSONObject();
                                tankdetails.put("deviceID", deviceID);
                                tankdetails.put("deviceName", deviceName);                  
                                tankdetails.put("deviceStatus", deviceStatus);                  
                                tankdetails.put("deviceIP",deviceIP);
                                tankdetails.put("loraID",loraID);
                                tankdetails.put("deviceLAT",deviceLAT);
                                tankdetails.put("deviceLONG",deviceLONG);
                                tankdetails.put("totalVolume",totalVolume);
                                tankdetails.put("totalDepth",totalDepth);
                                tankdetails.put("reserveDepth",reserveDepth);
                                tankdetails.put("deviceSensorGap",deviceSensorGap);
                                tankdetails.put("responseStatus","success");
                                tankData.put(tankdetails);

                        JSONObject tanks = new JSONObject();
                        tanks.put("tankData", tankData);
                        out.print(tanks.toString());
                        stmt.close();
                        return true;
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
	public Boolean getSysConfigSettingsJSON(PrintWriter out, String req)
        {
                try
                {
                JSONArray sysConfigData = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT propertyName,propertyTown,propertyOwner,softwareVersion,networkAddress,routerAddress,propertyLAT,propertyLONG,networkAddressWifi,wiredIP,wifiIP,systemMode,lastHeardTime from sysconfig";
               	System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String propertyName = rs.getString("propertyName");
			String propertyTown = rs.getString("propertyTown");
			String propertyOwner = rs.getString("propertyOwner");
                        String softwareVersion = rs.getString("softwareVersion");
                        String networkAddress = rs.getString("networkAddress");
                        String routerAddress = rs.getString("routerAddress");
                        String propertyLAT = rs.getString("propertyLAT");
                        String propertyLONG = rs.getString("propertyLONG");
                        String networkAddressWifi = rs.getString("networkAddressWifi");
                        String wiredIP = rs.getString("wiredIP");
                        String wifiIP = rs.getString("wifiIP");
                        String systemMode = rs.getString("systemMode");
                        String lastHeardTime = rs.getString("lastHeardTime");

			JSONObject sysConfigdetails = new JSONObject();
                        sysConfigdetails.put("propertyName", propertyName);
                        sysConfigdetails.put("propertyTown", propertyTown);
                        sysConfigdetails.put("propertyOwner",propertyOwner);
                        sysConfigdetails.put("softwareVersion",softwareVersion);
                        sysConfigdetails.put("networkAddress",networkAddress);
                        sysConfigdetails.put("routerAddress",routerAddress);
                        sysConfigdetails.put("propertyLAT",propertyLAT);
                        sysConfigdetails.put("propertyLONG",propertyLONG);
                        sysConfigdetails.put("networkAddressWifi",networkAddressWifi);
                        sysConfigdetails.put("wiredIP",wiredIP);
                        sysConfigdetails.put("wifiIP",wifiIP);
                        sysConfigdetails.put("systemMode",systemMode);
                        sysConfigdetails.put("lastHeardTime",lastHeardTime);

                        sysConfigData.put(sysConfigdetails);
                }
                JSONObject config = new JSONObject();
                config.put("sysConfigData", sysConfigData);
                out.print(config.toString());
               // System.out.println(config.toString());
                rs.close();
                stmt.close();
                return true;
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
	public Boolean saveSysConfigSettings(PrintWriter out,JSONObject obj)
        {
		try
                {
                        System.out.println("saveSysConfigSettings");
                        JSONArray sysConfigData = new JSONArray();
			String propertyName = obj.getString("propertyName");
                        String propertyTown = obj.getString("propertyTown");
                        String propertyOwner = obj.getString("propertyOwner");
                        String softwareVersion = obj.getString("softwareVersion");
                        String networkAddress = obj.getString("networkAddress");
                        String routerAddress = obj.getString("routerAddress");
                        String propertyLAT = obj.getString("propertyLAT");
                        String propertyLONG = obj.getString("propertyLONG");
                        String networkAddressWifi = obj.getString("networkAddressWifi");
                        String wiredIP = obj.getString("wiredIP");
                        String wifiIP = obj.getString("wifiIP");
                        String systemMode = obj.getString("systemMode");
                        String lastHeardTime = obj.getString("lastHeardTime");
			
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "update sysconfig set propertyName='" + propertyName + "',propertyTown='" + propertyTown + "',propertyOwner='" + propertyOwner + "',softwareVersion='";
                        sql += softwareVersion + "', networkAddress='"+ networkAddress + "',routerAddress='" + routerAddress;
			sql += "',propertyLAT='" + propertyLAT + "',propertyLONG='" + propertyLONG;
			sql += "',networkAddressWifi='" + networkAddressWifi + "',wiredIP='" + wiredIP;
			sql += "',systemMode='" + systemMode + "',lastHeardTime='" + lastHeardTime +"'";
                        System.out.println(sql);
                        int result = -1;
                        result = stmt.executeUpdate(sql);
                        // Should read back the update to confirm success
			JSONObject sysConfigdetails = new JSONObject();
                        sysConfigdetails.put("propertyName", propertyName);
                        sysConfigdetails.put("propertyTown", propertyTown);
                        sysConfigdetails.put("propertyOwner",propertyOwner);
                        sysConfigdetails.put("softwareVersion",softwareVersion);
                        sysConfigdetails.put("networkAddress",networkAddress);
                        sysConfigdetails.put("routerAddress",routerAddress);
                        sysConfigdetails.put("propertyLAT",propertyLAT);
                        sysConfigdetails.put("propertyLONG",propertyLONG);
                        sysConfigdetails.put("networkAddressWifi",networkAddressWifi);
                        sysConfigdetails.put("wiredIP",wiredIP);
                        sysConfigdetails.put("wifiIP",wifiIP);
                        sysConfigdetails.put("systemMode",systemMode);
                        sysConfigdetails.put("lastHeardTime",lastHeardTime);

                        sysConfigData.put(sysConfigdetails);

                        JSONObject config = new JSONObject();
                        config.put("sysConfigData", sysConfigData);
                        out.print(config.toString());
                        stmt.close();
                        return true;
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
        public Boolean getTankSettingsJSON(PrintWriter out,String deviceID, String req)
        {
                try
		{
                JSONArray tankData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
        
                sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume,deviceSensorGap, deviceStatusDate,deviceStatus from device where deviceID='" + deviceID + "'";
               // System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String availVolume = rs.getString("availVolume");
                        String reserveDepth = rs.getString("reserveDepth");
                        String reserveVolume = rs.getString("reserveVolume");
                        String totalDepth = rs.getString("totalDepth");
                        String totalVolume = rs.getString("totalVolume");
                        String deviceSensorGap = rs.getString("deviceSensorGap");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceStatus = rs.getString("deviceStatus");
                        
                        JSONObject tankdetails = new JSONObject();
                        tankdetails.put("deviceID", deviceID);
                        tankdetails.put("deviceName", deviceName);
                        tankdetails.put("deviceLevel",deviceLevel);
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",availDepth);
                        tankdetails.put("availVolume",availVolume);
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",reserveVolume);
                        tankdetails.put("totalDepth",totalDepth);
                        tankdetails.put("totalVolume",totalVolume);
                        tankdetails.put("deviceSensorGap",deviceSensorGap);
                        tankdetails.put("deviceStatusDate",deviceStatusDate);
                        tankdetails.put("deviceType",deviceType);
                        tankdetails.put("deviceIP",deviceIP);
                        tankdetails.put("loraID",loraID);
                        tankdetails.put("deviceLAT",deviceLAT);
                        tankdetails.put("deviceLONG",deviceLONG);
                        tankdetails.put("deviceStatus",deviceStatus);
                        
                        tankData.put(tankdetails);
                }
                JSONObject tanks = new JSONObject();
                tanks.put("tankData", tankData);
                out.print(tanks.toString());
               // System.out.println(tanks.toString());
                rs.close();
                stmt.close();
		return true;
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
	public Boolean getTankListByStatusJSON(PrintWriter out, JSONObject obj)
        {
                //System.out.println("getAssetList");
                try
                {
                JSONArray tankData = new JSONArray();
		String req = obj.getString("req");
		String state = obj.getString("state");
		System.out.println(req);
                stmt = dbcon.createStatement();
                String sql;
                sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume, deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID,deviceStatus,deviceSensorGap from device where deviceType = 'Tank'";
		sql+= " and deviceStatus = '" + state + "'";
		System.out.println(sql);
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String availVolume = rs.getString("availVolume");
                        String reserveDepth = rs.getString("reserveDepth");
                        String reserveVolume = rs.getString("reserveVolume");
                        String totalDepth = rs.getString("totalDepth");
                        String totalVolume = rs.getString("totalVolume");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceSensorGap = rs.getString("deviceSensorGap");
			 JSONObject tankdetails = new JSONObject();
                        tankdetails.put("deviceID", deviceID);
                        tankdetails.put("deviceName", deviceName);
                        tankdetails.put("deviceLevel",deviceLevel);
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",availDepth);
                        tankdetails.put("availVolume",availVolume);
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",reserveVolume);
                        tankdetails.put("totalDepth",totalDepth);
                        tankdetails.put("totalVolume",totalVolume);
                        tankdetails.put("deviceStatusDate",deviceStatusDate);
                        tankdetails.put("deviceType",deviceType);
                        tankdetails.put("deviceIP",deviceIP);
                        tankdetails.put("loraID",loraID);
                        tankdetails.put("deviceLAT",deviceLAT);
                        tankdetails.put("deviceLONG",deviceLONG);
                        tankdetails.put("deviceComm",deviceComm);
                        tankdetails.put("deviceBattery",deviceBattery);
                        tankdetails.put("deviceVersion",deviceVersion);
                        tankdetails.put("deviceUID",deviceUID);
                        tankdetails.put("deviceStatus",deviceStatus);
                        tankdetails.put("deviceSensorGap",deviceSensorGap);

                        tankData.put(tankdetails);
                }
                JSONObject tanks = new JSONObject();
                tanks.put("tankData", tankData);
                out.print(tanks.toString());
                System.out.println(tanks.toString());

                rs.close();
                stmt.close();
                return true;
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
        public Boolean getTankListJSON(PrintWriter out)
	{
		//System.out.println("getAssetList");
		try
		{
                JSONArray tankData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
           	sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume, deviceStatusDate,deviceComm,deviceBattery,deviceVersion,deviceUID,deviceStatus,deviceSensorGap from device where deviceType = 'Tank'";
                ResultSet rs = stmt.executeQuery(sql);
                while(rs.next())
                {
                        String deviceID = rs.getString("deviceID");
                        String deviceName = rs.getString("deviceName");
                        String deviceLevel = rs.getString("deviceLevel");
                        String deviceMode = rs.getString("deviceMode");
                        String availDepth = rs.getString("availDepth");
                        String availVolume = rs.getString("availVolume");
                        String reserveDepth = rs.getString("reserveDepth");
                        String reserveVolume = rs.getString("reserveVolume");
                        String totalDepth = rs.getString("totalDepth");
                        String totalVolume = rs.getString("totalVolume");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
                        String deviceType = rs.getString("deviceType");
                        String deviceIP = rs.getString("deviceIP");
                        String loraID = rs.getString("loraID");
                        String deviceLAT = rs.getString("deviceLAT");
                        String deviceLONG = rs.getString("deviceLONG");
                        String deviceComm = rs.getString("deviceComm");
                        String deviceBattery = rs.getString("deviceBattery");
                        String deviceVersion = rs.getString("deviceVersion");
                        String deviceUID = rs.getString("deviceUID");
                        String deviceStatus = rs.getString("deviceStatus");
                        String deviceSensorGap = rs.getString("deviceSensorGap");
                        
                        JSONObject tankdetails = new JSONObject();
                        tankdetails.put("deviceID", deviceID);
                        tankdetails.put("deviceName", deviceName);
                        tankdetails.put("deviceLevel",deviceLevel);
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",availDepth);
                        tankdetails.put("availVolume",availVolume);
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",reserveVolume);
                        tankdetails.put("totalDepth",totalDepth);
                        tankdetails.put("totalVolume",totalVolume);
                        tankdetails.put("deviceStatusDate",deviceStatusDate);
                        tankdetails.put("deviceType",deviceType);
                        tankdetails.put("deviceIP",deviceIP);
                        tankdetails.put("loraID",loraID);
                        tankdetails.put("deviceLAT",deviceLAT);
                        tankdetails.put("deviceLONG",deviceLONG);
                        tankdetails.put("deviceComm",deviceComm);
                        tankdetails.put("deviceBattery",deviceBattery);
                        tankdetails.put("deviceVersion",deviceVersion);
                        tankdetails.put("deviceUID",deviceUID);
                        tankdetails.put("deviceStatus",deviceStatus);
                        tankdetails.put("deviceSensorGap",deviceSensorGap);
                        
                        tankData.put(tankdetails);
                }
                JSONObject tanks = new JSONObject();
                tanks.put("tankData", tankData);
                out.print(tanks.toString());
                //System.out.println(tanks.toString());
                
                rs.close();
                stmt.close();
		return true;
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

	public Boolean getTankList(PrintWriter out)
	{
		//System.out.println("getAssetList");
		try
		{
                Document doc = null;
               
                stmt = dbcon.createStatement();
        	String sql;
           	sql = "SELECT deviceName, deviceLevel, deviceMode, deviceType,deviceIP,loraID,deviceLAT,deviceLONG,availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume, deviceStatusDate from device where deviceType = 'Tank'";
                ResultSet rs = stmt.executeQuery(sql);
                doc = JDBCUtil.toDocument(rs);
                //System.out.println(JDBCUtil.serialize(doc));
                out.println(JDBCUtil.serialize(doc));
                rs.close();
                stmt.close();
		return true;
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
	public Boolean getBoreList(PrintWriter out)
	{
		//System.out.println("getBoreList");
		try
		{
			//out.println("<br>");
                        out.println("<h2>Rosedale Bores</h2>");
			out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");

                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Name</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Mode</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Status</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Current&nbsp&#40W&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:100px;text-align:center;padding:2px;\">Flow Rate&nbsp&#40L/Min&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Volume&nbsp&#40L/Hour&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">State&nbsp</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Date&nbsp</th>");
                        out.println("</tr>");
                	stmt = dbcon.createStatement();
                	String sql;
                	sql = "SELECT deviceName, deviceMode, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate from device where deviceType = 'Bore'";
                	ResultSet rs = stmt.executeQuery(sql);
                	while(rs.next())
                	{
                        	String deviceName = rs.getString("deviceName");
                        	String deviceMode = rs.getString("deviceMode");
                        	String boreStatus = rs.getString("boreStatus");
                        	String boreCurrent = rs.getString("boreCurrent");
                        	String boreFlowRate = rs.getString("boreFlowRate");
                        	String boreVolume = rs.getString("boreVolume");
                        	String boreState = rs.getString("boreState");
                        	String deviceStatusDate = rs.getString("deviceStatusDate");
				if (deviceMode.equals("Online"))
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:#00b300;text-align: center;\">");
                                }
                                else
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:red;text-align: center;\">");

                                }
				if (boreStatus.equals("ERROR"))
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:red;text-align: center;\">");
                                }
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceName + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceMode + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreStatus + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreCurrent + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreFlowRate + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreVolume + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreState + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceStatusDate + "</b></td>");
                                out.println("</tr>");
			}
                        out.println("</table>");
                        rs.close();
                        stmt.close();
                        return true;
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
	public Boolean getWeatherStnList(PrintWriter out)
        {
                //System.out.println("getWeatherSntList");
                try
                {
                        //out.println("<br>");
                        out.println("<h2>Rosedale Weather Stations</h2>");
                        out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Name</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Mode</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Temperature</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Humidity&nbsp&#40%&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:100px;text-align:center;padding:2px;\">Wind Speed(Knots)</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Wind Direction (Degrees)</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Wind Direction</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Rain Per Hour (mm)</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Rain Total (mm)</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Pressure (mb)</th>");
			out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Date&nbsp</th>");
                        out.println("</tr>");
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceName, deviceMode, temperature, humidity,windSpeed,direction, rainInchesPerHour,rainTotalInches,pressure, deviceStatusDate from device where deviceType = 'WSTN'";
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String deviceName = rs.getString("deviceName");
                                String deviceMode = rs.getString("deviceMode");
                                String temperature = rs.getString("temperature");
                                String humidity = rs.getString("humidity");
                                String windSpeed = rs.getString("windSpeed");
                                String direction = rs.getString("direction");

                                String rainInchesPerHour = rs.getString("rainInchesPerHour");
				float rainMMPerHour = Float.valueOf(rainInchesPerHour) * 25.4f;
				DecimalFormat decimalFormat = new DecimalFormat("#.00");
				//String rainMMPerHour_string = Float.toString(rainMMPerHour);
				String rainMMPerHour_string = decimalFormat.format(rainMMPerHour);

                                String rainTotalInches = rs.getString("rainTotalInches");
				float rainTotalMM = Float.valueOf(rainTotalInches) * 25.4f;
				//String rainTotalMM_string = Float.toString(rainTotalMM);
				String rainTotalMM_string = decimalFormat.format(rainTotalMM);

                                String pressure = rs.getString("pressure");
                                String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (deviceMode.equals("Online"))
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:#00b300;text-align: center;\">");
                                }
                                else
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:red;text-align: center;\">");

                                }
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceName + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceMode + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + temperature + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + humidity + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + windSpeed + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + direction + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + getCompassPoint(direction) + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + rainMMPerHour_string + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + rainTotalMM_string + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + pressure + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceStatusDate + "</b></td>");
                                out.println("</tr>");
                        }
                        out.println("</table>");
                        rs.close();
                        stmt.close();
                        return true;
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
        public Boolean getTroughList(PrintWriter out)
        {
                //System.out.println("getTroughList");
                try
                {
                        //out.println("<br>");
                        out.println("<h2>Rosedale Troughs</h2>");
                        out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Name</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Level&nbsp&#40%&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Mode</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Available Depth&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Total Depth&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Over Flow Height&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Full Height&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Empty Height&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Water Status</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Actual Value&nbsp&#40mm&#41</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Date&nbsp</th>");
                    	out.println("</tr>");
                    	
                    	
                    	
                    	stmt = dbcon.createStatement();
						String sql;
						sql = "SELECT deviceName, deviceLevel, deviceMode, availDepth,totalDepth,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,troughStatus,troughValue,  deviceStatusDate from device where deviceType = 'Trough'";
						ResultSet rs = stmt.executeQuery(sql);
						while(rs.next())
                	{
                        	String deviceName = rs.getString("deviceName");
                        	String deviceLevel = rs.getString("deviceLevel");
                        	String deviceMode = rs.getString("deviceMode");
                        	String availDepth = rs.getString("availDepth");
                        	String totalDepth = rs.getString("totalDepth");
                        	String troughOverFlowHeight = rs.getString("troughOverFlowHeight");
                                String troughFullHeight = rs.getString("troughFullHeight");
                                String troughEmptyHeight = rs.getString("troughEmptyHeight");
                                String troughStatus = rs.getString("troughStatus");
                                String troughValue = rs.getString("troughValue");
                        	String deviceStatusDate = rs.getString("deviceStatusDate");
                            if (deviceMode.equals("Online"))
                            {
								out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:Green;text-align: center;\">");
                            }
                            else
                            {
								out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:Red;text-align: center;\">");
					
							}
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:lightgrey;\"><b>" + deviceName + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceLevel + "%</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceMode + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + availDepth + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + totalDepth + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + troughOverFlowHeight + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + troughFullHeight + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + troughEmptyHeight + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + troughStatus + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + troughValue + "</b></td>");
							out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceStatusDate + "</b></td>");
                            out.println("</tr>");
                	}
					out.println("</table>");
                    rs.close();
                    stmt.close();
					return true;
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
        public Boolean getGateList(PrintWriter out)
        {
                //System.out.println("getGateList");
                try
                {
                        //out.println("<br>");
                        out.println("<h2>Rosedale Gates</h2>");
                        out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Name</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Mode</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">X Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Y Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Z Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">State</th>");
						out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Date&nbsp</th>");
                        out.println("</tr>");
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceName, deviceMode, gateXactual, gateYactual, gateZactual, gateState, deviceStatusDate from device where deviceType = 'Gate'";
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String deviceName = rs.getString("deviceName");
                                String deviceMode = rs.getString("deviceMode");
                                String gateXactual = rs.getString("gateXactual");
                                String gateYactual = rs.getString("gateYactual");
                                String gateZactual = rs.getString("gateZactual");
                                String gateState = rs.getString("gateState");

                                String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (deviceMode.equals("Online"))
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:#00b300;text-align: center;\">");
                                }
                                else
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:red;text-align: center;\">");

                                }
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceName + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceMode + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + gateXactual + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + gateYactual + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + gateZactual + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + gateState + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceStatusDate + "</b></td>");
                                out.println("</tr>");
                        }
                        out.println("</table>");
                        rs.close();
                        stmt.close();
                        return true;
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
        public Boolean getFenceList(PrintWriter out)
        {
                //System.out.println("getFenceList");
                try
                {
                        //out.println("<br>");
                        out.println("<h2>Rosedale Fences</h2>");
                        out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Name</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Mode</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence Off Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence Low Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence On Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence Raw Value</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence Voltage</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Fence Multiplier</th>");
                        
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">State</th>");
						out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Date&nbsp</th>");
                        out.println("</tr>");
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceName, deviceMode, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus from device where deviceType = 'Fence'";
			ResultSet rs = stmt.executeQuery(sql);
			while(rs.next())
			{
				
				String deviceName = rs.getString("deviceName");
				String deviceMode = rs.getString("deviceMode");
				String fenceOffValue = rs.getString("fenceOffValue");
				String fenceLowValue = rs.getString("fenceLowValue");
				String fenceOnValue = rs.getString("fenceOnValue");
				String fenceValue = rs.getString("fenceValue");
				String fenceVoltage = rs.getString("fenceVoltage");
				String fenceMultiplier = rs.getString("fenceMultiplier");
				String fenceStatus = rs.getString("fenceStatus");

                                String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (deviceMode.equals("Online"))
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:#00b300;text-align: center;\">");
                                }
                                else
                                {
                                        out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:red;text-align: center;\">");

                                }
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceName + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceMode + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceOffValue + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceLowValue + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceOnValue + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceValue + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceVoltage + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceMultiplier + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + fenceStatus + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + deviceStatusDate + "</b></td>");
                                out.println("</tr>");
                        }
                        out.println("</table>");
                        rs.close();
                        stmt.close();
                        return true;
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

