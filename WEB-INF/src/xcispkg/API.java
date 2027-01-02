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
import java.time.LocalDate;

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
        // This Tomcat's port, for calls to xcismeshcontroller.cgi (set by the servlet from request.getLocalPort()).
        private int localPort = 8080;
        public void setLocalPort(int port)
        {
                if (port > 0) localPort = port;
        }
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
                loginParams = "-X";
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
	/** Rain in inches as millimetres with two decimals, or "" when there is no reading yet
	 *  (a new weather station has none, and Float.valueOf(null) would fail the whole request). */
	private static String inchesToMM(String inches)
	{
		if (inches == null || inches.trim().isEmpty()) return "";
		try { return new DecimalFormat("#.00").format(Float.parseFloat(inches.trim()) * 25.4f); }
		catch (NumberFormatException e) { return ""; }
	}
	public String getCompassPoint(String direction)
        {
                if (direction == null) return ""; // no reading yet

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
        public Boolean getTroughIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate, String fromDate, String toDate)
        {
                try
		{
                JSONArray troughDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                //sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from trough_hourly_history where deviceID = '" + deviceID + "' and cast(levelDate as DATE) = curdate() order by levelTime asc";
                // Range: every hour of every day from fromDate to toDate ("yyyy-MM-dd"), both days included in full.
                boolean isRange = "Range".equalsIgnoreCase(req);
                if (isRange)
                {
                        sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from trough_hourly_history where deviceID = ? and levelDate >= ? and levelDate < ? + interval 1 day order by levelDateTime asc";
                }
                else
                {
                        sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from trough_hourly_history where deviceID = ? and cast(levelDate as DATE) = ? order by levelTime asc";
                }

                System.out.println(sql);
                PreparedStatement ps1 = dbcon.prepareStatement(sql);
                stmt = ps1;
                ps1.setString(1, String.valueOf((Object) deviceID));
                if (isRange)
                {
                        ps1.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps1.setDate(3, java.sql.Date.valueOf(toDate));
                }
                else
                {
                        ps1.setString(2, String.valueOf((Object) selectedDate));
                }
                ResultSet rs = ps1.executeQuery();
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
                troughHistory.put(isRange ? "troughRangeHistory" : "troughDailyHistory", troughDailyHistory);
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

                sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from fence_hourly_history where deviceID = ? and cast(levelDate as DATE) = curdate() order by levelTime asc";

                //System.out.println(sql);
                PreparedStatement ps2 = dbcon.prepareStatement(sql);
                stmt = ps2;
                ps2.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps2.executeQuery();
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


                sql = "SELECT averageLevel, levelDate,deviceID from trough_daily_history where deviceID = ? " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                PreparedStatement ps1 = dbcon.prepareStatement(sql);
                stmt = ps1;
                ps1.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps1.executeQuery();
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


                sql = "SELECT averageLevel, levelDate,deviceID from fence_daily_history where deviceID = ? " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                PreparedStatement ps2 = dbcon.prepareStatement(sql);
                stmt = ps2;
                ps2.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps2.executeQuery();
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
                sql = "select avg(averageLevel) as fenceDailyAverage from fence_hourly_history where deviceID = ? and cast(levelDate as DATE) = curdate()";
                
                System.out.println(sql);
                PreparedStatement ps3 = dbcon.prepareStatement(sql);
                stmt = ps3;
                ps3.setString(1, String.valueOf((Object) deviceID));
                rs = ps3.executeQuery();

                while (rs.next())
                {
                        String fenceDailyAverage = rs.getString("fenceDailyAverage");
                        System.out.println(fenceDailyAverage);                        
                        fencedetails.put("fenceDailyAverage",fenceDailyAverage);
                }

                // fenceWeeklyAverage
                //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as fenceWeeklyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                sql = "select avg(averageLevel) as fenceWeeklyAverage from fence_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                
                System.out.println(sql);
                PreparedStatement ps4 = dbcon.prepareStatement(sql);
                stmt = ps4;
                ps4.setString(1, String.valueOf((Object) deviceID));
                rs = ps4.executeQuery();
                while (rs.next())
                {
                        String fenceWeeklyAverage = rs.getString("fenceWeeklyAverage");
                        System.out.println(fenceWeeklyAverage);                        
                        fencedetails.put("fenceWeeklyAverage",fenceWeeklyAverage);
                }
                 // fenceMonthlyAverage
                 //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as fenceMonthlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 sql = "select avg(averageLevel) as fenceMonthlyAverage from fence_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 
                 System.out.println(sql);
                 PreparedStatement ps5 = dbcon.prepareStatement(sql);
                 stmt = ps5;
                 ps5.setString(1, String.valueOf((Object) deviceID));
                 rs = ps5.executeQuery();
                 while (rs.next())
                 {
                        String fenceMonthlyAverage = rs.getString("fenceMonthlyAverage");
                        System.out.println(fenceMonthlyAverage);                        
                        fencedetails.put("fenceMonthlyAverage",fenceMonthlyAverage);
                 }
                 // fenceQuarterlyAverage
                 //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceQuarterlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 sql = "select avg(averageLevel) as  fenceQuarterlyAverage from fence_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 
                 System.out.println(sql);
                 PreparedStatement ps6 = dbcon.prepareStatement(sql);
                 stmt = ps6;
                 ps6.setString(1, String.valueOf((Object) deviceID));
                 rs = ps6.executeQuery();
                 while (rs.next())
                 {
                        String fenceQuarterlyAverage = rs.getString("fenceQuarterlyAverage");
                       System.out.println(fenceQuarterlyAverage);                        
                        fencedetails.put("fenceQuarterlyAverage",fenceQuarterlyAverage);
                 }
                 // fenceYearlyAverage
                 ///sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceYearlyAverage from fence_hourly_history where deviceID = '" + deviceID + "' and year(cast(levelDate as DATE)) = year(CURDATE())";
                 sql = "select avg(averageLevel) as  fenceYearlyAverage from fence_hourly_history where deviceID = ? and year(cast(levelDate as DATE)) = year(CURDATE())";
                 
                 System.out.println(sql);
                 PreparedStatement ps7 = dbcon.prepareStatement(sql);
                 stmt = ps7;
                 ps7.setString(1, String.valueOf((Object) deviceID));
                 rs = ps7.executeQuery();
                 while (rs.next())
                 {
                        String fenceYearlyAverage = rs.getString("fenceYearlyAverage");
                        System.out.println(fenceYearlyAverage);                        
                        fencedetails.put("fenceYearlyAverage",fenceYearlyAverage);
                 }
                 // fenceAllTimeAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  fenceAllTimeAverage from fence_hourly_history where deviceID = ?";
                 System.out.println(sql);
                 PreparedStatement ps8 = dbcon.prepareStatement(sql);
                 stmt = ps8;
                 ps8.setString(1, String.valueOf((Object) deviceID));
                 rs = ps8.executeQuery();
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
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughDailyAverage from trough_hourly_history where deviceID = ? and cast(levelDate as DATE) = curdate()";
                //System.out.println(sql);
                PreparedStatement ps9 = dbcon.prepareStatement(sql);
                stmt = ps9;
                ps9.setString(1, String.valueOf((Object) deviceID));
                rs = ps9.executeQuery();

                while (rs.next())
                {
                        String troughDailyAverage = rs.getString("troughDailyAverage");
                        //System.out.println(troughDailyAverage);                        
                        troughdetails.put("troughDailyAverage",troughDailyAverage);
                }

                // troughWeeklyAverage
                sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughWeeklyAverage from trough_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                //System.out.println(sql);
                PreparedStatement ps10 = dbcon.prepareStatement(sql);
                stmt = ps10;
                ps10.setString(1, String.valueOf((Object) deviceID));
                rs = ps10.executeQuery();
                while (rs.next())
                {
                        String troughWeeklyAverage = rs.getString("troughWeeklyAverage");
                        //System.out.println(troughWeeklyAverage);                        
                        troughdetails.put("troughWeeklyAverage",troughWeeklyAverage);
                }
                 // troughMonthlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as troughMonthlyAverage from trough_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (month(cast(levelDate as DATE)) = month(CURDATE()))";
                 System.out.println(sql);
                 PreparedStatement ps11 = dbcon.prepareStatement(sql);
                 stmt = ps11;
                 ps11.setString(1, String.valueOf((Object) deviceID));
                 rs = ps11.executeQuery();
                 while (rs.next())
                 {
                        String troughMonthlyAverage = rs.getString("troughMonthlyAverage");
                        System.out.println(troughMonthlyAverage);                        
                        troughdetails.put("troughMonthlyAverage",troughMonthlyAverage);
                 }
                 // troughQuarterlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughQuarterlyAverage from trough_hourly_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (quarter(cast(levelDate as DATE)) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps12 = dbcon.prepareStatement(sql);
                 stmt = ps12;
                 ps12.setString(1, String.valueOf((Object) deviceID));
                 rs = ps12.executeQuery();
                 while (rs.next())
                 {
                        String troughQuarterlyAverage = rs.getString("troughQuarterlyAverage");
                        //System.out.println(troughQuarterlyAverage);                        
                        troughdetails.put("troughQuarterlyAverage",troughQuarterlyAverage);
                 }
                 // troughYearlyAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughYearlyAverage from trough_hourly_history where deviceID = ? and year(cast(levelDate as DATE)) = year(CURDATE())";
                 //System.out.println(sql);
                 PreparedStatement ps13 = dbcon.prepareStatement(sql);
                 stmt = ps13;
                 ps13.setString(1, String.valueOf((Object) deviceID));
                 rs = ps13.executeQuery();
                 while (rs.next())
                 {
                        String troughYearlyAverage = rs.getString("troughYearlyAverage");
                       // System.out.println(troughYearlyAverage);                        
                        troughdetails.put("troughYearlyAverage",troughYearlyAverage);
                 }
                 // troughAllTimeAverage
                 sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as  troughAllTimeAverage from trough_hourly_history where deviceID = ?";
                 //System.out.println(sql);
                 PreparedStatement ps14 = dbcon.prepareStatement(sql);
                 stmt = ps14;
                 ps14.setString(1, String.valueOf((Object) deviceID));
                 rs = ps14.executeQuery();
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
                sql = "select cast(avg(lvl) as decimal(5,2)) as averageLevel, "
                + "timestamp(curdate(), levelTime) as levelDateTime, "
                + "curdate() as levelDate, "
                + "levelTime "
                + "from (select cast(deviceLevel as decimal(10,2)) as lvl, "
                + "maketime(hour(deviceStatusDate), 0, 0) as levelTime "
                + "from tank_history "
                + "where deviceID = ? "
                + "and deviceStatusDate >= curdate() "
                + "and deviceStatusDate < curdate() + interval 1 day "
                + "and deviceLevel regexp '^-?[0-9]+(\\\\.[0-9]+)?$') t "
                + "group by levelTime order by levelTime asc";

                System.out.println(sql);
                PreparedStatement ps18 = dbcon.prepareStatement(sql);
                ps18.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps18.executeQuery();
                while (rs.next()) {
                        java.math.BigDecimal averageLevel = rs.getBigDecimal("averageLevel");
                        java.sql.Timestamp levelDateTime  = rs.getTimestamp("levelDateTime");
                        java.sql.Date levelDate           = rs.getDate("levelDate");
                        java.sql.Time levelTime           = rs.getTime("levelTime");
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
        public Boolean getTankIntraDayHistoryJSON_old(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray tankDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                sql = "select averageLevel,cast(levelDate as TIME) as levelTime,cast(levelDate as DATE) as levelDate, levelDate as levelDateTime  from tank_hourly_history where deviceID = ? and cast(levelDate as DATE) = curdate() order by levelTime asc";

                System.out.println(sql);
                PreparedStatement ps15 = dbcon.prepareStatement(sql);
                stmt = ps15;
                ps15.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps15.executeQuery();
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
        public Boolean getTankDailyHistoryJSON_old(PrintWriter out, String deviceID, String req)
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


                sql = "SELECT averageLevel, levelDate,deviceID from tank_daily_history where deviceID = ? " + selector + " order by levelDate asc limit 365";
                //System.out.println(sql);
                PreparedStatement ps3 = dbcon.prepareStatement(sql);
                stmt = ps3;
                ps3.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps3.executeQuery();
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
         public Boolean getTankDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                try
		{
                JSONArray tankDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                // Start date of the period each reading belongs to
                               // Start date of the period each reading belongs to
                               // Start of the date range for the selected report
                String startDate;
                switch (req) {
                    case "Weekly":      // this week, starting Monday
                        startDate = "curdate() - interval weekday(curdate()) day";
                        break;
                    case "Monthly":     // this month
                        startDate = "curdate() - interval (dayofmonth(curdate()) - 1) day";
                        break;
                    case "Quarterly":   // this quarter
                        startDate = "makedate(year(curdate()), 1) + interval (quarter(curdate()) - 1) quarter";
                        break;
                    case "Yearly":      // this year
                        startDate = "makedate(year(curdate()), 1)";
                        break;
                    case "AllTime":     // every day on record
                        startDate = null;
                        break;
                    case "Daily":
                    default:            // today only
                        startDate = "curdate()";
                        break;
                }

                String range = (startDate == null)
                        ? ""
                        : " and deviceStatusDate >= " + startDate
                        + " and deviceStatusDate < curdate() + interval 1 day";

                sql = "select cast(deviceID as char) as deviceID, "
                    + "cast(cast(avg(lvl) as decimal(5,2)) as char) as averageLevel, "
                    + "date_format(levelDate, '%Y-%m-%d') as levelDate "
                    + "from (select deviceID, "
                    + "cast(deviceLevel as decimal(10,2)) as lvl, "
                    + "date(deviceStatusDate) as levelDate "
                    + "from tank_history "
                    + "where deviceID = ?" + range
                    + " and deviceLevel regexp '^-?[0-9]+(\\\\.[0-9]+)?$') t "
                    + "group by deviceID, t.levelDate "
                    + "order by t.levelDate asc";
                        
                System.out.println(sql);
                PreparedStatement ps3 = dbcon.prepareStatement(sql);
                stmt = ps3;
                ps3.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps3.executeQuery();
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
        public Boolean getTankRangeHistoryJSON(PrintWriter out, String deviceID, String req, String fromDate, String toDate)
        {
                System.out.println("getTankRangeHistoryJSON");
                System.out.println("deviceID: " + deviceID);
                System.out.println("fromDate: " + fromDate);
                System.out.println("toDate: " + toDate);
                try
		{
                JSONArray tankRangeHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                // fromDate / toDate come in as "yyyy-MM-dd" strings, e.g. from request params
                LocalDate from = LocalDate.parse(fromDate);
                LocalDate to   = LocalDate.parse(toDate);

                if (to.isBefore(from)) {          // swap if the user entered them backwards
                        LocalDate tmp = from; from = to; to = tmp;
                }

                sql = "with recursive days as ( "
                + "  select cast(? as date) as d "
                + "  union all "
                + "  select d + interval 1 day from days where d < ? "
                + ") "
                + "select date_format(days.d, '%Y-%m-%d') as levelDate, "
                + "cast(cast(t.avgLvl as decimal(5,2)) as char) as averageLevel "
                + "from days "
                + "left join (select date(deviceStatusDate) as levelDate, "
                + "           avg(cast(deviceLevel as decimal(10,2))) as avgLvl "
                + "           from tank_history "
                + "           where deviceID = ? "
                + "           and deviceStatusDate >= ? "
                + "           and deviceStatusDate < ? + interval 1 day "
                + "           and deviceLevel regexp '^-?[0-9]+(\\\\.[0-9]+)?$' "
                + "           group by date(deviceStatusDate)) t "
                + "on t.levelDate = days.d "
                + "order by days.d asc";
             
                PreparedStatement ps = dbcon.prepareStatement(sql);
                stmt = ps;
                ps.setString(1, String.valueOf((Object) from));
                ps.setString(2, String.valueOf((Object) to));
                ps.setString(3, String.valueOf((Object) deviceID));
                ps.setString(4, String.valueOf((Object) from));
                ps.setString(5, String.valueOf((Object) to));
                ResultSet rs = ps.executeQuery();
                while(rs.next())
                {
                        String averageLevel = rs.getString("averageLevel"); 
                        String levelDate = rs.getString("levelDate");

                        JSONObject tankHistory = new JSONObject();
                        tankHistory.put("averageLevel",averageLevel);
                        tankHistory.put("levelDate",levelDate);
                        tankRangeHistory.put(tankHistory);
                }
                JSONObject tankHistory = new JSONObject();
                tankHistory.put("tankRangeHistory", tankRangeHistory);
                out.print(tankHistory.toString());
                rs.close();
                stmt.close();
		return true;
		}
		catch(SQLException se)
                {
                        se.printStackTrace();
                        return false;
                }
                catch(Exception e)
                {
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


                sql = "SELECT flowLPerScan as flowDailyL, time(deviceStatusDate) as flowDate, flowingFlag,flowRate from flow_history where deviceID = ? and date(deviceStatusDate) = curdate() order by deviceStatusDate asc";
                //System.out.println(sql);
                PreparedStatement ps16 = dbcon.prepareStatement(sql);
                stmt = ps16;
                ps16.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps16.executeQuery();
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


                sql = "SELECT deviceID,deviceName, deviceType,loraID,flowDailyL,flowDate from flow_daily_history where deviceID = ? " + selector + " order by flowDate asc limit 365";
                //System.out.println(sql);
                PreparedStatement ps4 = dbcon.prepareStatement(sql);
                stmt = ps4;
                ps4.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps4.executeQuery();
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


                sql = "SELECT rainMMPerScan as rainDailyMM, time(deviceStatusDate) as rainDate, rainingFlag from rain_history where deviceID = ? and date(deviceStatusDate) = curdate() order by deviceStatusDate asc";
                //System.out.println(sql);
                PreparedStatement ps17 = dbcon.prepareStatement(sql);
                stmt = ps17;
                ps17.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps17.executeQuery();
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
        public Boolean getRainGaugeDailyHistoryJSON(PrintWriter out, String deviceID, String req, String fromDate, String toDate)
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
                // Range: every day from fromDate to toDate ("yyyy-MM-dd"), both days included.
                boolean isRange = "Range".equalsIgnoreCase(req);
                if (isRange)
                {
                        selector = " and rainDate >= ? and rainDate < ? + interval 1 day";
                }

                // No 365 limit for a range, or a range longer than a year would lose its last days.
                sql = "SELECT deviceID,deviceName, deviceType,loraID,rainDailyMM,rainDate from rain_daily_history where deviceID = ? " + selector + " order by rainDate asc" + (isRange ? "" : " limit 365");
                //System.out.println(sql);
                PreparedStatement ps5 = dbcon.prepareStatement(sql);
                stmt = ps5;
                ps5.setString(1, String.valueOf((Object) deviceID));
                if (isRange)
                {
                        ps5.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps5.setDate(3, java.sql.Date.valueOf(toDate));
                }
                ResultSet rs = ps5.executeQuery();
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
                //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as tankDailyAverage from tank_hourly_history where deviceID = ? and cast(levelDate as DATE) = curdate()";
                sql = "select cast(avg(cast(deviceLevel as decimal(10,2))) as decimal(5,2)) as tankDailyAverage "
                + "from tank_history "
                + "where deviceID = ? "
                + "and deviceStatusDate >= curdate() "
                + "and deviceStatusDate < curdate() + interval 1 day "
                + "and deviceLevel regexp '^-?[0-9]+(\\\\.[0-9]+)?$'";
                System.out.println(sql);
                PreparedStatement ps18 = dbcon.prepareStatement(sql);
                stmt = ps18;
                ps18.setString(1, String.valueOf((Object) deviceID));
                rs = ps18.executeQuery();

                while (rs.next())
                {
                        String tankDailyAverage = rs.getString("tankDailyAverage");
                        //System.out.println(tankDailyAverage);                        
                        tankdetails.put("tankDailyAverage",tankDailyAverage);
                }

                // tankWeeklyAverage
                //sql = "select CAST(avg(averageLevel) as DECIMAL(5,2)) as tankWeeklyAverage from tank_daily_history where deviceID = ? and (year(cast(levelDate as DATE)) = year(curdate())) and (week(cast(levelDate as DATE)) = week(CURDATE()))";
                sql = "select cast(avg(cast(deviceLevel as decimal(10,2))) as decimal(5,2)) as tankWeeklyAverage "
                + "from tank_history "
                + "where deviceID = ? "
                + "and deviceStatusDate >= curdate() - interval 6 day "
                + "and deviceStatusDate < curdate() + interval 1 day "
                + "and deviceLevel regexp '^-?[0-9]+(\\\\.[0-9]+)?$'";
                //System.out.println(sql);
                PreparedStatement ps19 = dbcon.prepareStatement(sql);
                stmt = ps19;
                ps19.setString(1, String.valueOf((Object) deviceID));
                rs = ps19.executeQuery();
                while (rs.next())
                {
                        String tankWeeklyAverage = rs.getString("tankWeeklyAverage");
                        //System.out.println(tankWeeklyAverage);                        
                        tankdetails.put("tankWeeklyAverage",tankWeeklyAverage);
                }
                 // tankMonthlyAverage
                 sql = "select CAST(avg(deviceLevel) as DECIMAL(5,2)) as tankMonthlyAverage from tank_history where deviceID = ? and (year(cast(deviceStatusDate as DATE)) = year(curdate())) and (month(cast(deviceStatusDate as DATE)) = month(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps20 = dbcon.prepareStatement(sql);
                 stmt = ps20;
                 ps20.setString(1, String.valueOf((Object) deviceID));
                 rs = ps20.executeQuery();
                 while (rs.next())
                 {
                        String tankMonthlyAverage = rs.getString("tankMonthlyAverage");
                        //System.out.println(tankMonthlyAverage);                        
                        tankdetails.put("tankMonthlyAverage",tankMonthlyAverage);
                 }
                 // tankQuarterlyAverage
                 sql = "select CAST(avg(deviceLevel) as DECIMAL(5,2)) as  tankQuarterlyAverage from tank_history where deviceID = ? and (year(cast(deviceStatusDate as DATE)) = year(curdate())) and (quarter(cast(deviceStatusDate as DATE)) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps21 = dbcon.prepareStatement(sql);
                 stmt = ps21;
                 ps21.setString(1, String.valueOf((Object) deviceID));
                 rs = ps21.executeQuery();
                 while (rs.next())
                 {
                        String tankQuarterlyAverage = rs.getString("tankQuarterlyAverage");
                        //System.out.println(tankQuarterlyAverage);                        
                        tankdetails.put("tankQuarterlyAverage",tankQuarterlyAverage);
                 }
                 // tankYearlyAverage
                 sql = "select CAST(avg(deviceLevel) as DECIMAL(5,2)) as  tankYearlyAverage from tank_history where deviceID = ? and year(cast(deviceStatusDate as DATE)) = year(CURDATE())";
                 //System.out.println(sql);
                 PreparedStatement ps22 = dbcon.prepareStatement(sql);
                 stmt = ps22;
                 ps22.setString(1, String.valueOf((Object) deviceID));
                 rs = ps22.executeQuery();
                 while (rs.next())
                 {
                        String tankYearlyAverage = rs.getString("tankYearlyAverage");
                        //System.out.println(tankYearlyAverage);                        
                        tankdetails.put("tankYearlyAverage",tankYearlyAverage);
                 }
                 // tankAllTimeAverage
                 sql = "select CAST(avg(deviceLevel) as DECIMAL(5,2)) as  tankAllTimeAverage from tank_history where deviceID = ?";
                 //System.out.println(sql);
                 PreparedStatement ps23 = dbcon.prepareStatement(sql);
                 stmt = ps23;
                 ps23.setString(1, String.valueOf((Object) deviceID));
                 rs = ps23.executeQuery();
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
                sql = "SELECT flowDailyL from flow_daily_history where deviceID = ? and flowDate = CURDATE()";
                //System.out.println(sql);
                PreparedStatement ps24 = dbcon.prepareStatement(sql);
                stmt = ps24;
                ps24.setString(1, String.valueOf((Object) deviceID));
                rs = ps24.executeQuery();

                while (rs.next())
                {
                        String flowDailyL = rs.getString("flowDailyL");
                        //System.out.println(flowDailyL);                        
                        flowMeterdetails.put("flowDailyL",flowDailyL);
                }
                // rainWeeklyTotal
                sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowWeeklyTotal from flow_daily_history where deviceID = ? and (year(flowDate) = year(curdate())) and (week(flowDate) = week(CURDATE()))";
                //System.out.println(sql);
                PreparedStatement ps25 = dbcon.prepareStatement(sql);
                stmt = ps25;
                ps25.setString(1, String.valueOf((Object) deviceID));
                rs = ps25.executeQuery();
                while (rs.next())
                {
                        String flowWeeklyTotal = rs.getString("flowWeeklyTotal");
                       // System.out.println(flowWeeklyTotal);                        
                        flowMeterdetails.put("flowWeeklyTotal",flowWeeklyTotal);
                }
                 // rainMonthlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowMonthlyTotal from flow_daily_history where deviceID = ? and (year(flowDate) = year(curdate())) and (month(flowDate) = month(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps26 = dbcon.prepareStatement(sql);
                 stmt = ps26;
                 ps26.setString(1, String.valueOf((Object) deviceID));
                 rs = ps26.executeQuery();
                 while (rs.next())
                 {
                        String flowMonthlyTotal = rs.getString("flowMonthlyTotal");
                        //System.out.println(flowMonthlyTotal);                        
                        flowMeterdetails.put("flowMonthlyTotal",flowMonthlyTotal);
                 }
                 // rainQuarterlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowQuarterlyTotal from flow_daily_history where deviceID = ? and (year(flowDate) = year(curdate())) and (quarter(flowDate) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps27 = dbcon.prepareStatement(sql);
                 stmt = ps27;
                 ps27.setString(1, String.valueOf((Object) deviceID));
                 rs = ps27.executeQuery();
                 while (rs.next())
                 {
                        String flowQuarterlyTotal = rs.getString("flowQuarterlyTotal");
                        //System.out.println(flowQuarterlyTotal);                        
                        flowMeterdetails.put("flowQuarterlyTotal",flowQuarterlyTotal);
                 }
                 // rainYearlyTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowYearlyTotal from flow_daily_history where deviceID = ? and year(flowDate) = year(CURDATE())";
                 //System.out.println(sql);
                 PreparedStatement ps28 = dbcon.prepareStatement(sql);
                 stmt = ps28;
                 ps28.setString(1, String.valueOf((Object) deviceID));
                 rs = ps28.executeQuery();
                 while (rs.next())
                 {
                        String flowYearlyTotal = rs.getString("flowYearlyTotal");
                        //System.out.println(flowYearlyTotal);                        
                        flowMeterdetails.put("flowYearlyTotal",flowYearlyTotal);
                 }
                 // rainAllTimeTotal
                 sql = "select SUM(CAST(flowDailyL as DECIMAL(5,1))) as flowAllTimeTotal from flow_daily_history where deviceID = ?";
                 //System.out.println(sql);
                 PreparedStatement ps29 = dbcon.prepareStatement(sql);
                 stmt = ps29;
                 ps29.setString(1, String.valueOf((Object) deviceID));
                 rs = ps29.executeQuery();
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
                sql = "SELECT rainDailyMM from rain_daily_history where deviceID = ? and rainDate = CURDATE()";
                //System.out.println(sql);
                PreparedStatement ps30 = dbcon.prepareStatement(sql);
                stmt = ps30;
                ps30.setString(1, String.valueOf((Object) deviceID));
                rs = ps30.executeQuery();

                while (rs.next())
                {
                        String rainDailyMM = rs.getString("rainDailyMM");
                        //System.out.println(rainDailyMM);                        
                        rainGaugedetails.put("rainDailyMM",rainDailyMM);
                }
                // rainWeeklyTotal
                sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainWeeklyTotal from rain_daily_history where deviceID = ? and (year(rainDate) = year(curdate())) and (week(rainDate) = week(CURDATE()))";
               // System.out.println(sql);
                PreparedStatement ps31 = dbcon.prepareStatement(sql);
                stmt = ps31;
                ps31.setString(1, String.valueOf((Object) deviceID));
                rs = ps31.executeQuery();
                while (rs.next())
                {
                        String rainWeeklyTotal = rs.getString("rainWeeklyTotal");
                       // System.out.println(rainWeeklyTotal);                        
                        rainGaugedetails.put("rainWeeklyTotal",rainWeeklyTotal);
                }
                 // rainMonthlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainMonthlyTotal from rain_daily_history where deviceID = ? and (year(rainDate) = year(curdate())) and (month(rainDate) = month(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps32 = dbcon.prepareStatement(sql);
                 stmt = ps32;
                 ps32.setString(1, String.valueOf((Object) deviceID));
                 rs = ps32.executeQuery();
                 while (rs.next())
                 {
                        String rainMonthlyTotal = rs.getString("rainMonthlyTotal");
                       // System.out.println(rainMonthlyTotal);                        
                        rainGaugedetails.put("rainMonthlyTotal",rainMonthlyTotal);
                 }
                 // rainQuarterlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainQuarterlyTotal from rain_daily_history where deviceID = ? and (year(rainDate) = year(curdate())) and (quarter(rainDate) = quarter(CURDATE()))";
                 //System.out.println(sql);
                 PreparedStatement ps33 = dbcon.prepareStatement(sql);
                 stmt = ps33;
                 ps33.setString(1, String.valueOf((Object) deviceID));
                 rs = ps33.executeQuery();
                 while (rs.next())
                 {
                        String rainQuarterlyTotal = rs.getString("rainQuarterlyTotal");
                        //System.out.println(rainQuarterlyTotal);                        
                        rainGaugedetails.put("rainQuarterlyTotal",rainQuarterlyTotal);
                 }
                 // rainYearlyTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainYearlyTotal from rain_daily_history where deviceID = ? and year(rainDate) = year(CURDATE())";
                // System.out.println(sql);
                 PreparedStatement ps34 = dbcon.prepareStatement(sql);
                 stmt = ps34;
                 ps34.setString(1, String.valueOf((Object) deviceID));
                 rs = ps34.executeQuery();
                 while (rs.next())
                 {
                        String rainYearlyTotal = rs.getString("rainYearlyTotal");
                       // System.out.println(rainYearlyTotal);                        
                        rainGaugedetails.put("rainYearlyTotal",rainYearlyTotal);
                 }
                 // rainAllTimeTotal
                 sql = "select SUM(CAST(rainDailyMM as DECIMAL(5,1))) as rainAllTimeTotal from rain_daily_history where deviceID = ?";
                 //System.out.println(sql);
                 PreparedStatement ps35 = dbcon.prepareStatement(sql);
                 stmt = ps35;
                 ps35.setString(1, String.valueOf((Object) deviceID));
                 rs = ps35.executeQuery();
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
        /** True if the device has been adopted, so has a loraID the gateway can poll it on. */
        /** Solar/USB voltage for the app: "" when the node has not sent one (NULL = no data, not 0 V). */
        private static String solarText(String solarVoltage)
        {
                return solarVoltage == null ? "" : solarVoltage;
        }
        /** A weather reading for the app: "" when there is none (NULL = the sensor gave no reading, not 0). */
        private static String noDataText(String value)
        {
                return value == null ? "" : value;
        }
        private boolean hasLoraID(String deviceID) throws SQLException
        {
                try (PreparedStatement ps = dbcon.prepareStatement("select loraID from device where deviceID=?"))
                {
                        ps.setString(1, deviceID);
                        try (ResultSet rs = ps.executeQuery())
                        {
                                if (!rs.next()) return false;
                                String loraID = rs.getString("loraID");
                                return loraID != null && !loraID.trim().isEmpty();
                        }
                }
        }
        /**
         * Tank/trough distance sensor interval from the app: 0 = always on, 1-1440 = switch on every N minutes.
         * Stores it and, if it changed and the sensor is adopted, has xcismeshcontroller send SET_SENSOR_INTERVAL
         * to the node. Returns the interval now stored; a missing or bad value (an older app) changes nothing.
         */
        private int saveSensorInterval(String deviceID, JSONObject obj) throws SQLException
        {
                int stored = 0;
                try (PreparedStatement ps = dbcon.prepareStatement("select sensorInterval from device where deviceID=?"))
                {
                        ps.setString(1, deviceID);
                        try (ResultSet rs = ps.executeQuery())
                        {
                                if (rs.next()) stored = rs.getInt("sensorInterval");
                        }
                }
                int wanted = obj.optInt("sensorInterval", -1);
                if (wanted < 0 || wanted > 1440 || wanted == stored) return stored;
                try (PreparedStatement ps = dbcon.prepareStatement("update device set sensorInterval=? where deviceID=?"))
                {
                        ps.setInt(1, wanted);
                        ps.setString(2, deviceID);
                        ps.executeUpdate();
                }
                System.out.println("Sensor interval for device " + deviceID + " changed from " + stored + " to " + wanted);
                if (hasLoraID(deviceID)) MeshController.call(localPort, "setSensorInterval", deviceID);
                return wanted;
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?,rainAccumFreq=?,rainMMPerPulse=?  where deviceID=?";
                        //System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps36 = dbcon.prepareStatement(sql);
                        stmt = ps36;
                        ps36.setString(1, String.valueOf((Object) deviceName));
                        ps36.setString(2, String.valueOf((Object) deviceStatus));
                        ps36.setString(3, String.valueOf((Object) deviceIP));
                        ps36.setString(4, String.valueOf((Object) deviceLAT));
                        ps36.setString(5, String.valueOf((Object) deviceLONG));
                        ps36.setString(6, String.valueOf((Object) rainAccumFreq));
                        ps36.setString(7, String.valueOf((Object) rainMMPerPulse));
                        ps36.setString(8, String.valueOf((Object) deviceID));
                        result = ps36.executeUpdate();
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String req = obj.getString("req");
                       // System.out.println(deviceID);
                      //  System.out.println(req);
                        String deviceName = obj.getString("deviceName");
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?,flowAccumFreq=?,flowLPerPulse=?  where deviceID=?";
                      //  System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps37 = dbcon.prepareStatement(sql);
                        stmt = ps37;
                        ps37.setString(1, String.valueOf((Object) deviceName));
                        ps37.setString(2, String.valueOf((Object) deviceStatus));
                        ps37.setString(3, String.valueOf((Object) deviceIP));
                        ps37.setString(4, String.valueOf((Object) deviceLAT));
                        ps37.setString(5, String.valueOf((Object) deviceLONG));
                        ps37.setString(6, String.valueOf((Object) flowAccumFreq));
                        ps37.setString(7, String.valueOf((Object) flowLPerPulse));
                        ps37.setString(8, String.valueOf((Object) deviceID));
                        result = ps37.executeUpdate();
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        
                        
                        PreparedStatement psBore = dbcon.prepareStatement(
                                "update device set deviceName=?,deviceStatus=?,deviceIP=?, deviceLAT=?,deviceLONG=?,flowAccumFreq=?,flowLPerPulse=?"
                                + ",deviceVersion=?,boreOnPulseDuration=?,deviceComm=?  where deviceID=?");
                        stmt = psBore;
                        String[] boreValues = { deviceName, deviceStatus, deviceIP, deviceLAT, deviceLONG, flowAccumFreq, flowLPerPulse,
                                deviceVersion, boreOnPulseDuration, deviceComm, deviceID };
                        for (int i = 0; i < boreValues.length; i++)
                        {
                                psBore.setString(i + 1, String.valueOf((Object) boreValues[i]));
                        }
                        int result = -1;
                        result = psBore.executeUpdate();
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
			sql = "delete from device where deviceID = ?"; 
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps38 = dbcon.prepareStatement(sql);
                        stmt = ps38;
                        ps38.setString(1, String.valueOf((Object) deviceID));
                        result = ps38.executeUpdate();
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
			sql = "delete from user where userID = ?"; 
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps39 = dbcon.prepareStatement(sql);
                        stmt = ps39;
                        ps39.setString(1, String.valueOf((Object) userID));
                        result = ps39.executeUpdate();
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
        public Boolean addUser(PrintWriter out, String state, String userID, String userName, String userEmail, String userPassword, String userRole, String mobile)
        {
                System.out.print("addUser:");
                System.out.println(userID);
                char[] pw = userPassword.toCharArray();
                String hash;
                try
                {
                        hash = PasswordHasher.hash(pw);
                        // (removed: logged the password hash)
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
			// gateway_hash should be set to the name of the gateway so we know which gateway this user is assigned to.
			String gatewayHash = "NOTSET";
			// gatewayName should be set to the name of the gateway so we know which gateway this user is assigned to.
			String gatewayName = "NOTSET";
                        sql = "INSERT INTO user (userID, userName, email, password_hash, role,gateway_hash,gatewayName,mobile) VALUES (?, ?, ?,?, ?,?,?,?)";
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps40 = dbcon.prepareStatement(sql);
                        stmt = ps40;
                        ps40.setString(1, String.valueOf((Object) userID));
                        ps40.setString(2, String.valueOf((Object) userName));
                        ps40.setString(3, String.valueOf((Object) userEmail));
                        ps40.setString(4, String.valueOf((Object) hash));
                        ps40.setString(5, String.valueOf((Object) userRole));
                        ps40.setString(6, String.valueOf((Object) gatewayHash));
                        ps40.setString(7, String.valueOf((Object) gatewayName));
                        ps40.setString(8, String.valueOf((Object) mobile));
                        result = ps40.executeUpdate();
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
                catch(SQLIntegrityConstraintViolationException dup)
                {
                        // Tell the app, rather than answering with nothing.
                        System.out.println("addUser: " + userID + " already exists");
                        out.print(new JSONObject().put("error", new JSONObject().put("text",
                                "A user with the ID " + userID + " already exists")).toString());
                        return false;
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        out.print(new JSONObject().put("error", new JSONObject().put("text",
                                "The user could not be added")).toString());
                        return false;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        out.print(new JSONObject().put("error", new JSONObject().put("text",
                                "The user could not be added")).toString());
                        return false;
                }
        }
        public Boolean updateUser(PrintWriter out, String state, String userID, String userName, String userEmail, String userRole, String userPassword, String mobile)
        {
                System.out.print("updateUser:");
                System.out.println(userID);     
                System.out.println(userName);
                System.out.println(userEmail);
                System.out.println(userRole);
                System.out.println(mobile);
                System.out.println(userPassword);
                
                String sql;

                if (userPassword != null && !userPassword.isEmpty())
                {
                        String hash;
                        char[] pw = userPassword.toCharArray();
                        try
                        {
                                hash = PasswordHasher.hash(pw);
                                userPassword = hash;
                                // (removed: logged the password hash)
                        }
                        finally{
                                Arrays.fill(pw, '0');
                        }
                        sql = "update user set userName=?, email=?, role=?, mobile=?, password_hash=? where userID=?";
                }
                else
                {
                        sql = "update user set userName=?, email=?, role=?, mobile=? where userID=?";
                }


                try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps40 = dbcon.prepareStatement(sql);
                        stmt = ps40;
                        ps40.setString(1, userName);
                        ps40.setString(2, userEmail);
                        ps40.setString(3, userRole);
                        ps40.setString(4, mobile);
                        if (userPassword != null && !userPassword.isEmpty())
                        {
                                ps40.setString(5, userPassword);
                                ps40.setString(6, userID);
                                System.out.println("Executing update with: " + userName + ", " + userEmail + ", " + userRole + ", " + mobile + ", " + userPassword + ", " + userID);
                        }
                        else
                        {
                                ps40.setString(5, userID);
                                System.out.println("Executing update with: " + userName + ", " + userEmail + ", " + userRole + ", " + mobile + ", " + userID);
                        }
                        System.out.println("Prepared statement: " + ps40.toString());
                        result = ps40.executeUpdate();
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
                        sql = "INSERT INTO gateway (gatewayID, gatewayName, gatewayIP, gatewayLAT, gatewayLONG) VALUES (?, ?, ?,?, ?)";
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps41 = dbcon.prepareStatement(sql);
                        stmt = ps41;
                        ps41.setString(1, String.valueOf((Object) gatewayID));
                        ps41.setString(2, String.valueOf((Object) gatewayName));
                        ps41.setString(3, String.valueOf((Object) gatewayIP));
                        ps41.setString(4, String.valueOf((Object) gatewayLAT));
                        ps41.setString(5, String.valueOf((Object) gatewayLONG));
                        result = ps41.executeUpdate();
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
                        // (removed: logged the password hash)
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        JSONArray userData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "INSERT INTO user (userID, userName, email, password_hash, gateway_hash,gatewayName, role) VALUES (?, ?, ?,?, ?, ?, ?)";
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps42 = dbcon.prepareStatement(sql);
                        stmt = ps42;
                        ps42.setString(1, String.valueOf((Object) userID));
                        ps42.setString(2, String.valueOf((Object) userName));
                        ps42.setString(3, String.valueOf((Object) userEmail));
                        ps42.setString(4, String.valueOf((Object) hash));
                        ps42.setString(5, String.valueOf((Object) gatewayID));
                        ps42.setString(6, String.valueOf((Object) gatewayName));
                        ps42.setString(7, String.valueOf((Object) userRole));
                        result = ps42.executeUpdate();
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
                
                        sql = "SELECT email from user where userID=?";
                        System.out.println(sql);
                        PreparedStatement ps43 = dbcon.prepareStatement(sql);
                        stmt = ps43;
                        ps43.setString(1, String.valueOf((Object) userID));
                        ResultSet rs = ps43.executeQuery();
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
                
                        sql = "SELECT userID from user where email=?";
                        System.out.println(sql);
                        PreparedStatement ps44 = dbcon.prepareStatement(sql);
                        stmt = ps44;
                        ps44.setString(1, String.valueOf((Object) email));
                        ResultSet rs = ps44.executeQuery();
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
                        // (removed: logged the password hash)
                }
                finally{
                        Arrays.fill(pw, '0');
                }

                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "UPDATE user SET password_hash=? WHERE userID=?";
                        System.out.println(sql);
                        PreparedStatement ps45 = dbcon.prepareStatement(sql);
                        stmt = ps45;
                        ps45.setString(1, String.valueOf((Object) hash));
                        ps45.setString(2, String.valueOf((Object) userID));
                        ps45.executeUpdate();        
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
                        String sql = "DELETE FROM password_reset_tokens WHERE userId=?";
                        PreparedStatement ps46 = dbcon.prepareStatement(sql);
                        stmt = ps46;
                        ps46.setString(1, String.valueOf((Object) userID));
                        ps46.executeUpdate();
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
                        String sql = "SELECT * FROM password_reset_tokens WHERE token_hash=?";
                        PreparedStatement ps47 = dbcon.prepareStatement(sql);
                        stmt = ps47;
                        ps47.setString(1, String.valueOf((Object) tokenHash));
                        ResultSet rs = ps47.executeQuery();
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
                        PreparedStatement psToken = dbcon.prepareStatement("UPDATE password_reset_tokens SET used=1 WHERE id=?");
                        stmt = psToken;
                        psToken.setLong(1, id);
                        psToken.executeUpdate();
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
        }
        public Boolean getNodeSignalStrengthJSON(PrintWriter out, String deviceID)
        {
                try
                {
                        JSONArray nodeSignalData = new JSONArray();
                        stmt = dbcon.createStatement();
                        String sql = "SELECT id, deviceID, snr, rssi, hops, received_at "
                        + "FROM node_signal_strength "
                        + "WHERE deviceID = ? "
                        + "ORDER BY received_at DESC, id DESC "
                        + "LIMIT 1";
                        PreparedStatement ps = dbcon.prepareStatement(sql);
                        stmt = ps;
                        ps.setString(1, String.valueOf((Object) deviceID));
                        ResultSet rs = ps.executeQuery();
                        
                        while(rs.next())
                        {
                                deviceID = rs.getString("deviceID");
                                Integer snr = rs.getObject("snr",Integer.class);
                                Integer rssi = rs.getObject("rssi",Integer.class);
                                Integer hops = rs.getObject("hops",Integer.class);
                                String receivedAt = rs.getString("received_at");

                                JSONObject nodeSignalDetails = new JSONObject();
                                nodeSignalDetails.put("deviceID", deviceID);
                                nodeSignalDetails.put("snr", snr != null ? snr : JSONObject.NULL);
                                nodeSignalDetails.put("rssi", rssi != null ? rssi : JSONObject.NULL);
                                nodeSignalDetails.put("hops", hops != null ? hops : JSONObject.NULL);
                                nodeSignalDetails.put("received_at", receivedAt);

                                nodeSignalData.put(nodeSignalDetails);
                        }
                        JSONObject signalData = new JSONObject();
                        signalData.put("nodeSignalData", nodeSignalData);
                        out.print(signalData.toString());
                        rs.close();
                        stmt.close();
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                }
                return true;
        }
         // Mesh routing table recorded by xcismeshserver (tables mesh_route_snapshot and mesh_route).
        // snapshotID null or <= 0 returns the latest snapshot. Writes:
        // {"snapshot": {id, taken, gateway, route_count} or null,
        //  "meshRoutes": [{destination, next_hop, state, state_name, direct,
        //                  destination_deviceID, destination_name, next_hop_name}, ...]}
        public Boolean getMeshRoutesJSON(PrintWriter out, Integer snapshotID)
        {
                JSONObject result = new JSONObject();
                JSONArray meshRoutes = new JSONArray();
                result.put("snapshot", JSONObject.NULL);
                result.put("meshRoutes", meshRoutes);
                try
                {
                        String snapSql = (snapshotID != null && snapshotID > 0)
                                ? "SELECT id, taken, gateway, route_count FROM mesh_route_snapshot WHERE id = ?"
                                : "SELECT id, taken, gateway, route_count FROM mesh_route_snapshot ORDER BY id DESC LIMIT 1";
                        int id = -1;
                        try (PreparedStatement ps = dbcon.prepareStatement(snapSql))
                        {
                                if (snapshotID != null && snapshotID > 0) ps.setInt(1, snapshotID);
                                try (ResultSet rs = ps.executeQuery())
                                {
                                        if (rs.next())
                                        {
                                                id = rs.getInt("id");
                                                JSONObject snapshot = new JSONObject();
                                                snapshot.put("id", id);
                                                snapshot.put("taken", rs.getString("taken"));
                                                snapshot.put("gateway", rs.getInt("gateway"));
                                                snapshot.put("route_count", rs.getInt("route_count"));
                                                result.put("snapshot", snapshot);
                                        }
                                }
                        }
                        if (id > 0)
                        {
                                // Device names come from the device table by loraID; a node with
                                // no device row gets null names.
                                String routeSql = "SELECT r.destination, r.next_hop, r.state, "
                                + "(SELECT d.deviceID FROM device d WHERE d.loraID = r.destination LIMIT 1) AS destination_deviceID, "
                                + "(SELECT d.deviceName FROM device d WHERE d.loraID = r.destination LIMIT 1) AS destination_name, "
                                + "(SELECT d.deviceName FROM device d WHERE d.loraID = r.next_hop LIMIT 1) AS next_hop_name "
                                + "FROM mesh_route r "
                                + "WHERE r.snapshot_id = ? "
                                + "ORDER BY r.destination";
                                try (PreparedStatement ps = dbcon.prepareStatement(routeSql))
                                {
                                        ps.setInt(1, id);
                                        try (ResultSet rs = ps.executeQuery())
                                        {
                                                while (rs.next())
                                                {
                                                        int destination = rs.getInt("destination");
                                                        int nextHop = rs.getInt("next_hop");
                                                        int state = rs.getInt("state");
                                                        String destDeviceID = rs.getString("destination_deviceID");
                                                        String destName = rs.getString("destination_name");
                                                        String hopName = rs.getString("next_hop_name");

                                                        JSONObject route = new JSONObject();
                                                        route.put("destination", destination);
                                                        route.put("next_hop", nextHop);
                                                        route.put("state", state);
                                                        route.put("state_name", meshRouteStateName(state));
                                                        route.put("direct", destination == nextHop);
                                                        route.put("destination_deviceID", destDeviceID != null ? destDeviceID : JSONObject.NULL);
                                                        route.put("destination_name", destName != null ? destName : JSONObject.NULL);
                                                        route.put("next_hop_name", hopName != null ? hopName : JSONObject.NULL);
                                                        meshRoutes.put(route);
                                                }
                                        }
                                }
                        }
                }
                catch(SQLException se)
                {
                        se.printStackTrace();
                        result.put("error", "database error");
                        out.print(result.toString());
                        return false;
                }
                out.print(result.toString());
                return true;
        }
        // RHRouter::RouteState values
        private static String meshRouteStateName(int state)
        {
                switch (state)
                {
                        case 0: return "Invalid";
                        case 1: return "Discovering";
                        case 2: return "Valid";
                        default: return "Unknown";
                }
        }
        public Boolean getRainGaugeSettingsJSON(PrintWriter out, String deviceID, String req)
	{
		try
		{
                JSONArray rainGaugeData = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate from device where deviceID=?";
                //System.out.println(sql);
                PreparedStatement ps48 = dbcon.prepareStatement(sql);
                stmt = ps48;
                ps48.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps48.executeQuery();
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceVersion,deviceBattery,solarVoltage,deviceUID,deviceStatus deviceStatusDate from device where deviceID=?";
                //System.out.println(sql);
                PreparedStatement ps49 = dbcon.prepareStatement(sql);
                stmt = ps49;
                ps49.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps49.executeQuery();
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
                        windSensordetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                
                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion from device where deviceType = 'WindSensor'";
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
                        windSensordetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion from device where deviceType = 'WindSensor'";
		sql+= " and deviceStatus = ?";
                //System.out.println(sql);
                PreparedStatement ps50 = dbcon.prepareStatement(sql);
                stmt = ps50;
                ps50.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps50.executeQuery();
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
                        windSensordetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?  where deviceID=?";
                        //System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps51 = dbcon.prepareStatement(sql);
                        stmt = ps51;
                        ps51.setString(1, String.valueOf((Object) deviceName));
                        ps51.setString(2, String.valueOf((Object) deviceStatus));
                        ps51.setString(3, String.valueOf((Object) deviceIP));
                        ps51.setString(4, String.valueOf((Object) deviceLAT));
                        ps51.setString(5, String.valueOf((Object) deviceLONG));
                        ps51.setString(6, String.valueOf((Object) deviceID));
                        result = ps51.executeUpdate();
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

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,windSpeed,windDirection,windCompassDirection,windGust,windTimeStamp,deviceVersion,deviceBattery,solarVoltage,deviceUID,deviceStatus deviceStatusDate from device where deviceID=?";
                System.out.println(sql);
                PreparedStatement ps52 = dbcon.prepareStatement(sql);
                stmt = ps52;
                ps52.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps52.executeQuery();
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
                        windSensordetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
	public Boolean getWindSensorIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate, String fromDate, String toDate)
        {
                try
                {
                JSONArray windSensorDailyHistory = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;
                String selector;


		//sql = "select windSpeed,windDirection,windCompassDirection,windTimeStamp, cast(deviceStatusDate as TIME) as windTime, cast(deviceStatusDate as DATE) as deviceStatusDate, deviceStatusDate as windDateTime from wind_history where deviceID = '" + deviceID + "' and cast(deviceStatusDate as DATE) = curdate() order by windTime desc";
		//sql += " limit 100 "; // temporary limit to stop errors on the ap
                // Range_Speed_Time: every hour of every day from fromDate to toDate ("yyyy-MM-dd"),
                // both days included in full, with the date in windDateTime.
                boolean isRange = "Range_Speed_Time".equalsIgnoreCase(req);
                String hourFormat = isRange ? "%Y-%m-%d %H:00:00" : "%H:00:00";

                sql = "SELECT DATE_FORMAT(deviceStatusDate, '" + hourFormat + "') AS hour,";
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
                if (isRange)
                {
                        sql += " WHERE deviceID = ?";
                        sql += " AND deviceStatusDate >= ?";
                        sql += " AND deviceStatusDate < ? + INTERVAL 1 DAY";
                        sql += " GROUP BY hour";
                        sql += " ORDER BY hour";
                }
                else
                {
                        sql += " WHERE DATE(deviceStatusDate) = ?";
                        sql += " AND deviceID = ?";
                        sql += " GROUP BY DATE_FORMAT(deviceStatusDate, '%H')";
                }
                
               
        
                System.out.println(sql);
                PreparedStatement ps53 = dbcon.prepareStatement(sql);
                stmt = ps53;
                if (isRange)
                {
                        ps53.setString(1, deviceID);
                        ps53.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps53.setDate(3, java.sql.Date.valueOf(toDate));
                }
                else
                {
                        ps53.setString(1, String.valueOf((Object) selectedDate));
                        ps53.setString(2, deviceID);
                }
                ResultSet rs = ps53.executeQuery();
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
	public Boolean getWindSensorDirectionHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate, String fromDate, String toDate)
        {
		try
                {
                JSONArray windSensorDailyHistory = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;
		String selector = " AND cast(deviceStatusDate as DATE) = curdate()";
		
		if (req.equals("Daily_Speed_Direction_Weekly"))
                {
                        selector = " AND year(cast(deviceStatusDate as DATE)) = year(curdate()) and week(cast(deviceStatusDate as DATE)) = week(curdate())";
                }
                // Monthly
                if (req.equals("Daily_Speed_Direction_Monthly"))
                {
			selector = " AND year(cast(deviceStatusDate as DATE)) = year(curdate()) and month(cast(deviceStatusDate as DATE)) = month(curdate())";	
                }
                // Quarterly
                if (req.equals("Daily_Speed_Direction_Quarterly"))
                {
			selector = " AND year(cast(deviceStatusDate as DATE)) = year(curdate()) and quarter(cast(deviceStatusDate as DATE)) = quarter(curdate())";
                }
                // Yearly
                if (req.equals("Daily_Speed_Direction_Yearly"))
                {
			 selector = " AND year(cast(deviceStatusDate as DATE)) = year(curdate())";
                }
                // All Time
                if (req.equals("Daily_Speed_Direction_AllTime"))
                {
                        selector = "";
                }
                 // Daily
                 if (req.equals("Daily_Speed_Direction"))
                 {
                         //selector = "  WHERE cast(deviceStatusDate as DATE) = curdate() ";
                         // selectedDate is inserted into SQL, so only accept YYYY-MM-DD.
                         selector = " AND date(deviceStatusDate) = "
                                 + (selectedDate != null && selectedDate.matches("\\d{4}-\\d{2}-\\d{2}") ? "'" + selectedDate + "'" : "curdate()");
                 }
                // Range: counts over every day from fromDate to toDate ("yyyy-MM-dd"), both days included.
                boolean isRange = "Range_Speed_Direction".equalsIgnoreCase(req);
                if (isRange)
                {
                        selector = " AND deviceStatusDate >= ? AND deviceStatusDate < ? + INTERVAL 1 DAY";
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
		// Only this wind sensor's readings; selector adds the date conditions.
		sql+= " WHERE deviceID = ?";
		sql+= selector;
    		sql+= " GROUP BY speedBin, directionSector order by frequency desc";
			

                System.out.println(sql);
                PreparedStatement ps = dbcon.prepareStatement(sql);
                stmt = ps;
                ps.setString(1, deviceID);
                if (isRange)
                {
                        ps.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps.setDate(3, java.sql.Date.valueOf(toDate));
                }
                ResultSet rs = ps.executeQuery();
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate from device where deviceID=?";
               // System.out.println(sql);
                PreparedStatement ps54 = dbcon.prepareStatement(sql);
                stmt = ps54;
                ps54.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps54.executeQuery();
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

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion from device where deviceType = 'FlowMeter'";
		sql+= " and deviceStatus = ?";
               // System.out.println(sql);
                PreparedStatement ps55 = dbcon.prepareStatement(sql);
                stmt = ps55;
                ps55.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps55.executeQuery();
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
                        flowMeterdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,flowLPerPulse,flowLPerScan, flowPulsesPerScan, flowingFlag,flowTimeStamp,flowAccumFreq,flowDate,flowRate, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion from device where deviceType = 'FlowMeter'";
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
                        flowMeterdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion,rainDailyMM from device where deviceType = 'RainGauge'";
		sql+= " and deviceStatus = ?";
                //System.out.println(sql);
                PreparedStatement ps56 = dbcon.prepareStatement(sql);
                stmt = ps56;
                ps56.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps56.executeQuery();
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
                        rainGaugedetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                
                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,rainMMPerPulse,rainMMPerScan, rainPulsesPerScan, rainingFlag,rainTimeStamp,rainAccumFreq,rainDate, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion,rainDailyMM from device where deviceType = 'RainGauge'";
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
                        rainGaugedetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
                        String deviceLAT = obj.getString("deviceLAT");
                        String deviceLONG = obj.getString("deviceLONG");
                        // Site altitude (metres, blank = use the farm's). Older app builds don't
                        // send it, and then it is left as it is.
                        boolean altitudeSent = obj.has("deviceAltitude");
                        Integer deviceAltitude = null;
                        if (altitudeSent)
                        {
                                try
                                {
                                        deviceAltitude = SeaLevel.parseAltitude(obj.optString("deviceAltitude", ""));
                                }
                                catch (IllegalArgumentException bad)
                                {
                                        JSONObject refused = new JSONObject();
                                        refused.put("deviceID", deviceID);
                                        refused.put("responseStatus", "badAltitude");
                                        JSONObject weatherStns = new JSONObject();
                                        weatherStns.put("weatherStnData", new JSONArray().put(refused));
                                        out.print(weatherStns.toString());
                                        return true;
                                }
                        }

                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?" + (altitudeSent ? ",deviceAltitude=?" : "") + "  where deviceID=?";
                        //System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps57 = dbcon.prepareStatement(sql);
                        stmt = ps57;
                        ps57.setString(1, String.valueOf((Object) deviceName));
                        ps57.setString(2, String.valueOf((Object) deviceStatus));
                        ps57.setString(3, String.valueOf((Object) deviceIP));
                        ps57.setString(4, String.valueOf((Object) deviceLAT));
                        ps57.setString(5, String.valueOf((Object) deviceLONG));
                        int next = 6;
                        if (altitudeSent)
                        {
                                if (deviceAltitude == null) ps57.setNull(next++, java.sql.Types.INTEGER);
                                else ps57.setInt(next++, deviceAltitude);
                        }
                        ps57.setString(next, String.valueOf((Object) deviceID));
                        result = ps57.executeUpdate();
                        // Should read back the update to confirm success
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);                  
                        weatherStndetails.put("deviceIP",deviceIP);
                        weatherStndetails.put("loraID",loraID);
                        weatherStndetails.put("deviceLAT",deviceLAT);
                        weatherStndetails.put("deviceLONG",deviceLONG);
                        if (altitudeSent) weatherStndetails.put("deviceAltitude",SeaLevel.json(deviceAltitude));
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
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,solarVoltage,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,pressure,altitude,deviceAltitude, deviceBattery,deviceStatusDate from device where deviceID=?";

                //System.out.println(sql);
                Integer farmAltitude = SeaLevel.farmAltitude(dbcon);
                PreparedStatement ps58 = dbcon.prepareStatement(sql);
                stmt = ps58;
                ps58.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps58.executeQuery();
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
                        weatherStndetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",noDataText(temperature));
                        weatherStndetails.put("humidity",noDataText(humidity));
                        weatherStndetails.put("altitude",noDataText(altitude));
                        weatherStndetails.put("pressure",noDataText(pressure));
                        // Sea-level pressure from the station's altitude, or the farm's (see SeaLevel).
                        Integer stationAltitude = SeaLevel.column(rs, "deviceAltitude");
                        Integer altitudeUsed = SeaLevel.altitudeUsed(stationAltitude, farmAltitude);
                        weatherStndetails.put("deviceAltitude",SeaLevel.json(stationAltitude));
                        weatherStndetails.put("farmAltitude",SeaLevel.json(farmAltitude));
                        weatherStndetails.put("altitudeUsed",SeaLevel.json(altitudeUsed));
                        weatherStndetails.put("pressureSeaLevel",SeaLevel.text(pressure, altitudeUsed));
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

                sql = "SELECT deviceID,deviceStatus, deviceName, deviceMode,temperature,pressure,humidity,altitude,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceUID,deviceVersion,deviceAltitude from device where deviceType = 'WSTN'";
		sql+= " and deviceStatus = ?";
                Integer farmAltitude = SeaLevel.farmAltitude(dbcon);
                PreparedStatement ps59 = dbcon.prepareStatement(sql);
                stmt = ps59;
                ps59.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps59.executeQuery();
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
                        weatherStndetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",noDataText(temperature));
                        weatherStndetails.put("humidity",noDataText(humidity));
                        weatherStndetails.put("altitude",noDataText(altitude));
                      
                        weatherStndetails.put("pressure",noDataText(pressure));
                        // Sea-level pressure from the station's altitude, or the farm's (see SeaLevel).
                        Integer stationAltitude = SeaLevel.column(rs, "deviceAltitude");
                        Integer altitudeUsed = SeaLevel.altitudeUsed(stationAltitude, farmAltitude);
                        weatherStndetails.put("deviceAltitude",SeaLevel.json(stationAltitude));
                        weatherStndetails.put("farmAltitude",SeaLevel.json(farmAltitude));
                        weatherStndetails.put("altitudeUsed",SeaLevel.json(altitudeUsed));
                        weatherStndetails.put("pressureSeaLevel",SeaLevel.text(pressure, altitudeUsed));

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
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,solarVoltage,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,pressure,windSpeed,direction, rainInchesPerHour,rainTotalInches, deviceBattery,deviceStatusDate,deviceAltitude from device where deviceID=?";

                //System.out.println(sql);
                Integer farmAltitude = SeaLevel.farmAltitude(dbcon);
                PreparedStatement ps60 = dbcon.prepareStatement(sql);
                stmt = ps60;
                ps60.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps60.executeQuery();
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
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        //String rainMMPerHour_string = Float.toString(rainMMPerHour);
                        String rainMMPerHour_string = inchesToMM(rainInchesPerHour);

                        String rainTotalInches = rs.getString("rainTotalInches");
                        //String rainTotalMM_string = Float.toString(rainTotalMM);
                        String rainTotalMM_string = inchesToMM(rainTotalInches);

                        String pressure = rs.getString("pressure");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",noDataText(temperature));
                        weatherStndetails.put("humidity",noDataText(humidity));
                        weatherStndetails.put("windSpeed",windSpeed);
                        weatherStndetails.put("direction",getCompassPoint(direction));
                        weatherStndetails.put("pressure",noDataText(pressure));
                        // Sea-level pressure from the station's altitude, or the farm's (see SeaLevel).
                        Integer stationAltitude = SeaLevel.column(rs, "deviceAltitude");
                        Integer altitudeUsed = SeaLevel.altitudeUsed(stationAltitude, farmAltitude);
                        weatherStndetails.put("deviceAltitude",SeaLevel.json(stationAltitude));
                        weatherStndetails.put("farmAltitude",SeaLevel.json(farmAltitude));
                        weatherStndetails.put("altitudeUsed",SeaLevel.json(altitudeUsed));
                        weatherStndetails.put("pressureSeaLevel",SeaLevel.text(pressure, altitudeUsed));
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
                
                sql = "SELECT deviceID,deviceStatus,deviceStatus,deviceName,deviceVersion,deviceBattery,solarVoltage,deviceUID, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, temperature, humidity,windSpeed,direction, rainInchesPerHour,rainTotalInches,pressure, deviceBattery, deviceStatusDate,deviceAltitude from device where deviceType = 'WSTN'";
                Integer farmAltitude = SeaLevel.farmAltitude(dbcon);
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
                        DecimalFormat decimalFormat = new DecimalFormat("#.00");
                        //String rainMMPerHour_string = Float.toString(rainMMPerHour);
                        String rainMMPerHour_string = inchesToMM(rainInchesPerHour);

                        String rainTotalInches = rs.getString("rainTotalInches");
                        //String rainTotalMM_string = Float.toString(rainTotalMM);
                        String rainTotalMM_string = inchesToMM(rainTotalInches);

                        String pressure = rs.getString("pressure");
                        String deviceStatusDate = rs.getString("deviceStatusDate");
        
                        JSONObject weatherStndetails = new JSONObject();
                        weatherStndetails.put("deviceID", deviceID);
                        weatherStndetails.put("deviceStatus", deviceStatus);
                        weatherStndetails.put("deviceName", deviceName);
                        weatherStndetails.put("deviceMode",deviceMode);
                        weatherStndetails.put("deviceBattery",deviceBattery);
                        weatherStndetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
                        weatherStndetails.put("deviceVersion",deviceVersion);
                        weatherStndetails.put("deviceUID",deviceUID);
                        weatherStndetails.put("temperature",noDataText(temperature));
                        weatherStndetails.put("humidity",noDataText(humidity));
                        weatherStndetails.put("windSpeed",windSpeed);
                        weatherStndetails.put("direction",getCompassPoint(direction));
                        weatherStndetails.put("pressure",noDataText(pressure));
                        // Sea-level pressure from the station's altitude, or the farm's (see SeaLevel).
                        Integer stationAltitude = SeaLevel.column(rs, "deviceAltitude");
                        Integer altitudeUsed = SeaLevel.altitudeUsed(stationAltitude, farmAltitude);
                        weatherStndetails.put("deviceAltitude",SeaLevel.json(stationAltitude));
                        weatherStndetails.put("farmAltitude",SeaLevel.json(farmAltitude));
                        weatherStndetails.put("altitudeUsed",SeaLevel.json(altitudeUsed));
                        weatherStndetails.put("pressureSeaLevel",SeaLevel.text(pressure, altitudeUsed));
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
        public Boolean getWeatherStnIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate, String fromDate, String toDate)
        {
                try
		{
                JSONArray weatherStnDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;
                
                boolean isRange = "Range".equalsIgnoreCase(req);

                if (isRange)
                {
                        // One row per hour for every day from fromDate to toDate ("yyyy-MM-dd"),
                        // both days included in full. Each row carries its date and its hour.
                        sql =  "SELECT DATE_FORMAT(deviceStatusDate, '%Y-%m-%d') AS day_bucket,";
                        sql += " DATE_FORMAT(deviceStatusDate, '%H:00:00') AS hour_bucket";
                        sql += ", ROUND(AVG(temperature),2) AS avg_temperature";
                        sql += ", ROUND(AVG(humidity),0) AS avg_humidity";
                        sql += ", ROUND(AVG(pressure),0) AS avg_pressure";
                        sql += " FROM weather_history WHERE deviceID = ?";
                        sql += " AND deviceStatusDate >= ?";
                        sql += " AND deviceStatusDate < ? + INTERVAL 1 DAY";
                        sql += " GROUP BY day_bucket, hour_bucket";
                        sql += " ORDER BY day_bucket, hour_bucket;";
                }
                else
                {
                        sql =  "SELECT DATE_FORMAT(deviceStatusDate, '%H:00:00') AS hour_bucket,";
                        sql += " ROUND(AVG(temperature),2) AS avg_temperature";
                        sql += ", ROUND(AVG(humidity),0) AS avg_humidity";
                        sql += ", ROUND(AVG(pressure),0) AS avg_pressure";
                        //sql += " FROM weather_history WHERE date(deviceStatusDate) = CURDATE()";
                        sql += " FROM weather_history WHERE date(deviceStatusDate) = ?";
                        sql += " AND deviceID = ?";
                        sql += " GROUP BY DATE_FORMAT(deviceStatusDate, '%Y-%m-%d %H:00:00')";
                        sql += " ORDER BY hour_bucket;";
                }

                System.out.println(sql);
                // Sea-level pressure uses the station's altitude as set now (or the farm's).
                Integer altitudeUsed = SeaLevel.stationAltitude(dbcon, deviceID);
                PreparedStatement ps61 = dbcon.prepareStatement(sql);
                stmt = ps61;
                if (isRange)
                {
                        ps61.setString(1, deviceID);
                        ps61.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps61.setDate(3, java.sql.Date.valueOf(toDate));
                }
                else
                {
                        ps61.setString(1, String.valueOf((Object) selectedDate));
                        ps61.setString(2, String.valueOf((Object) deviceID));
                }
                ResultSet rs = ps61.executeQuery();
                while(rs.next())
                {
        
                        String temperature = rs.getString("avg_temperature");
                        String humidity = rs.getString("avg_humidity");
                        String pressure = rs.getString("avg_pressure");
                        String hour = rs.getString("hour_bucket");
                        JSONObject weatherStnHistory = new JSONObject();

                        weatherStnHistory.put("temperature",noDataText(temperature));
                        weatherStnHistory.put("humidity",noDataText(humidity));
                        weatherStnHistory.put("pressure",noDataText(pressure));
                        weatherStnHistory.put("pressureSeaLevel",SeaLevel.text(pressure, altitudeUsed));
                        weatherStnHistory.put("hour",hour);
                        if (isRange)
                        {
                                // A range spans many days, so each hour also carries its date.
                                String date = rs.getString("day_bucket");
                                weatherStnHistory.put("date",date);
                                weatherStnHistory.put("dateTime",date + " " + hour);
                        }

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
           // One row per day, worked out from the raw readings in weather_history.
        // req: Weekly, Monthly, Quarterly, Yearly or AllTime (Daily is handled by
        // getWeatherStnIntraDayHistoryJSON). The periods match the rain gauge ones, but
        // are written as date ranges so the (deviceID, deviceStatusDate) index is used.
        public Boolean getWeatherStnDailyHistoryJSON(PrintWriter out, String deviceID, String req)
        {
                String start;
                if (req.equals("Weekly"))
                {
                        // Week starts on Sunday, the same as WEEK() mode 0 used elsewhere.
                        start = "CURDATE() - INTERVAL (DAYOFWEEK(CURDATE()) - 1) DAY";
                }
                else if (req.equals("Monthly"))
                {
                        start = "CURDATE() - INTERVAL (DAYOFMONTH(CURDATE()) - 1) DAY";
                }
                else if (req.equals("Quarterly"))
                {
                        start = "MAKEDATE(YEAR(CURDATE()), 1) + INTERVAL (QUARTER(CURDATE()) - 1) QUARTER";
                }
                else if (req.equals("Yearly"))
                {
                        start = "MAKEDATE(YEAR(CURDATE()), 1)";
                }
                else if (req.equals("AllTime"))
                {
                        start = null;
                }
                else
                {
                        start = "CURDATE()";
                }

                String sql = "SELECT DATE(deviceStatusDate) AS d"
                        + ", ROUND(AVG(temperature),2) AS avg_temperature"
                        + ", ROUND(MIN(temperature),2) AS min_temperature"
                        + ", ROUND(MAX(temperature),2) AS max_temperature"
                        + ", ROUND(AVG(humidity),0) AS avg_humidity"
                        + ", ROUND(MIN(humidity),0) AS min_humidity"
                        + ", ROUND(MAX(humidity),0) AS max_humidity"
                        + ", ROUND(AVG(pressure),0) AS avg_pressure"
                        + ", ROUND(MIN(pressure),0) AS min_pressure"
                        + ", ROUND(MAX(pressure),0) AS max_pressure"
                        + ", COUNT(*) AS readings"
                        + " FROM weather_history WHERE deviceID = ?"
                        + (start == null ? "" : " AND deviceStatusDate >= " + start)
                        + " GROUP BY d ORDER BY d DESC LIMIT 366";

                try (PreparedStatement ps = dbcon.prepareStatement(sql))
                {
                        ps.setString(1, deviceID);
                        // Sea-level pressure uses the station's altitude as set now (or the farm's).
                        Integer altitudeUsed = SeaLevel.stationAltitude(dbcon, deviceID);
                        List<JSONObject> days = new ArrayList<>();
                        try (ResultSet rs = ps.executeQuery())
                        {
                                while (rs.next())
                                {
                                        JSONObject day = new JSONObject();
                                        day.put("date", rs.getString("d"));
                                        day.put("temperature", noDataText(rs.getString("avg_temperature")));
                                        day.put("temperatureMin", noDataText(rs.getString("min_temperature")));
                                        day.put("temperatureMax", noDataText(rs.getString("max_temperature")));
                                        day.put("humidity", noDataText(rs.getString("avg_humidity")));
                                        day.put("humidityMin", noDataText(rs.getString("min_humidity")));
                                        day.put("humidityMax", noDataText(rs.getString("max_humidity")));
                                        day.put("pressure", noDataText(rs.getString("avg_pressure")));
                                        day.put("pressureMin", noDataText(rs.getString("min_pressure")));
                                        day.put("pressureMax", noDataText(rs.getString("max_pressure")));
                                        day.put("pressureSeaLevel", SeaLevel.text(rs.getString("avg_pressure"), altitudeUsed));
                                        day.put("pressureSeaLevelMin", SeaLevel.text(rs.getString("min_pressure"), altitudeUsed));
                                        day.put("pressureSeaLevelMax", SeaLevel.text(rs.getString("max_pressure"), altitudeUsed));
                                        day.put("readings", rs.getInt("readings"));
                                        days.add(day);
                                }
                        }
                        // Newest 366 days were read; send them oldest first like the other history calls.
                        Collections.reverse(days);
                        JSONArray weatherStnDailyHistory = new JSONArray(days);

                        JSONObject result = new JSONObject();
                        result.put("weatherStnDailyHistory", weatherStnDailyHistory);
                        out.print(result.toString());
                        return true;
                }
                catch (Exception e)
                {
                        e.printStackTrace();
                        return false;
                }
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?,fenceMultiplier=?,fenceOnValue=?,fenceLowValue=?,fenceOffValue=?  where deviceID=?";
                       // System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps62 = dbcon.prepareStatement(sql);
                        stmt = ps62;
                        ps62.setString(1, String.valueOf((Object) deviceName));
                        ps62.setString(2, String.valueOf((Object) deviceStatus));
                        ps62.setString(3, String.valueOf((Object) deviceIP));
                        ps62.setString(4, String.valueOf((Object) deviceLAT));
                        ps62.setString(5, String.valueOf((Object) deviceLONG));
                        ps62.setString(6, String.valueOf((Object) fenceMultiplier));
                        ps62.setString(7, String.valueOf((Object) fenceOnValue));
                        ps62.setString(8, String.valueOf((Object) fenceLowValue));
                        ps62.setString(9, String.valueOf((Object) fenceOffValue));
                        ps62.setString(10, String.valueOf((Object) deviceID));
                        result = ps62.executeUpdate();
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus from device where deviceID=?";
                PreparedStatement ps63 = dbcon.prepareStatement(sql);
                stmt = ps63;
                ps63.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps63.executeQuery();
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

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID from device where deviceType = 'Fence'";
		sql+= " and deviceStatus = ?";
                PreparedStatement ps64 = dbcon.prepareStatement(sql);
                stmt = ps64;
                ps64.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps64.executeQuery();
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
                        fencedetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, fenceOffValue, fenceLowValue, fenceOnValue, fenceValue,fenceVoltage, fenceMultiplier,deviceStatusDate, fenceStatus,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID from device where deviceType = 'Fence'";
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
                        fencedetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String deviceIP = obj.getString("deviceIP");
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?,troughOverFlowHeight=?,troughFullHeight=?,troughEmptyHeight=?  where deviceID=?";
                       	System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps65 = dbcon.prepareStatement(sql);
                        stmt = ps65;
                        ps65.setString(1, String.valueOf((Object) deviceName));
                        ps65.setString(2, String.valueOf((Object) deviceStatus));
                        ps65.setString(3, String.valueOf((Object) deviceIP));
                        ps65.setString(4, String.valueOf((Object) deviceLAT));
                        ps65.setString(5, String.valueOf((Object) deviceLONG));
                        ps65.setString(6, String.valueOf((Object) troughOverFlowHeight));
                        ps65.setString(7, String.valueOf((Object) troughFullHeight));
                        ps65.setString(8, String.valueOf((Object) troughEmptyHeight));
                        ps65.setString(9, String.valueOf((Object) deviceID));
                        result = ps65.executeUpdate();
                        int sensorInterval = saveSensorInterval(deviceID, obj);
                        // Should read back the update to confirm success
                                JSONObject troughdetails = new JSONObject();
                                troughdetails.put("sensorInterval", sensorInterval);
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName,deviceLevel,deviceMode, availDepth, totalDepth, troughStatus, troughValue, deviceStatusDate, deviceType, deviceIP,loraID,deviceLAT,deviceLONG,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,sensorInterval from device where deviceID=?";
               // System.out.println(sql);
                PreparedStatement ps66 = dbcon.prepareStatement(sql);
                stmt = ps66;
                ps66.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps66.executeQuery();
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
                        troughdetails.put("deviceLevel",noDataText(deviceLevel));
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",noDataText(availDepth));
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",noDataText(troughStatus));
                        troughdetails.put("troughValue",noDataText(troughValue));
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        troughdetails.put("sensorInterval",rs.getInt("sensorInterval"));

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

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,totalDepth,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,troughStatus,troughValue,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID from device where deviceType = 'Trough'";
		sql+= " and deviceStatus = ?";
               // System.out.println(sql);
                PreparedStatement ps67 = dbcon.prepareStatement(sql);
                stmt = ps67;
                ps67.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps67.executeQuery();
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
                        troughdetails.put("deviceLevel",noDataText(deviceLevel));
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",noDataText(availDepth));
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",noDataText(troughStatus));
                        troughdetails.put("troughValue",noDataText(troughValue));
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        troughdetails.put("deviceComm",deviceComm);
                        troughdetails.put("deviceBattery",deviceBattery);
                        troughdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,totalDepth,troughOverFlowHeight,troughFullHeight,troughEmptyHeight,troughStatus,troughValue,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID from device where deviceType = 'Trough'";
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
                        troughdetails.put("deviceLevel",noDataText(deviceLevel));
                        troughdetails.put("deviceMode",deviceMode);
                        troughdetails.put("availDepth",noDataText(availDepth));
                        troughdetails.put("totalDepth",totalDepth);
                        troughdetails.put("troughOverFlowHeight",troughOverFlowHeight);
                        troughdetails.put("troughFullHeight",troughFullHeight);
                        troughdetails.put("troughEmptyHeight",troughEmptyHeight);
                        troughdetails.put("troughStatus",noDataText(troughStatus));
                        troughdetails.put("troughValue",noDataText(troughValue));
                        troughdetails.put("deviceStatusDate",deviceStatusDate);
                        troughdetails.put("deviceType",deviceType);
                        troughdetails.put("deviceIP",deviceIP);
                        troughdetails.put("loraID",loraID);
                        troughdetails.put("deviceLAT",deviceLAT);
                        troughdetails.put("deviceLONG",deviceLONG);
                        troughdetails.put("deviceComm",deviceComm);
                        troughdetails.put("deviceBattery",deviceBattery);
                        troughdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceType = 'Bore'";
               	sql+= " and deviceStatus = ?"; 
		PreparedStatement ps68 = dbcon.prepareStatement(sql);
		stmt = ps68;
		ps68.setString(1, String.valueOf((Object) state));
		ResultSet rs = ps68.executeQuery();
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
                        boredetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceType = 'Bore'";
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
                        boredetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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

                sql = "SELECT deviceID,deviceStatus,deviceName, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG, boreStatus, boreCurrent,boreFlowRate,boreVolume, boreState,deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID,flowLPerPulse,flowLPerScan,flowPulsesPerScan, flowTimeStamp,flowAccumFreq,boreOnPulseDuration from device where deviceID=?";
                PreparedStatement ps69 = dbcon.prepareStatement(sql);
                stmt = ps69;
                ps69.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps69.executeQuery();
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
                        boredetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
        public Boolean getBoreControllerIntraDayHistoryJSON(PrintWriter out, String deviceID, String req, String selectedDate, String fromDate, String toDate)
        {
                try
		{
                JSONArray boreControllerDailyHistory = new JSONArray();       
                stmt = dbcon.createStatement();
        	String sql;
                String selector;

                boolean isRange = "Range".equalsIgnoreCase(req);

                if (isRange)
                {
                        // 10 minute averages for every day from fromDate to toDate ("yyyy-MM-dd"),
                        // both days included in full. Each row carries its date and its time.
                        sql = "SELECT";
                        sql += " DATE_FORMAT(FROM_UNIXTIME(FLOOR(UNIX_TIMESTAMP(deviceStatusDate) / 600) * 600), '%Y-%m-%d') AS dayStamp,";
                        sql += " DATE_FORMAT(FROM_UNIXTIME(FLOOR(UNIX_TIMESTAMP(deviceStatusDate) / 600) * 600), '%H:%i:%s') AS timeStamp,";
                        sql += " ROUND(AVG(boreCurrent), 2) AS avg_boreCurrent,";
                        sql += " CASE";
                        sql += " WHEN SUM(boreState = 'RUNNING') > 0 THEN 'RUNNING'"; // the state the bore reported; idle power is not 0 W
                        sql += " ELSE 'STOPPED'";
                        sql += " END AS boreState";
                        sql += " FROM XCIS_CENTRAL.bore_history";
                        sql += " WHERE deviceID = ?";
                        sql += " AND deviceStatusDate >= ?";
                        sql += " AND deviceStatusDate < ? + INTERVAL 1 DAY";
                        sql += " GROUP BY dayStamp, timeStamp";
                        sql += " ORDER BY dayStamp, timeStamp;";
                }
                else
                {
                        sql = "SELECT ";
                        sql += " DATE_FORMAT(FROM_UNIXTIME(FLOOR(UNIX_TIMESTAMP(deviceStatusDate) / 600) * 600), '%H:%i:%s') AS timeStamp,";
                        sql += " ROUND(AVG(boreCurrent), 2) AS avg_boreCurrent,";
                        sql += " CASE";
                        sql += " WHEN SUM(boreState = 'RUNNING') > 0 THEN 'RUNNING'"; // the state the bore reported; idle power is not 0 W
                        sql += " ELSE 'STOPPED'";
                        sql += " END AS boreState";
                        sql += " FROM XCIS_CENTRAL.bore_history";
                        sql += " WHERE date(deviceStatusDate) = ?";
                        sql += " AND deviceID = ?";
                        sql += " GROUP BY timeStamp";
                        sql += " ORDER BY timeStamp;";
                }

                
                //sql = "SELECT DATE_FORMAT(deviceStatusDate, '%H:%i:00') as minute,";
                //sql += " AVG(boreCurrent) AS avg_boreCurrent, boreState ";
                //sql += " FROM bore_history WHERE date(deviceStatusDate) = '" + selectedDate + "'";                                                                                                                                                                                                                          
                //sql += " AND deviceID = '" + deviceID + "'";
                //sql += " GROUP BY minute";
                //sql += " ORDER BY minute";
                //sql += " limit 100";
        
            
                System.out.println(sql);
                
                PreparedStatement ps70 = dbcon.prepareStatement(sql);
                stmt = ps70;
                if (isRange)
                {
                        ps70.setString(1, deviceID);
                        ps70.setDate(2, java.sql.Date.valueOf(fromDate));
                        ps70.setDate(3, java.sql.Date.valueOf(toDate));
                }
                else
                {
                        ps70.setString(1, String.valueOf((Object) selectedDate));
                        ps70.setString(2, String.valueOf((Object) deviceID));
                }
                ResultSet rs = ps70.executeQuery();
                while(rs.next())
                {
        
                        String boreState = rs.getString("boreState");
                        String boreCurrent = rs.getString("avg_boreCurrent");
                        String timeStamp = rs.getString("timeStamp");
                        JSONObject boreControllerHistory = new JSONObject();

                        boreControllerHistory.put("boreState",boreState);
                        boreControllerHistory.put("boreCurrent",boreCurrent);
                        boreControllerHistory.put("timeStamp",timeStamp);
                        if (isRange)
                        {
                                // A range spans many days, so each entry also carries its date.
                                String date = rs.getString("dayStamp");
                                boreControllerHistory.put("date",date);
                                boreControllerHistory.put("dateTime",date + " " + timeStamp);
                        }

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
                        String loraID = obj.optString("loraID", ""); // only echoed back: a save never changes loraID, adopting sets it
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
                        if ("Active".equals(deviceStatus) && !hasLoraID(deviceID)) deviceStatus = "Inactive"; // not adopted yet
                        String totalVolume = String.valueOf(obj.getInt("totalVolume"));
                        String totalDepth = String.valueOf(obj.getFloat("totalDepth"));
                        String reserveDepth = String.valueOf(obj.getFloat("reserveDepth"));       
			String deviceSensorGap = String.valueOf(obj.getFloat("deviceSensorGap"));
                        stmt = dbcon.createStatement(); 
                        String sql;
                        sql = "update device set deviceName=?,deviceStatus=?,deviceIP=?,";
                        sql += " deviceLAT=?,deviceLONG=?,totalVolume=?,totalDepth=?,reserveDepth=?,deviceSensorGap=?   where deviceID=?";
                        System.out.println(sql);
                        int result = -1;
                        PreparedStatement ps71 = dbcon.prepareStatement(sql);
                        stmt = ps71;
                        ps71.setString(1, String.valueOf((Object) deviceName));
                        ps71.setString(2, String.valueOf((Object) deviceStatus));
                        ps71.setString(3, String.valueOf((Object) deviceIP));
                        ps71.setString(4, String.valueOf((Object) deviceLAT));
                        ps71.setString(5, String.valueOf((Object) deviceLONG));
                        ps71.setString(6, String.valueOf((Object) totalVolume));
                        ps71.setString(7, String.valueOf((Object) totalDepth));
                        ps71.setString(8, String.valueOf((Object) reserveDepth));
                        ps71.setString(9, String.valueOf((Object) deviceSensorGap));
                        ps71.setString(10, String.valueOf((Object) deviceID));
                        result = ps71.executeUpdate();
                        int sensorInterval = saveSensorInterval(deviceID, obj);
                        // Should read back the update to confirm success
                                JSONObject tankdetails = new JSONObject();
                                tankdetails.put("sensorInterval", sensorInterval);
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
        // This gateway's LoRa (mesh) address, sysconfig.gatewayLoraID: NULL means the original 148.
        // xmesh uses it as its radio address and sends it when adopting; an adopted node keeps it and
        // ignores any other address, so changing it cuts off every adopted node (they must be defaulted
        // and adopted again). xmesh restarts by itself within a cycle to use a new value.
        static final int LEGACY_GATEWAY_LORAID = 148;
        static boolean validGatewayLoraID(int id)
        {
                return id == LEGACY_GATEWAY_LORAID || (id >= 201 && id <= 253);
        }
        private int gatewayLoraID() throws SQLException
        {
                try (Statement st = dbcon.createStatement();
                     ResultSet rs = st.executeQuery("SELECT gatewayLoraID FROM sysconfig LIMIT 1"))
                {
                        if (rs.next())
                        {
                                int id = rs.getInt(1);
                                if (!rs.wasNull() && validGatewayLoraID(id)) return id;
                        }
                }
                return LEGACY_GATEWAY_LORAID;
        }
        /** Nodes that have been given a loraID (adopted), which a gateway address change cuts off. */
        private int adoptedNodeCount() throws SQLException
        {
                try (Statement st = dbcon.createStatement();
                     ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM device WHERE loraID IS NOT NULL AND loraID <> '' AND loraID <> '0'"))
                {
                        return rs.next() ? rs.getInt(1) : 0;
                }
        }
	public Boolean getSysConfigSettingsJSON(PrintWriter out, String req)
        {
                try
                {
                JSONArray sysConfigData = new JSONArray();
                stmt = dbcon.createStatement();
                String sql;

                sql = "SELECT propertyName,propertyTown,propertyOwner,softwareVersion,networkAddress,routerAddress,propertyLAT,propertyLONG,networkAddressWifi,wiredIP,wifiIP,systemMode,lastHeardTime,propertyAltitude from sysconfig";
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
                        sysConfigdetails.put("propertyAltitude",SeaLevel.json(SeaLevel.column(rs, "propertyAltitude")));
                        sysConfigdetails.put("gatewayLoraID",gatewayLoraID());
                        sysConfigdetails.put("adoptedNodes",adoptedNodeCount());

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
                        // Farm altitude (metres, blank = not set). Older app builds don't send it,
                        // and then it is left as it is.
                        boolean altitudeSent = obj.has("propertyAltitude");
                        Integer propertyAltitude = null;
                        if (altitudeSent)
                        {
                                try
                                {
                                        propertyAltitude = SeaLevel.parseAltitude(obj.optString("propertyAltitude", ""));
                                }
                                catch (IllegalArgumentException bad)
                                {
                                        JSONObject refused = new JSONObject();
                                        refused.put("responseStatus", "badAltitude");
                                        JSONObject config = new JSONObject();
                                        config.put("sysConfigData", new JSONArray().put(refused));
                                        out.print(config.toString());
                                        return true;
                                }
                        }
                        // Gateway LoRa address: only changed when sent and different. With adopted nodes
                        // the app must have shown the warning and sent confirmGatewayChange=true.
                        int currentGatewayLoraID = gatewayLoraID();
                        Integer newGatewayLoraID = null;
                        String gwText = obj.has("gatewayLoraID") ? obj.optString("gatewayLoraID", "").trim() : "";
                        if (!gwText.isEmpty() && !gwText.equalsIgnoreCase("null"))
                        {
                                String refusal = null;
                                int gw = -1;
                                try { gw = Integer.parseInt(gwText); } catch (NumberFormatException e) { refusal = "badGatewayLoraID"; }
                                if (refusal == null && !validGatewayLoraID(gw)) refusal = "badGatewayLoraID";
                                if (refusal == null && gw != currentGatewayLoraID)
                                {
                                        int adopted = adoptedNodeCount();
                                        if (adopted > 0 && !obj.optBoolean("confirmGatewayChange", false))
                                                refusal = "confirmGatewayChange";
                                        if (refusal == null)
                                        {
                                                try (PreparedStatement inUse = dbcon.prepareStatement(
                                                        "SELECT COUNT(*) FROM device WHERE CAST(loraID AS UNSIGNED) = ?"))
                                                {
                                                        inUse.setInt(1, gw);
                                                        try (ResultSet r = inUse.executeQuery())
                                                        {
                                                                if (r.next() && r.getInt(1) > 0) refusal = "gatewayLoraIDInUse";
                                                        }
                                                }
                                        }
                                        if (refusal == null) newGatewayLoraID = gw;
                                }
                                if (refusal != null)
                                {
                                        JSONObject refused = new JSONObject();
                                        refused.put("responseStatus", refusal);
                                        refused.put("gatewayLoraID", currentGatewayLoraID);
                                        refused.put("adoptedNodes", adoptedNodeCount());
                                        JSONObject config = new JSONObject();
                                        config.put("sysConfigData", new JSONArray().put(refused));
                                        out.print(config.toString());
                                        return true;
                                }
                        }
			
                        PreparedStatement psSys = dbcon.prepareStatement(
                                "update sysconfig set propertyName=?,propertyTown=?,propertyOwner=?,softwareVersion=?, networkAddress=?,routerAddress=?"
                                + ",propertyLAT=?,propertyLONG=?,networkAddressWifi=?,wiredIP=?,systemMode=?,lastHeardTime=?"
                                + (altitudeSent ? ",propertyAltitude=?" : "")
                                + (newGatewayLoraID != null ? ",gatewayLoraID=?" : ""));
                        stmt = psSys;
                        String[] sysValues = { propertyName, propertyTown, propertyOwner, softwareVersion, networkAddress, routerAddress,
                                propertyLAT, propertyLONG, networkAddressWifi, wiredIP, systemMode, lastHeardTime };
                        for (int i = 0; i < sysValues.length; i++)
                        {
                                psSys.setString(i + 1, String.valueOf((Object) sysValues[i]));
                        }
                        if (altitudeSent)
                        {
                                if (propertyAltitude == null) psSys.setNull(sysValues.length + 1, java.sql.Types.INTEGER);
                                else psSys.setInt(sysValues.length + 1, propertyAltitude);
                        }
                        if (newGatewayLoraID != null)
                        {
                                // 148 is stored as NULL, the same as a gateway that never had one set.
                                int pos = sysValues.length + (altitudeSent ? 2 : 1);
                                if (newGatewayLoraID == LEGACY_GATEWAY_LORAID) psSys.setNull(pos, java.sql.Types.INTEGER);
                                else psSys.setInt(pos, newGatewayLoraID);
                        }
                        int result = -1;
                        result = psSys.executeUpdate();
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
                        if (altitudeSent) sysConfigdetails.put("propertyAltitude",SeaLevel.json(propertyAltitude));
                        sysConfigdetails.put("gatewayLoraID", newGatewayLoraID != null ? newGatewayLoraID : currentGatewayLoraID);
                        if (newGatewayLoraID != null)
                        {
                                System.out.println("Gateway LoRa address changed from " + currentGatewayLoraID + " to " + newGatewayLoraID
                                        + "; xmesh restarts to use it");
                        }
                        sysConfigdetails.put("responseStatus","success");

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
        
                sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume,deviceSensorGap, deviceStatusDate,deviceStatus,sensorInterval from device where deviceID=?";
               // System.out.println(sql);
                PreparedStatement ps72 = dbcon.prepareStatement(sql);
                stmt = ps72;
                ps72.setString(1, String.valueOf((Object) deviceID));
                ResultSet rs = ps72.executeQuery();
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
                        tankdetails.put("deviceLevel",noDataText(deviceLevel));
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",noDataText(availDepth));
                        tankdetails.put("availVolume",noDataText(availVolume));
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",noDataText(reserveVolume));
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
                        tankdetails.put("sensorInterval",rs.getInt("sensorInterval"));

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
                sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID,deviceStatus,deviceSensorGap from device where deviceType = 'Tank'";
		sql+= " and deviceStatus = ?";
		System.out.println(sql);
                PreparedStatement ps73 = dbcon.prepareStatement(sql);
                stmt = ps73;
                ps73.setString(1, String.valueOf((Object) state));
                ResultSet rs = ps73.executeQuery();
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
                        tankdetails.put("deviceLevel",noDataText(deviceLevel));
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",noDataText(availDepth));
                        tankdetails.put("availVolume",noDataText(availVolume));
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",noDataText(reserveVolume));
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
                        tankdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
           	sql = "SELECT deviceID,deviceName, deviceLevel, deviceMode,deviceType,deviceIP,loraID,deviceLAT,deviceLONG,deviceIP,loraID,deviceLAT,deviceLONG, availDepth,availVolume,reserveDepth,reserveVolume,totalDepth, totalVolume, deviceStatusDate,deviceComm,deviceBattery,solarVoltage,deviceVersion,deviceUID,deviceStatus,deviceSensorGap from device where deviceType = 'Tank'";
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
                        tankdetails.put("deviceLevel",noDataText(deviceLevel));
                        tankdetails.put("deviceMode",deviceMode);
                        tankdetails.put("availDepth",noDataText(availDepth));
                        tankdetails.put("availVolume",noDataText(availVolume));
                        tankdetails.put("reserveDepth",reserveDepth);
                        tankdetails.put("reserveVolume",noDataText(reserveVolume));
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
                        tankdetails.put("solarVoltage",solarText(rs.getString("solarVoltage")));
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
				DecimalFormat decimalFormat = new DecimalFormat("#.00");
				//String rainMMPerHour_string = Float.toString(rainMMPerHour);
				String rainMMPerHour_string = inchesToMM(rainInchesPerHour);

                                String rainTotalInches = rs.getString("rainTotalInches");
				//String rainTotalMM_string = Float.toString(rainTotalMM);
				String rainTotalMM_string = inchesToMM(rainTotalInches);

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

