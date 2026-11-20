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

enum WeatherData {
    TEMPERATURE, HUMIDITY, PRESSURE,WINDSPEED, TEMPERATURE_MAX, HUMIDITY_MAX, PRESSURE_MAX,TEMPERATURE_MIN, HUMIDITY_MIN, PRESSURE_MIN, WINDDIRECTION, RAINTOTAL, RAIN
}

public class ChartView
{
	String loginUser;
	String loginPassword;
	String loginUrl;
	Connection dbcon;
	Statement stmt = null;
	ArrayList<String> tankList = new ArrayList<String>();
	ArrayList<String> boreList = new ArrayList<String>();
	ArrayList<String> troughList = new ArrayList<String>();
	public ChartView()
	{
		loginUser = "jsharp";
		loginPassword = "cicero";
		loginUrl = "jdbc:mysql://localhost:3306/XCIS_CENTRAL";
		try
		{
                	//System.out.println("Connecting to database...");
			dbcon = Db.connect();
			getTanks();
			getBores();
			getTroughs();
		}
		catch(Exception e)
        	{
                	//Handle errors for Class.forName
                	e.printStackTrace();
        	}	
	}
	public void displayChartMenu(PrintWriter out,String action, String menuAction, String deviceName, String deviceID)
	{
		//System.out.println("displayAdminMenu");
                try
                {
                        //System.out.println("action:" + action);
                        out.println("<div id=\"selected\" style=\"position:fixed;top:103px;left:5px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:16px;\">");
                        out.println("<b>&nbsp&nbspRosedale History Menu</b></div>");
                        if (menuAction.equals("tankMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyle\">Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbsp Tank History Menu</b></div>");
								getTankCharts(out,action);
                        }
                        else if (menuAction.equals("boreMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\">Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbspBore History Menu</b></div>");
								getBoreCharts(out,action);
                        }
						else if (menuAction.equals("boreLogMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\">Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbspBore Run Log Menu</b></div>");
                                getBoreLogCharts(out,action, deviceName);
                        }
						else if (menuAction.equals("weatherRecMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=weatherRecMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" enabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbspWeather Records Menu</b></div>");
                                getWeatherRecords(out,action,deviceName);
                        }
						else if (menuAction.equals("rainRecMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=weatherRecMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" enabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbspRain Records Menu</b></div>");
                                getRainRecords(out,action,deviceName);
						}
						else if (menuAction.equals("troughMenu"))
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\" disabled>Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=weatherRecMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\" disabled>Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\" enabled>Trough History</button></a>");
                                out.println("<div id=\"selected\" style=\"position:fixed;top:153px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightgrey;color:black;font-size:14px;\">");
                                out.println("<b>&nbsp&nbspTrough History Menu</b></div>");
                                getTroughCharts(out,action);
						}
                        else
                        {
                                out.println("<a href=\"xcishistory?menuAction=tankMenu\" style=\"top:125px;left:8px;position:fixed;\"><button class=\"buttonStyle\">Tank History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreMenu\" style=\"top:125px;left:120px;position:fixed;\"><button class=\"buttonStyle\">Bore History</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=boreLogMenu\" style=\"top:125px;left:236px;position:fixed;\"><button class=\"buttonStyle\">Bore Logs</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=weatherRecMenu\" style=\"top:125px;left:352px;position:fixed;\"><button class=\"buttonStyleWide\">Weather Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=rainRecMenu\" style=\"top:125px;left:495px;position:fixed;\"><button class=\"buttonStyleWide\">Rain Records</button></a>");
                                out.println("<a href=\"xcishistory?menuAction=troughMenu\" style=\"top:125px;left:638px;position:fixed;\"><button class=\"buttonStyleWide\">Trough History</button></a>");
                        }
                        out.println("</div>");
                        return;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                }
	}
	public void listTanks()
	{
		//System.out.println("Display Tanks");	
		//System.out.println("\t" + tankList);

	}
	public void displayBores()
	{
		//System.out.println("Display Bores");	
		//System.out.println("\t" + boreList);

	}
	public String getDeviceName(String id)
	{
		//System.out.println("Retrieving tank name");
		String deviceName = "NOTFOUND";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceName from device where deviceID = '" + id + "\'";
                        ResultSet rs = stmt.executeQuery(sql);
                        //tankList.clear();
                        while(rs.next())
                        {
                                deviceName = rs.getString("deviceName");
                                //System.out.println("Tank:" + deviceName);
                        }
                        rs.close();
                        stmt.close();
                        return deviceName;
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return deviceName;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return deviceName;
                }
	}
	public String getDeviceID(String deviceName)
        {
                String deviceID = "NOTFOUND";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID from device where deviceName = '" + deviceName + "\'";
                        ResultSet rs = stmt.executeQuery(sql);
                        //tankList.clear();
                        while(rs.next())
                        {
                                deviceID = rs.getString("deviceID");
                                //System.out.println("Tank:" + deviceName);
                        }
                        rs.close();
                        stmt.close();
                        return deviceID;
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return deviceID;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return deviceID;
                }
        }
	public Boolean getTanks()
	{
		//System.out.println("Retrieving tanks");
		try
		{
			stmt = dbcon.createStatement();
                	String sql;
               		sql = "SELECT deviceID,deviceName from device where deviceType = 'Tank'";
                	ResultSet rs = stmt.executeQuery(sql);	
			//tankList.clear();
			while(rs.next())
                	{
                		String deviceName = rs.getString("deviceName");
                		String deviceID = rs.getString("deviceID");
				//System.out.println("Tank:" + deviceID);
				tankList.add(deviceID);
			}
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
	public Boolean getBores()
        {
                //System.out.println("Retrieving bores");
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,deviceName from device where deviceType = 'Bore'";
                        ResultSet rs = stmt.executeQuery(sql);
                        //tankList.clear();
                        while(rs.next())
                        {
                                String deviceName = rs.getString("deviceName");
                                String deviceID = rs.getString("deviceID");
                                //System.out.println("Tank:" + deviceID);
                                boreList.add(deviceID);
                        }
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
        public Boolean getTroughs()
		{
		//System.out.println("Retrieving tanks");
		try
		{
			stmt = dbcon.createStatement();
            String sql;
            sql = "SELECT deviceID,deviceName from device where deviceType = 'Trough'";
            ResultSet rs = stmt.executeQuery(sql);	
			//tankList.clear();
			while(rs.next())
            {
                String deviceName = rs.getString("deviceName");
                String deviceID = rs.getString("deviceID");
				//System.out.println("Tank:" + deviceID);
				troughList.add(deviceID);
			}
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
	public Boolean getTankCharts(PrintWriter out, String action)
	{
		try
		{
			//System.out.println("getTankCharts-action:" + action);
			listTanks();
			out.println("<a href=\"xcishistory?action=disp0&menuAction=tankMenu\" style=\"top:180px;left:120px;position:fixed;\"><button class=\"buttonStyle\">24 Hours</button></a>");
			out.println("<a href=\"xcishistory?action=disp7&menuAction=tankMenu\" style=\"top:180px;left:230px;position:fixed;\"><button class=\"buttonStyle\">7 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp30&menuAction=tankMenu\" style=\"top:180px;left:340px;position:fixed;\"><button class=\"buttonStyle\">30 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp60&menuAction=tankMenu\" style=\"top:180px;left:450px;position:fixed;\"><button class=\"buttonStyle\">60 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp90&menuAction=tankMenu\" style=\"top:180px;left:560px;position:fixed;\"><button class=\"buttonStyle\">90 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp180&menuAction=tankMenu\" style=\"top:180px;left:670px;position:fixed;\"><button class=\"buttonStyle\">180 Days</button></a>");
			out.println("<a href=\"xcishistory\" style=\"top:180px;left:780px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
            out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + getDays(action) + "</h3>");
			out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
			out.println("<script src=\"Chart.js\"></script>");
			if (action.equals("disp0"))
			{
				displayTodayTank(out);
			}
			else if (action.equals("disp7"))
			{
				displayDaysTank(out,7);
			}
			else if (action.equals("disp30"))
			{
				displayDaysTank(out,30);
			}
			else if (action.equals("disp60"))
			{
				displayDaysTank(out,60);
			}
			else if (action.equals("disp90"))
			{
				displayDaysTank(out,90);
			}
			else if (action.equals("disp180"))
			{
				displayDaysTank(out,180);
			}
			else
			{
				displayTodayTank(out);
            }
			return true;
		}
        	catch(Exception e)
        	{
                	//Handle errors for Class.forName
                	e.printStackTrace();
			return false;
        	}
	}
	public Boolean getTroughCharts(PrintWriter out, String action)
	{
		try
		{
			//System.out.println("getTankCharts-action:" + action);
			listTanks();
			out.println("<a href=\"xcishistory?action=disp0&menuAction=troughMenu\" style=\"top:180px;left:120px;position:fixed;\"><button class=\"buttonStyle\">24 Hours</button></a>");
			out.println("<a href=\"xcishistory?action=disp7&menuAction=troughMenu\" style=\"top:180px;left:230px;position:fixed;\"><button class=\"buttonStyle\">7 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp30&menuAction=troughMenu\" style=\"top:180px;left:340px;position:fixed;\"><button class=\"buttonStyle\">30 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp60&menuAction=troughMenu\" style=\"top:180px;left:450px;position:fixed;\"><button class=\"buttonStyle\">60 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp90&menuAction=troughMenu\" style=\"top:180px;left:560px;position:fixed;\"><button class=\"buttonStyle\">90 Days</button></a>");
			out.println("<a href=\"xcishistory?action=disp180&menuAction=troughMenu\" style=\"top:180px;left:670px;position:fixed;\"><button class=\"buttonStyle\">180 Days</button></a>");
			out.println("<a href=\"xcishistory\" style=\"top:180px;left:780px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
            out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + getDays(action) + "</h3>");
			out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
			out.println("<script src=\"Chart.js\"></script>");
			if (action.equals("disp0"))
			{
				displayTodayTrough(out);
			}
			else if (action.equals("disp7"))
			{
				displayDaysTrough(out,7);
			}
			else if (action.equals("disp30"))
			{
				displayDaysTrough(out,30);
			}
			else if (action.equals("disp60"))
			{
				displayDaysTrough(out,60);
			}
			else if (action.equals("disp90"))
			{
				displayDaysTrough(out,90);
			}
			else if (action.equals("disp180"))
			{
				displayDaysTrough(out,180);
			}
			else
			{
				displayTodayTrough(out);
            }
			return true;
		}
        catch(Exception e)
        {
                	//Handle errors for Class.forName
            e.printStackTrace();
			return false;
        }
	}
	public String getDays(String action)
	{
		if (action.equals("disp0"))
        {
			return "24 Hours View";
		}
        else if (action.equals("disp7"))
        { 
			return "7 Days View";
		} 
        else if (action.equals("disp30"))
        { 
			return "30 Days View";
		} 
		else if (action.equals("disp60"))
		{
			return "60 Days View";
		}
		else if (action.equals("disp90"))
		{
			return "90 Days View";
		}
		else if (action.equals("disp180"))
		{
			return "180 Days View";
		}
                else
		{
			return "24 Hours View";
		}
	}
	public Boolean getRainRecords(PrintWriter out, String action, String deviceName)
        {
                //System.out.println("getRainRecords-action:" + action);
                try
                {
                        out.println("<form action=\"xcishistory?menuAction=rainRecMenu\" method=\"post\">");
                        out.println("<select name=\"deviceName\" style=\"font-size:14px;top:185px;left:120px;position:fixed;\">");
                        listWeatherStns(out);
                        out.println("<option selected=\"selected\">" + deviceName + "</option>");
                        out.println("</select>");
                        out.println("<select name=\"action\" style=\"font-size:14px;top:185px;left:280px;position:fixed;\">");
                        out.println("<option value=\"dispWeatherStn0\">24 hours</option>");
                        out.println("<option value=\"dispWeatherStn7\">7 days</option>");
                        out.println("<option value=\"dispWeatherStn30\">30 days</option>");
                        out.println("<option value=\"dispWeatherStn60\">60 days</option>");
                        out.println("<option value=\"dispWeatherStn90\">90 days</option>");
                        out.println("<option value=\"dispWeatherStn180\">180 days</option>");
                        String actionValue = "";
                        String days = "";
			 if (action.equals("dispWeatherStn0"))
                        {
                                actionValue = "24 Hours";
                                days = "1";
                        }
                        else if (action.equals("dispWeatherStn7"))
                        {
                                actionValue = "7 Days";
                                days = "7";
                        }
                        else if (action.equals("dispWeatherStn30"))
                        {
                                actionValue = "30 Days";
                                days = "30";
                        }
                        else if (action.equals("dispWeatherStn60"))
                        {
                                actionValue = "60 Days";
                                days = "60";
                        }
                        else if (action.equals("dispWeatherStn90"))
                        {
                                actionValue = "90 Days";
                                days = "90";
                        }
                        else if (action.equals("dispWeatherStn180"))
                        {
                                actionValue = "180 Days";
                                days = "180";
			}
                        out.println("<option selected=\"selected\">" + actionValue + "</option>");
                        out.println("</select>");
                        out.println("<input type=\"submit\" class=\"buttonStyle\" style=\"top:182px;left:380px;position:fixed;\" value=\"Search\"/>");
                        out.println("</form>");
                        out.println("<a href=\"xcishistory\" style=\"top:182px;left:500px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
                        if (!actionValue.equals(""))
                        {
                                out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + actionValue + " View</h3>");
                        }
                        else
                        {
                                out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">Select View</h3>");
                        }
                        out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
                        if (!deviceName.equals(""))
                        {
                                displayRainRecords(out,deviceName,action,days);
                        }
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;
        }
	public Boolean displayRainRecords(PrintWriter out, String deviceName, String action, String days)
        {
               	//System.out.println("displayRainRecords:" + action + " days: " + days);
                try
                {
                        out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
			if (days != "1")
			{
                        	out.println("<a href=\"xcisfiledownload?days=" + days + "&dataType=rain&deviceID=" + getDeviceID(deviceName) + " \"><button class=\"buttonStyleWide\">Download Data</button></a>");
			}
                        out.println("<table>");
                        out.println("<tr>");
                        out.println("<td>");
                        displayRainHistoryRecords(out,deviceName,days);
                        out.println("</td>");
                        out.println("</tr>");
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;
        }
	public Boolean getWeatherRecords(PrintWriter out, String action, String deviceName)
	{
               	//System.out.println("getWeatherRecords-action:" + action);
		try
                {
                        out.println("<form action=\"xcishistory?menuAction=weatherRecMenu\" method=\"post\">");
                        out.println("<select name=\"deviceName\" style=\"font-size:14px;top:185px;left:120px;position:fixed;\">");
                        listWeatherStns(out);
                        out.println("<option selected=\"selected\">" + deviceName + "</option>");
                        out.println("</select>");
                        out.println("<select name=\"action\" style=\"font-size:14px;top:185px;left:280px;position:fixed;\">");
                        out.println("<option value=\"dispWeatherStn0\">24 hours</option>");
                        out.println("<option value=\"dispWeatherStn7\">7 days</option>");
                        out.println("<option value=\"dispWeatherStn30\">30 days</option>");
                        out.println("<option value=\"dispWeatherStn60\">60 days</option>");
                        out.println("<option value=\"dispWeatherStn90\">90 days</option>");
                        out.println("<option value=\"dispWeatherStn180\">180 days</option>");
                        String actionValue = "";
                        String days = "";
                        if (action.equals("dispWeatherStn0"))
                        {
                                actionValue = "24 Hours";
                                days = "1";
                        }
                        else if (action.equals("dispWeatherStn7"))
                        {
                                actionValue = "7 Days";
                                days = "7";
                        }
                        else if (action.equals("dispWeatherStn30"))
                        {
                                actionValue = "30 Days";
                                days = "30";
                        }
                        else if (action.equals("dispWeatherStn60"))
                        {
                                actionValue = "60 Days";
                                days = "60";
                        }
                        else if (action.equals("dispWeatherStn90"))
                        {
                                actionValue = "90 Days";
                                days = "90";
                        }
                        else if (action.equals("dispWeatherStn180"))
                        {
                                actionValue = "180 Days";
                                days = "180";
                        }
			out.println("<option selected=\"selected\">" + actionValue + "</option>");
                        out.println("</select>");
                        out.println("<input type=\"submit\" class=\"buttonStyle\" style=\"top:182px;left:380px;position:fixed;\" value=\"Search\"/>");
                        out.println("</form>");
                        out.println("<a href=\"xcishistory\" style=\"top:182px;left:500px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
			if (!actionValue.equals(""))
			{
                        	out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + actionValue + " View</h3>");
			}
			else
			{
				out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">Select View</h3>");
			}
                        out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
                        if (!deviceName.equals(""))
                        {
                                displayWeatherRecords(out,deviceName,action,days);
                        }
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
		return true;
	}
	public Boolean displayWeatherRecords(PrintWriter out, String deviceName, String action, String days)
	{
               //System.out.println("displayWeatherRecords:" + action + " days: " + days);
		try
                {
                        out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
			out.println("<a href=\"xcisfiledownload?days=" + days + "&dataType=weather&deviceID=" + getDeviceID(deviceName) + " \"><button class=\"buttonStyleWide\">Download Data</button></a>");
                        out.println("<table>");
                        out.println("<tr>");
                        out.println("<td>");
                        displayTemperatureRecords(out,deviceName,days);
                        out.println("</td>");
                        out.println("</tr>");
			out.println("<tr>");
                        out.println("<td>");
                        displayHumidityRecords(out,deviceName,days);
                        out.println("</td>");
                        out.println("</tr>");
			out.println("<tr>");
                        out.println("<td>");
                        displayPressureRecords(out,deviceName,days);
                        out.println("</td>");
                        out.println("</tr>");
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
		return true;
	}
	public Boolean displayPressureRecords(PrintWriter out,String deviceName, String days)
        {
                String chartName= "press";

                out.println("<canvas id=\"myChart" + chartName + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script type=\"text/javascript\">");
                out.println("Chart.defaults.global.defaultFontColor = 'black';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
		if (days.equals("1"))
                {
                	out.println("var s1 = {");
                	out.println("type: 'line',");
                	out.println("label: '" + deviceName + " Average Pressure (mb)',");
                	out.println("backgroundColor: \"blue\",");
                	out.println("borderColor: 'blue',");
                	out.println("borderWidth: 2,");
                	out.println("yAxisID: 'A',");
                	out.println("data: [");
                        out.println(generateAxisWstn(deviceName, WeatherData.PRESSURE));
                	out.println("]");
                	out.println("};");
			out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                	out.println("var chart = new Chart(ctx" + chartName + ", {");
                	out.println("type: 'bar',");
                	out.println("data: { datasets: [s1] },");
                	out.println("options: {");
                	out.println("scales: {");
                	out.println("yAxes: [");
                	out.println("{");
                	out.println("id: 'A',");
                	out.println("type: 'linear',");
                	out.println("position: 'left',");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                	out.println("labelString: \"Pressure (mb)\"");
                	out.println("},");
                	out.println("ticks: {max: 1200,min: 600,fontSize: 12},");
                	out.println("gridLines:");
                	out.println("{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}],");
                	out.println("xAxes: [{");
                	out.println("type: 'time',");
                        out.println("time:{unit: 'hour'},");
			out.println("scaleLabel:{");
                	out.println("display: true,");
                        out.println("labelString: \"Hour\",");
                	out.println("},");
                	out.println("gridLines:{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}]");
                	out.println("}");
                	out.println("}");
                	out.println("});");
                	out.println("</script>");
		}
		else
		{
			out.println("var s1 = {");
                	out.println("type: 'line',");
                	out.println("label: '" + deviceName + " Average Pressure (mb)',");
                	out.println("backgroundColor: \"blue\",");
                	out.println("borderColor: 'blue',");
                	out.println("borderWidth: 2,");
                	out.println("yAxisID: 'A',");
                	out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.PRESSURE));
			out.println("]");
                	out.println("};");
			out.println("var s2 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Pressure Max (mb)',");
                        out.println("backgroundColor: \"red\",");
                        //out.println("borderColor: 'red',");
                        //out.println("borderWidth: 1,");
			//out.println("borderDash: [10, 10],");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.PRESSURE_MAX));
                        out.println("]");
                        out.println("};");
			out.println("var s3 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Pressure Min (mb)',");
                        out.println("backgroundColor: \"green\",");
                        //out.println("borderColor: 'green',");
                        //out.println("borderWidth: 1,");
			//out.println("borderDash: [10, 10],");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.PRESSURE_MIN));
                        out.println("]");
                        out.println("};");
                	out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                	out.println("var chart = new Chart(ctx" + chartName + ", {");
                	out.println("type: 'bar',");
                	out.println("data: { datasets: [s1,s2,s3] },");
                	out.println("options: {");
                	out.println("scales: {");
                	out.println("yAxes: [");
                	out.println("{");
                	out.println("id: 'A',");
                	out.println("type: 'linear',");
                	out.println("position: 'left',");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                	out.println("labelString: \"Pressure (mb)\"");
                	out.println("},");
                	out.println("ticks: {max: 1200,min: 600,fontSize: 12},");
                	out.println("gridLines:");
                	out.println("{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}],");
                	out.println("xAxes: [{");
                	out.println("type: 'time',");
			out.println("time:{unit: 'day'},");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                        out.println("labelString: \"Day\",");
                	out.println("},");
                	out.println("gridLines:{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}]");
                	out.println("}");
                	out.println("}");
                	out.println("});");
                	out.println("</script>");
		}

                return true;
	}
	public Boolean displayHumidityRecords(PrintWriter out,String deviceName, String days)
	{
		String chartName= "hum";

                out.println("<canvas id=\"myChart" + chartName + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script type=\"text/javascript\">");
                out.println("Chart.defaults.global.defaultFontColor = 'black';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
		if (days.equals("1"))
		{
                	out.println("var s1 = {");
                	out.println("type: 'line',");
                	out.println("label: '" + deviceName + " Average Humidity (%)',");
                	out.println("backgroundColor: \"blue\",");
                	out.println("borderColor: 'blue',");
                	out.println("borderWidth: 2,");
                	out.println("yAxisID: 'A',");
                	out.println("data: [");
                        out.println(generateAxisWstn(deviceName, WeatherData.HUMIDITY));
                	out.println("]");
                	out.println("};");
		
			out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                	out.println("var chart = new Chart(ctx" + chartName + ", {");
                	out.println("type: 'bar',");
                	out.println("data: { datasets: [s1] },");
                	out.println("options: {");
                	out.println("scales: {");
                	out.println("yAxes: [");
                	out.println("{");
                	out.println("id: 'A',");
                	out.println("type: 'linear',");
                	out.println("position: 'left',");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                	out.println("labelString: \"Humidity (%)\"");
                	out.println("},");
                	out.println("ticks: {max: 100,min: 0,fontSize: 12},");
                	out.println("gridLines:");
                	out.println("{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}],");
                	out.println("xAxes: [{");
                	out.println("type: 'time',");
                        out.println("time:{unit: 'hour'},");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                        out.println("labelString: \"Hour\",");
                	out.println("},");
                	out.println("gridLines:{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}]");
                	out.println("}");
                	out.println("}");
                	out.println("});");
                	out.println("</script>");
		}
		else
		{	
			out.println("var s1 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Average Humidity (%)',");
                        out.println("backgroundColor: \"blue\",");
                        out.println("borderColor: 'blue',");
                        out.println("borderWidth: 2,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.HUMIDITY));
                        out.println("]");
                        out.println("};");
                        out.println("var s2 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Humidity Max (%)',");
                        out.println("backgroundColor: \"red\",");
                        //out.println("borderColor: 'red',");
                        //out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.HUMIDITY_MAX));
                        out.println("]");
                        out.println("};");
                        out.println("var s3 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Humidity Min (%)',");
                        out.println("backgroundColor: \"green\",");
                        //out.println("borderColor: 'green',");
                        //out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.HUMIDITY_MIN));
                        out.println("]");
                        out.println("};");
			out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                        out.println("var chart = new Chart(ctx" + chartName + ", {");
                        out.println("type: 'bar',");
                        out.println("data: { datasets: [s1,s2,s3] },");
                        out.println("options: {");
                        out.println("scales: {");
                        out.println("yAxes: [");
                        out.println("{");
                        out.println("id: 'A',");
                        out.println("type: 'linear',");
                        out.println("position: 'left',");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Humidity (mb)\"");
                        out.println("},");
                        out.println("ticks: {max: 100,min: 0,fontSize: 12},");
                        out.println("gridLines:");
                        out.println("{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}],");
                        out.println("xAxes: [{");
                        out.println("type: 'time',");
                        out.println("time:{unit: 'day'},");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Day\",");
                        out.println("},");
                        out.println("gridLines:{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}]");
                        out.println("}");
                        out.println("}");
                        out.println("});");
                        out.println("</script>");
		}
                return true;
	}
	public Boolean displayRainHistoryRecords(PrintWriter out,String deviceName, String days)
        {
                String chartName= "rain";
	
		String labelRainTotal = "";
		String labelRainTotalDays = "";
		String labelRain = "";
		String labelRainHourly = "";
		String rainFall24Hours = "";

		if (days.equals("1"))
		{
			labelRainHourly = generateAxisWstnRainHourly(deviceName,WeatherData.RAINTOTAL);
			if (labelRainHourly.equals(""))
			{
				out.println("NO RAIN IN THE PERIOD SELECTED");
                        	return false;
			}
			out.println("<h3 style=\"top:175px;left:800px;position:fixed;\">RAIN IN PAST 24 HOURS: " + getRainFall24Hours(deviceName) + " MM</h3>");
		}
		else
		{
                        labelRainTotalDays = generateAxisWstnRainDays(deviceName,days,WeatherData.RAINTOTAL);
                        labelRain = generateAxisWstnRainDays(deviceName,days,WeatherData.RAIN);
			if (labelRainTotalDays.equals(""))
			{
				out.println("NO RAIN IN THE PERIOD SELECTED");
                        	return false;
			}

		}
                out.println("<canvas id=\"myChart" + chartName + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script type=\"text/javascript\">");
                out.println("Chart.defaults.global.defaultFontColor = 'black';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.elements.line.tension = 0;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
                if (days.equals("1"))
                {
                        out.println("var s1 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Rain (mm)',");
                        out.println("backgroundColor: \"blue\",");
                        out.println("borderColor: 'blue',");
                        out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        //out.println(generateAxisWstnRain(deviceName,WeatherData.RAINTOTAL));
                        out.println(labelRainHourly);
                        out.println("]");
                        out.println("};");
			out.println("var s2 = {");
                        out.println("type: 'bar',");
                        out.println("label: '" + deviceName + " Rain Total Daily (mm)',");
                        out.println("backgroundColor: \"green\",");
                        out.println("borderColor: 'green',");
                        out.println("borderWidth: 2,");
                        out.println("data: [");
                        //out.println(generateAxisWstnRainDays(deviceName,days,WeatherData.RAIN));
                        out.println(labelRain);
                        out.println("]");
                        out.println("};");
			out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                        out.println("var chart = new Chart(ctx" + chartName + ", {");
                        out.println("type: 'bar',");
                        out.println("data: { datasets: [s1,s2] },");
                        out.println("options: {");
			//Disable line tension
            		out.println("line: {");
                	out.println("tension: 0,");
            		out.println("},");

                        out.println("scales: {");
                        out.println("yAxes: [");
                        out.println("{");
                        out.println("id: 'A',");
                        out.println("type: 'linear',");
                        out.println("position: 'left',");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Rain (mm)\"");
                        out.println("},");
                        out.println("ticks: {min: 0,fontSize: 12},");
                        out.println("gridLines:");
                        out.println("{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}],");
                        out.println("xAxes: [{");
			out.println("barPercentage :0.4,");
                        out.println("categoryPercentage : 0.4,");
                        out.println("type: 'time',");
                        out.println("time:{unit: 'hour'},");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Hour\",");
                        out.println("},");
                        out.println("gridLines:{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}]");
                        out.println("}");
                        out.println("}");
                        out.println("});");
                        out.println("</script>");
			}
                else
                {
                        out.println("var s1 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Rain Cumulative Total(mm)',");
                        out.println("backgroundColor: \"blue\",");
                        out.println("borderColor: 'blue',");
                        out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        //out.println(generateAxisWstnRainDays(deviceName,days,WeatherData.RAINTOTAL));
			out.println(labelRainTotalDays);
                        out.println("]");
                        out.println("};");
			out.println("var s2 = {");
                        out.println("type: 'bar',");
                        out.println("label: '" + deviceName + " Rain Total Daily (mm)',");
                        out.println("backgroundColor: \"green\",");
                        out.println("borderColor: 'green',");
                        out.println("borderWidth: 2,");
                        out.println("data: [");
                        //out.println(generateAxisWstnRainDays(deviceName,days,WeatherData.RAIN));
			out.println(labelRain);
                        out.println("]");
                        out.println("};");
                        out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                        out.println("var chart = new Chart(ctx" + chartName + ", {");
                        out.println("type: 'bar',");
                        out.println("data: { datasets: [s1, s2] },");
                        out.println("options: {");
			//Disable line tension
            		out.println("line: {");
                	out.println("tension: 0,");
            		out.println("},");

                        out.println("scales: {");
			out.println("yAxes: [");
                        out.println("{");
                        out.println("id: 'A',");
                        out.println("type: 'linear',");
                        out.println("position: 'left',");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Rain (mm)\"");
                        out.println("},");
                        out.println("ticks: {min: 0,fontSize: 12},");
                        out.println("gridLines:");
                        out.println("{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}],");
                        out.println("xAxes: [{");
			if (days.equals("60") || days.equals("90") || days.equals("180"))
			{
				out.println("barPercentage :5.0,");
				out.println("categoryPercentage : 5.0,");
			}
			else
			{
				out.println("barPercentage :0.4,");
				out.println("categoryPercentage : 0.4,");
			}
                        out.println("type: 'time',");
                        out.println("time:{unit: 'day'},");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Day\",");
                        out.println("},");
                        out.println("gridLines:{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}]");
                        out.println("}");
                        out.println("}");
                        out.println("});");
                        out.println("</script>");
                }
                return true;

        }
	public Boolean displayTemperatureRecords(PrintWriter out,String deviceName, String days)
	{
		String chartName= "temp";
		
		out.println("<canvas id=\"myChart" + chartName + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script type=\"text/javascript\">");
                out.println("Chart.defaults.global.defaultFontColor = 'black';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
                if (days.equals("1"))
		{
                	out.println("var s1 = {");
                	out.println("type: 'line',");
                	out.println("label: '" + deviceName + " Average Temperature (C)',");
                	out.println("backgroundColor: \"blue\",");
                	out.println("borderColor: 'blue',");
                	out.println("borderWidth: 2,");
                	out.println("yAxisID: 'A',");
			out.println("data: [");
                        out.println(generateAxisWstn(deviceName,WeatherData.TEMPERATURE));
                	out.println("]");
                	out.println("};");
		
			out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                	out.println("var chart = new Chart(ctx" + chartName + ", {");
                	out.println("type: 'bar',");
                	out.println("data: { datasets: [s1] },");
                	out.println("options: {");
                	out.println("scales: {");
                	out.println("yAxes: [");
                	out.println("{");
                	out.println("id: 'A',");
                	out.println("type: 'linear',");
                	out.println("position: 'left',");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                	out.println("labelString: \"Temperature (C)\"");
                	out.println("},");
                	out.println("ticks: {max: 50,min: -20,fontSize: 12},");
			out.println("gridLines:");
                	out.println("{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}],");
                	out.println("xAxes: [{");
                	out.println("type: 'time',");
                        out.println("time:{unit: 'hour'},");
                	out.println("scaleLabel:{");
                	out.println("display: true,");
                        out.println("labelString: \"Hour\",");
			out.println("},");
                	out.println("gridLines:{");
                	out.println("display:true,");
                	out.println("color: \"rgb(211,211,211)\"");
                	out.println("}");
                	out.println("}]");
                	out.println("}");
                	out.println("}");
                	out.println("});");
                	out.println("</script>");	
		}
		else
		{
			out.println("var s1 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Average Temperature (C)',");
                        out.println("backgroundColor: \"blue\",");
                        out.println("borderColor: 'blue',");
                        out.println("borderWidth: 2,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.TEMPERATURE));
                        out.println("]");
                        out.println("};");
                        out.println("var s2 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Temperature Max (C)',");
                        out.println("backgroundColor: \"red\",");
                        //out.println("borderColor: 'red',");
                        //out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.TEMPERATURE_MAX));
                        out.println("]");
                        out.println("};");
                        out.println("var s3 = {");
                        out.println("type: 'line',");
                        out.println("label: '" + deviceName + " Temperature Min (C)',");
                        out.println("backgroundColor: \"green\",");
                        //out.println("borderColor: 'green',");
                        //out.println("borderWidth: 1,");
                        out.println("yAxisID: 'A',");
                        out.println("data: [");
                        out.println(generateAxisWstnDays(deviceName,days,WeatherData.TEMPERATURE_MIN));
                        out.println("]");
                        out.println("};");
			 out.println("var ctx" + chartName + "= document.getElementById(\"myChart" + chartName + "\").getContext(\'2d\');");
                        out.println("var chart = new Chart(ctx" + chartName + ", {");
                        out.println("type: 'bar',");
                        out.println("data: { datasets: [s1,s2,s3] },");
                        out.println("options: {");
                        out.println("scales: {");
                        out.println("yAxes: [");
                        out.println("{");
                        out.println("id: 'A',");
                        out.println("type: 'linear',");
                        out.println("position: 'left',");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Temperature (C)\"");
                        out.println("},");
                        out.println("ticks: {max: 50,min: -20,fontSize: 12},");
                        out.println("gridLines:");
                        out.println("{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}],");
                        out.println("xAxes: [{");
                        out.println("type: 'time',");
                        out.println("time:{unit: 'day'},");
                        out.println("scaleLabel:{");
                        out.println("display: true,");
                        out.println("labelString: \"Day\",");
                        out.println("},");
                        out.println("gridLines:{");
                        out.println("display:true,");
                        out.println("color: \"rgb(211,211,211)\"");
                        out.println("}");
                        out.println("}]");
                        out.println("}");
                        out.println("}");
                        out.println("});");
                        out.println("</script>");
		}	
		return true;

	}
	public Boolean getBoreLogCharts(PrintWriter out, String action, String deviceName)
        {
                try
                {
                        //System.out.println("getBoreLogCharts-action:" + action);
			out.println("<form action=\"xcishistory?menuAction=boreLogMenu\" method=\"post\">");
			out.println("<select name=\"deviceName\" style=\"font-size:14px;top:185px;left:120px;position:fixed;\">");
                        listBores(out);
			out.println("<option selected=\"selected\">" + deviceName + "</option>");
                        out.println("</select>");
			out.println("<select name=\"action\" style=\"font-size:14px;top:185px;left:280px;position:fixed;\">");
			out.println("<option value=\"dispBoreLog0\">24 hours</option>");
			out.println("<option value=\"dispBoreLog7\">7 days</option>");
			out.println("<option value=\"dispBoreLog30\">30 days</option>");
			out.println("<option value=\"dispBoreLog60\">60 days</option>");
			out.println("<option value=\"dispBoreLog90\">90 days</option>");
			String actionValue = "24 Hours";
			String days = "1";
			if (action.equals("dispBoreLog0"))
			{
				actionValue = "24 Hours";
				days = "1";	
			}
			else if (action.equals("dispBoreLog7"))
                        {
                                actionValue = "7 Days";
				days = "7";
                        }
			else if (action.equals("dispBoreLog30"))
                        {
                                actionValue = "30 Days";
				days = "30";
                        }
			else if (action.equals("dispBoreLog60"))
                        {
                                actionValue = "60 Days";
				days = "60";
                        }
			else if (action.equals("dispBoreLog90"))
                        {
                                actionValue = "90 Days";
				days = "90";
                        }
			out.println("<option selected=\"selected\">" + actionValue + "</option>");
                        out.println("</select>");
			out.println("<input type=\"submit\" class=\"buttonStyle\" style=\"top:182px;left:380px;position:fixed;\" value=\"Search\"/>");
                        out.println("</form>");
                        out.println("<a href=\"xcishistory\" style=\"top:182px;left:500px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
                        out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + actionValue + " View</h3>");
                        out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
			if (!deviceName.equals(""))
			{
				displayBoreLogList(out,deviceName,action,days);	
			}
                        return true;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
        }
	public void displayBoreLogList(PrintWriter out,String deviceName, String action, String days)
	{
		try
		{
			//System.out.println("Display log for:" + deviceName + ":" + action);
			out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                	out.println("<tr>");
                	out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:100px;text-align:center;padding:2px;\">Device &nbspName</th>");
                	out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:120px;text-align:center;padding:2px;\">Bore &nbspState</th>");
                	out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:140px;text-align:center;padding:2px;\">Start Time&nbsp</th>");
                	out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:140px;text-align:center;padding:2px;\">Stop Time&nbsp</th>");
                	out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:80px;text-align:center;padding:2px;\">Run Duration(m)</th>");
                	out.println("</tr>");
                	stmt = dbcon.createStatement();
                	String sql;
                	sql = "SELECT deviceID, deviceName, boreState,lastRecordDate, recordDate,duration from bore_run_log where deviceName = '" + deviceName + "' and boreState = 'STOPPED'" ;
			if (days.equals("1"))
			{
				sql+=" and recordDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
			}
			else
			{
				sql+= " and recordDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and NOW()";
			}
                	sql += " order by recordDate desc";
                	//System.out.println("query:" + sql);
                	ResultSet rs = stmt.executeQuery(sql);
                	while(rs.next())
                	{
                		String deviceID = rs.getString("deviceID");
                		String boreState = rs.getString("boreState");
				// This is confusing, but need to reverse state as run duration is recorded with the stopped record
				if (boreState.equals("STOPPED"))
				{
					boreState = "BORE RUNNING";
				}
				if (boreState.equals("RUNNING"))
				{
					boreState = "BORE STOPPED";
				}
               			String lastRecordDate = rs.getString("lastRecordDate");
               			String recordDate = rs.getString("recordDate");
                        	String duration = rs.getString("duration");
                       		out.println("<td style=\"border:1px solid black;padding:5px;background-color:lightgrey;\"><b>" + deviceName + "</b></td>");
                        	out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + boreState + "</b></td>");
                        	out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + lastRecordDate + "</b></td>");
                        	out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + recordDate + "</b></td>");
                        	out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + duration + "</b></td>");
                        	out.println("</tr>");
                	}
                	out.println("</table>");
                	rs.close();
                	stmt.close();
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
		return;
	}
	public Boolean getBoreCharts(PrintWriter out, String action)
        {
                try
                {
                        //System.out.println("getBoreCharts-action:" + action);
                        displayBores();
                        out.println("<a href=\"xcishistory?action=disp0&menuAction=boreMenu\" style=\"top:180px;left:120px;position:fixed;\"><button class=\"buttonStyle\">24 Hours</button></a>");
                        out.println("<a href=\"xcishistory?action=disp7&menuAction=boreMenu\" style=\"top:180px;left:230px;position:fixed;\"><button class=\"buttonStyle\">7 Days</button></a>");
                        out.println("<a href=\"xcishistory?action=disp30&menuAction=boreMenu\" style=\"top:180px;left:340px;position:fixed;\"><button class=\"buttonStyle\">30 Days</button></a>");
                        out.println("<a href=\"xcishistory?action=disp60&menuAction=boreMenu\" style=\"top:180px;left:450px;position:fixed;\"><button class=\"buttonStyle\">60 Days</button></a>");
                        out.println("<a href=\"xcishistory?action=disp90&menuAction=boreMenu\" style=\"top:180px;left:560px;position:fixed;\"><button class=\"buttonStyle\">90 Days</button></a>");
                        out.println("<a href=\"xcishistory\" style=\"top:180px;left:670px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
                        out.println("<h3 style=\"top:170px;left:10px;position:fixed;\">" + getDays(action) + "</h3>");
                        out.println("<div id=\"content\" style=\"position:absolute;top:220px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
                        //out.println("<script src=\"Chart.js\"></script>");
                        if (action.equals("disp0"))
                        {
                                displayTodayBore(out);
                        }
                        else if (action.equals("disp7"))
                        {
                                displayDaysBore(out,7);
                        }
                        else if (action.equals("disp30"))
                        {
                                displayDaysBore(out,30);
                        }
                        else if (action.equals("disp60"))
                        {
                                displayDaysBore(out,60);
                        }
                        else if (action.equals("disp90"))
                        {
                                displayDaysBore(out,90);
                        }
                        else
                        {
                                displayTodayBore(out);
                        }
                        return true;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
        }
	public String generateYAxisDays(String tank, int days)
        {
		//System.out.println("generateYAxes for:" + tank + "," + days);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
			 sql = "SELECT deviceID,averageLevel,levelDate from tank_daily_history where deviceID = '" + tank + "' and levelDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += averageLevel + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
        public String generateYAxisDaysTrough(String trough, int days)
        {
		//System.out.println("generateYAxes for:" + trough + "," + days);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
						sql = "SELECT deviceID,averageLevel,levelDate from trough_daily_history where deviceID = '" + trough + "' and levelDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += averageLevel + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
	public String generateYAxisDaysBoreSet1(String bore, int days)
        {
                //System.out.println("generateYAxesBore for:" + bore + "," + days);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                         sql = "SELECT deviceID,boreCurrent,measureDate from bore_daily_history where deviceID = '" + bore + "' and measureDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String boreCurrent = rs.getString("boreCurrent");
                                String measureDate = rs.getString("measureDate");
                                //System.out.println("Bore:" + bore + "," + boreCurrent + "," + measureDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += boreCurrent + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
	public String generateYAxisDaysBoreSet2(String bore, int days)
        {
                //System.out.println("generateYAxesBore for:" + bore + "," + days);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                         sql = "SELECT deviceID,boreFlowRate,measureDate from bore_daily_history where deviceID = '" + bore + "' and measureDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String boreFlowRate = rs.getString("boreFlowRate");
                                String measureDate = rs.getString("measureDate");
                                //System.out.println("Bore:" + bore + "," + boreFlowRate + "," + measureDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += boreFlowRate + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }

	public String generateYAxis(String tank)
        {
                //System.out.println("generateAxes for:" + tank);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,averageLevel, levelDate from tank_hourly_history where deviceID = ? and levelDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps82 = dbcon.prepareStatement(sql);
                        stmt = ps82;
                        ps82.setString(1, String.valueOf((Object) tank));
                        ResultSet rs = ps82.executeQuery();
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
				// 50,100,80,70,100,50,40,70,100,80
                                data += averageLevel + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
        public String generateYAxisTrough(String trough)
        {
                //System.out.println("generateAxes for:" + trough);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,averageLevel, levelDate from trough_hourly_history where deviceID = ? and levelDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps83 = dbcon.prepareStatement(sql);
                        stmt = ps83;
                        ps83.setString(1, String.valueOf((Object) trough));
                        ResultSet rs = ps83.executeQuery();
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
				// 50,100,80,70,100,50,40,70,100,80
                                data += averageLevel + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
	public String generateYAxisBoreSet1(String bore)
        {
                //System.out.println("generateYAxesBore for:" + bore);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,boreCurrent, measureDate from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps84 = dbcon.prepareStatement(sql);
                        stmt = ps84;
                        ps84.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps84.executeQuery();
                        while(rs.next())
                        {
                                String boreCurrent = rs.getString("boreCurrent");
                                String measureDate = rs.getString("measureDate");
                                //System.out.println("Bore:" + bore + "," + boreCurrent + "," + measureDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += boreCurrent + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
	public String generateYAxisBoreSet2(String bore)
        {
                //System.out.println("generateYAxesBore for:" + bore);
                String data = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,boreFlowRate, measureDate from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps85 = dbcon.prepareStatement(sql);
                        stmt = ps85;
                        ps85.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps85.executeQuery();
                        while(rs.next())
                        {
                                String boreFlowRate = rs.getString("boreFlowRate");
                                String measureDate = rs.getString("measureDate");
                                //System.out.println("Bore:" + bore + "," + boreFlowRate + "," + measureDate);
                                // 50,100,80,70,100,50,40,70,100,80
                                data += boreFlowRate + ",";
                        }
                        rs.close();
                        stmt.close();
                        return data;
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
                        return "";
                }
        }
	public String generateXAxisDays(String tank,int days)
        {
                //System.out.println("generateXAxes for:" + tank + "," + days);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,averageLevel,levelDate from tank_daily_history where deviceID = '" + tank + "' and levelDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
                                labels += "\"" + levelDate + "\",";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
        public String generateXAxisDaysTrough(String trough,int days)
        {
                //System.out.println("generateXAxes for:" + trough + "," + days);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,averageLevel,levelDate from trough_daily_history where deviceID = '" + trough + "' and levelDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String averageLevel = rs.getString("averageLevel");
                                String levelDate = rs.getString("levelDate");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
                                labels += "\"" + levelDate + "\",";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateXAxisDaysBore(String bore,int days)
        {
                //System.out.println("generateXAxes for:" + bore + "," + days);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID,boreCurrent,measureDate from bore_daily_history where deviceID = '" + bore + "' and measureDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String boreCurrent = rs.getString("boreCurrent");
                                String measureDate = rs.getString("measureDate");
                                //System.out.println("Bore:" + bore + "," + boreCurrent + "," + measureDate);
                                labels += "\"" + measureDate + "\",";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateXAxis(String tank)
	{
		//System.out.println("generateAxes for:" + tank);
		String labels = "";
		try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(tank_hourly_history.levelDate,'%H:%i') as levelTime from tank_hourly_history where deviceID = ? and levelDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
			//System.out.println(sql);
                        PreparedStatement ps86 = dbcon.prepareStatement(sql);
                        stmt = ps86;
                        ps86.setString(1, String.valueOf((Object) tank));
                        ResultSet rs = ps86.executeQuery();
                        while(rs.next())
                        {
                                String levelTime = rs.getString("levelTime");
				labels += "\"" + levelTime + "\",";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
	}
	public String generateXAxisTrough(String trough)
	{
		//System.out.println("generateAxes for:" + tank);
		String labels = "";
		try
		{
			stmt = dbcon.createStatement();
            String sql;
            sql = "SELECT DATE_FORMAT(trough_hourly_history.levelDate,'%H:%i') as levelTime from trough_hourly_history where deviceID = ? and levelDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
			//System.out.println(sql);
            PreparedStatement ps87 = dbcon.prepareStatement(sql);
            stmt = ps87;
            ps87.setString(1, String.valueOf((Object) trough));
            ResultSet rs = ps87.executeQuery();
            while(rs.next())
            {
				String levelTime = rs.getString("levelTime");
				labels += "\"" + levelTime + "\",";
			}
            rs.close();
            stmt.close();
            return labels;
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
            return "";
         }
	}
	public String generateAxisBoreState(String bore)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
			 sql = "SELECT DATE_FORMAT(bore_hourly_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,boreCurrent from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps88 = dbcon.prepareStatement(sql);
                        stmt = ps88;
                        ps88.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps88.executeQuery();
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                String boreCurrent = rs.getString("boreCurrent");
				Integer boreCurrent_i = Integer.valueOf(boreCurrent);
				String	boreState = "4000";
				if (boreCurrent_i > 10)
				{
                                	labels += "{ x: '" + measureTime + "', y: " + boreState + " },";
				}
                        }
                        rs.close();
                        stmt.close();
                        return labels;
			/*
                        sql = "SELECT DATE_FORMAT(bore_run_log.recordDate,'%Y-%m-%d %H:%i:%S') as recordTime,boreState from bore_run_log where deviceID = ? and recordDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps89 = dbcon.prepareStatement(sql);
                        stmt = ps89;
                        ps89.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps89.executeQuery();
                        while(rs.next())
                        {
                                String recordTime = rs.getString("recordTime");
                                String boreState = rs.getString("boreState");
				//System.out.println("recordTime:" + recordTime);
				//System.out.println("boreState:" + boreState);
				
				if (boreState.equals("STOPPED"))
				{
					boreState = "4000";
                                	labels += "{ x: '" + recordTime + "', y: " + boreState + " },";
				}
                        }
                        rs.close();
                        stmt.close();
                        return labels;
			*/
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
                        return "";
                }
        }
	public String generateAxisBoreStateDays(String bore, int days)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_run_log.recordDate,'%Y-%m-%d' ) as recordTime,boreState from bore_run_log where deviceID = '" + bore + "' and  recordDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String recordTime = rs.getString("recordTime");
                                String boreState = rs.getString("boreState");
                                //System.out.println("recordTime:" + recordTime);
                                //System.out.println("boreState:" + boreState);

                                if (boreState.equals("RUNNING"))
                                {
                                        boreState = "2000";
                                        labels += "{ x: '" + recordTime + "', y: " + boreState + " },";
                                }
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBoreFlow(String bore)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_hourly_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,boreFlowRate from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps90 = dbcon.prepareStatement(sql);
                        stmt = ps90;
                        ps90.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps90.executeQuery();
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                String boreFlow = rs.getString("boreFlowRate");
                                labels += "{ x: '" + measureTime + "', y: " + boreFlow + " },";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBoreFlowDays(String bore, int days)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_daily_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,boreFlowRate from bore_daily_history where deviceID = '" + bore + "' and measureDate  between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                String boreFlow = rs.getString("boreFlowRate");
                                labels += "{ x: '" + measureTime + "', y: " + boreFlow + " },";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBorePowerDays(String bore, int days)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_daily_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,boreCurrent from bore_daily_history where deviceID = '" + bore + "' and measureDate  between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                String boreCurrent = rs.getString("boreCurrent");
                                labels += "{ x: '" + measureTime + "', y: " + boreCurrent + " },";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBorePower(String bore)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_hourly_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,boreCurrent from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps91 = dbcon.prepareStatement(sql);
                        stmt = ps91;
                        ps91.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps91.executeQuery();
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                String boreCurrent = rs.getString("boreCurrent");
                                labels += "{ x: '" + measureTime + "', y: " + boreCurrent + " },";
			}
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBoreDuration(String bore)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_run_log.recordDate,'%Y-%m-%d %H:%i:%S') as recordTime,duration from bore_run_log where deviceID = ? and boreState = 'STOPPED' and  recordDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps92 = dbcon.prepareStatement(sql);
                        stmt = ps92;
                        ps92.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps92.executeQuery();
                        while(rs.next())
                        {
                                String recordTime = rs.getString("recordTime");
                                String duration = rs.getString("duration");
                                labels += "{ x: '" + recordTime + "', y: " + duration + " },";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisBoreDurationDays(String bore, int days)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_run_log.recordDate,'%Y-%m-%d %H:%i:%S') as recordTime,duration from bore_run_log where deviceID = '" + bore + "' and boreState = 'STOPPED' and  recordDate  between DATE_SUB(NOW(), INTERVAL " + days + " DAY) and NOW()";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String recordTime = rs.getString("recordTime");
                                String duration = rs.getString("duration");
                                labels += "{ x: '" + recordTime + "', y: " + duration + " },";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }

	public String generateXAxisBore(String bore)
        {
                //System.out.println("generateAxes for:" + tank);
                String labels = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(bore_hourly_history.measureDate,'%H:%i') as measureTime from bore_hourly_history where deviceID = ? and measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW()";
                        //System.out.println(sql);
                        PreparedStatement ps93 = dbcon.prepareStatement(sql);
                        stmt = ps93;
                        ps93.setString(1, String.valueOf((Object) bore));
                        ResultSet rs = ps93.executeQuery();
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
                                //System.out.println("Tank:" + tank + "," + averageLevel + "," + levelDate);
                                labels += "\"" + measureTime + "\",";
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public void displayTank(PrintWriter out,String vertPos,String tankName,String tank)
	{
		displayTank(out,vertPos,tankName,tank,1);
	}
	public void displayTrough(PrintWriter out,String vertPos,String troughName,String trough)
	{
		displayTrough(out,vertPos,troughName,trough,1);
	}
	public void displayBoreLog(PrintWriter out,String vertPos,String boreName,String bore)
        {
                displayBoreLog(out,vertPos,boreName,bore,1);
        }
	public Boolean displayBoreLog(PrintWriter out,String vertPos,String boreName,String bore,int days)
        {
                String labels = "";
                String data1 = "";
                String data2 = "";
                out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script type=\"text/javascript\">");
                out.println("Chart.defaults.global.defaultFontColor = 'black';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
                out.println("var s1 = {");
                out.println("type: 'bar',");
                out.println("label: '" + boreName + " Run Log (Minutes)',");
                out.println("backgroundColor: \"rgb(0,0,255)\",");
                out.println("borderColor: 'black',");
                out.println("borderWidth: 1,");
                out.println("yAxisID: 'A',");
                out.println("data: [");
                if (days == 1)
                {
                        out.println(generateAxisBoreDuration(bore));
                }
                else
                {
                        out.println(generateAxisBoreDurationDays(bore,days));
                }
                out.println("]");
                out.println("};");

		out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
                out.println("var chart = new Chart(ctx" + vertPos + ", {");
                out.println("type: 'bar',");
                out.println("data: { datasets: [s1] },");
                out.println("options: {");
                out.println("scales: {");
                out.println("yAxes: [");
                out.println("{");
                out.println("id: 'A',");
                out.println("type: 'linear',");
                out.println("position: 'left',");
                out.println("scaleLabel:{");
                out.println("display: true,");
                out.println("labelString: \"Minutes\"");
                out.println("},");
                out.println("ticks: {max: 1600,min: 0,fontSize: 12}");
		out.println("}],");
                out.println("xAxes: [{");
                out.println("barPercentage :0.5,");
                out.println("type: 'time',");
                if (days == 1)
                {
                        out.println("time:{unit: 'hour'},");
                }
                else
                {
                        out.println("time:{unit: 'day'},");
                }
                out.println("scaleLabel:{");
                out.println("display: true,");
                if (days  == 1)
                {
                        out.println("labelString: \"Hour\",");
                }
                else
                {
                         out.println("labelString: \"Day\",");
                }
                out.println("},");
                out.println("gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}]");
                out.println("}");
                out.println("}");
		out.println("});");
                out.println("</script>");
		
                return true;
        }
	public void displayBoreNew2(PrintWriter out,String vertPos,String boreName,String bore)
        {
                displayBoreNew2(out,vertPos,boreName,bore,1);
        }
	public Boolean displayBoreNew2(PrintWriter out,String vertPos,String boreName,String bore,int days)
        {
                String labels = "";
                String data1 = "";
                String data2 = "";
		out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"340\"</canvas></div>");
		out.println("<script type=\"text/javascript\">");
		out.println("Chart.defaults.global.defaultFontColor = 'black';");
		out.println("Chart.defaults.global.legend.display = true;");
		out.println("Chart.defaults.global.elements.line.fill = false;");
		out.println("Chart.defaults.global.title.fontSize = 16;");
		out.println("var s1 = {");
        	out.println("type: 'line',");
        	out.println("label: '" + boreName + " Power (W)',");
        	out.println("backgroundColor: \"rgb(0,0,255)\",");
        	out.println("borderColor: 'black',");
        	out.println("borderWidth: 1,");
  		out.println("yAxisID: 'A',");
  		out.println("data: [");
		if (days == 1)
		{
			out.println(generateAxisBorePower(bore));
		}
		else
		{
			out.println(generateAxisBorePowerDays(bore,days));
		}
		out.println("]");
		out.println("};");

		out.println("var s2 = {");
        	out.println("type: 'line',");
        	out.println("label: '" + boreName + " Flow (L/min)',");
        	out.println("backgroundColor: \"rgb(0,255,255)\",");
        	out.println("borderColor: 'black',");
        	out.println("borderWidth: 1,");
        	out.println("yAxisID: 'B',");
  		out.println("data: [");
		if (days == 1)
                {
			out.println(generateAxisBoreFlow(bore));
		}
		else
		{
			out.println(generateAxisBoreFlowDays(bore,days));
		}
  		out.println("]");
		out.println("};");

		out.println("var s3 = {");
        	out.println("type: 'bar',");
        	out.println("label: '" + boreName + " Running',");
        	out.println("backgroundColor: \"rgb(51,153,255,0.5)\",");
  		out.println("data: [");
		if (days == 1)
                {
			out.println(generateAxisBoreState(bore));
		}
  		out.println("]");
		out.println("};");
		
		out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
		out.println("var chart = new Chart(ctx" + vertPos + ", {");
  		out.println("type: 'bar',");
  		out.println("data: { datasets: [s1, s2, s3] },");
  		out.println("options: {");
    		out.println("scales: {");
        	out.println("yAxes: [");
        	out.println("{");
        	out.println("id: 'A',");
        	out.println("type: 'linear',");
        	out.println("position: 'left',");
        	out.println("scaleLabel:{");
        	out.println("display: true,");
        	out.println("labelString: \"Power (W)\"");
        	out.println("},");
        	out.println("ticks: {max: 4000,min: 0,fontSize: 12}},");
        	out.println("{");
        	out.println("id: 'B',");
        	out.println("type: 'linear',");
        	out.println("position: 'right',");
        	out.println("scaleLabel:{");
        	out.println("display: true,");
        	out.println("labelString: \"Flow (L/Min)\"");
        	out.println("},");
        	out.println("ticks:{max: 200,min: 0,fontSize: 12},");
        	out.println("gridLines:");
        	out.println("{");
        	out.println("display:true,");
        	out.println("color: \"rgb(211,211,211)\"");
        	out.println("}");
        	out.println("}],");
      		out.println("xAxes: [{");
        	out.println("barPercentage :1.3,");
        	out.println("type: 'time',");
		if (days == 1)
		{
        		out.println("time:{unit: 'hour'},");
		}
		else 
		{
        		out.println("time:{unit: 'day'},");
		}
        	out.println("scaleLabel:{");
        	out.println("display: true,");
		if (days  == 1)
		{
        		out.println("labelString: \"Hour\",");
		}
		else
		{
			 out.println("labelString: \"Day\",");
		}
        	out.println("},");
        	out.println("gridLines:{");
        	out.println("display:true,");
        	out.println("color: \"rgb(211,211,211)\"");
        	out.println("}");
      		out.println("}]");
    		out.println("}");
  		out.println("}");
		out.println("});");
    		out.println("</script>");

		return true;
	}
	public void displayBoreNew(PrintWriter out,String vertPos,String boreName,String bore)
        {
                displayBoreNew(out,vertPos,boreName,bore,1);
        }
	public Boolean displayBoreNew(PrintWriter out,String vertPos,String boreName,String bore,int days)
        {
                String labels = "";
                String data1 = "";
				String data2 = "";
                if (days == 1)
                {
                        labels = generateXAxisBore(bore);
                        data1 = generateYAxisBoreSet1(bore);
						data2 = generateYAxisBoreSet2(bore);
                }
                else
                {
                        labels = generateXAxisDaysBore(bore,days);
                        data1 = generateYAxisDaysBoreSet1(bore,days);
                        data2 = generateYAxisDaysBoreSet2(bore,days);
                }
				//System.out.println(labels);
                //System.out.println(data);
                out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"300\"</canvas></div>");
                out.println("<script>");
                out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
                out.println("Chart.defaults.global.defaultFontColor = \'black\';");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
                out.println("var myChart" + vertPos + "= new Chart(ctx" + vertPos + ", {  type: \'bar\', data: {");
                //out.println("labels: [\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\"10\"],");
                out.println("labels: [" + labels + "],");
                out.println("datasets: [{");
				out.println("type: 'line',");
                out.println(" label: \"" + boreName + " Power (W)\",");
                out.println(" backgroundColor: \"rgb(0,0,255)\",");
                out.println("borderColor: \'black\',");
                out.println(" borderWidth: 1,");
				out.println("yAxisID: 'A',");
                out.println("data: [" + data1 + "]},{");
				out.println("type: 'line',");
				out.println("label: '" + boreName + " Flow L/Min',");
				out.println("backgroundColor: \"rgb(0,255,255)\",");
				out.println("borderColor: 'black',");
				out.println("borderWidth: 1,");
				out.println("yAxisID: 'B',");
                out.println("data: [" + data2 + "]");
				out.println("},");
				out.println("{");
				out.println("type: 'bar',");
				out.println("label: 'Running',");
				out.println("backgroundColor: \"rgb(255,0,0,0.5)\",");
				out.println("data: [2000,2000,0,0,0,2000,2000,2000,0,0,0,0,1000,0,0,0]");
				out.println("},");
				out.println("]},");
                out.println("options:{");
                //out.println("title:{display:true,text:\'" + boreName +  "\'},");
                out.println("scales:{");
                out.println("yAxes:[{");
				out.println("id: 'A',");
				out.println("type: 'linear',");
				out.println("position: 'left',");
				out.println("scaleLabel:{");
				out.println("display: true,");
				out.println("labelString: \"Power (W)\"");
				out.println("},");
				out.println("ticks: { max: 2000,min: 0,fontSize: 12}},{");
				out.println("id: 'B',");
				out.println("type: 'linear',");
				out.println("position: 'right',");
				out.println("scaleLabel:{");
				out.println("display: true,");
				out.println("labelString: \"Flow (L/Min)\"");
				out.println("},");
				out.println("ticks:{max: 200,min: 0,fontSize: 12},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}],");
                out.println("xAxes:[{");
				out.println("barPercentage :1.2,");
                out.println(" scaleLabel:{");
                out.println("display: true,");
                if (days == 1)
                {
                        out.println("labelString: \"Hour\"");
                }
                else
                {
                        out.println("labelString: \"Date\"");
                }
                out.println("},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}]}");
                out.println("}");
                out.println("});</script>");
                return true;
        }
	public Boolean displayBore(PrintWriter out,String vertPos,String boreName,String bore,int days)
        {
                String labels = "";
                String data = "";
                if (days == 1)
                {
                        labels = generateXAxisBore(bore);
                        data = generateYAxisBoreSet1(bore);
                }
                else
                {
                        labels = generateXAxisDaysBore(bore,days);
                        data = generateYAxisDaysBoreSet1(bore,days);
                }
                 //System.out.println(labels);
                //System.out.println(data);
                out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script>");
                out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
                out.println("Chart.defaults.global.defaultFontColor = \'black\';");
                out.println("Chart.scaleService.updateScaleDefaults(\'linear\', { ticks: { min: 0,max:2000, fontSize: 12 } });");
                out.println("Chart.defaults.global.legend.display = true;");
                out.println("Chart.defaults.global.elements.line.fill = false;");
                out.println("Chart.defaults.global.title.fontSize = 16;");
                out.println("var myChart" + vertPos + "= new Chart(ctx" + vertPos + ", {  type: \'line\', data: {");
                //out.println("labels: [\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\"10\"],");
                out.println("labels: [" + labels + "],");
                out.println("datasets: [{");
                out.println(" label: \"" + boreName + "\",");
                out.println(" backgroundColor: \"rgb(0,0,255)\",");
                out.println("borderColor: \'black\',");
                out.println(" borderWidth: 1,");
                //out.println("data: [50,100,80,70,100,50, 40,70,100,80,],");
                out.println("data: [" + data + "],");
                out.println("}]},");
                out.println("options:{");
                //out.println("title:{display:true,text:\'" + boreName +  "\'},");
                out.println("scales:{");
                out.println("yAxes:[{");
                out.println(" scaleLabel:{");
                out.println("display: true,");
                out.println("labelString: \"Power (Watts)\"");
                out.println("},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}],");
                out.println("xAxes:[{");
                out.println(" scaleLabel:{");
                out.println("display: true,");
				if (days == 1)
                {
                        out.println("labelString: \"Hour\"");
                }
                else
                {
                        out.println("labelString: \"Date\"");
                }
                out.println("},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}]}");
                out.println("}");
                out.println("});</script>");
                return true;
        }
	public Boolean displayTank(PrintWriter out,String vertPos,String tankName,String tank,int days)
	{
		String labels = "";
		String data = "";
		if (days == 1)
		{
			labels = generateXAxis(tank);
			data = generateYAxis(tank);
		}
		else
		{
			labels = generateXAxisDays(tank,days);
			data = generateYAxisDays(tank,days);
		}
		//System.out.println(labels);
		//System.out.println(data);
                out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"340\"</canvas></div>");
                out.println("<script>");
                out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
                out.println("Chart.defaults.global.defaultFontColor = \'black\';");
                out.println("Chart.scaleService.updateScaleDefaults(\'linear\', { ticks: { min: 0,max:100, fontSize: 12 } });");
                out.println("Chart.defaults.global.legend.display = true;");
				out.println("Chart.defaults.global.elements.line.fill = false;");
				out.println("Chart.defaults.global.title.fontSize = 16;");
                out.println("var myChart" + vertPos + "= new Chart(ctx" + vertPos + ", {  type: \'line\', data: {");
                //out.println("labels: [\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\"10\"],");
                out.println("labels: [" + labels + "],");
                out.println("datasets: [{");
                out.println(" label: \"" + tankName + "\",");
                out.println(" backgroundColor: \"rgb(0,0,255)\",");
                out.println("borderColor: \'black\',");
                out.println(" borderWidth: 1,");
                //out.println("data: [50,100,80,70,100,50, 40,70,100,80,],");
                out.println("data: [" + data + "],");
                out.println("}]},");
                out.println("options:{");
                //out.println("title:{display:true,text:\'" + tankName +  "\'},");
                out.println("scales:{");
                out.println("yAxes:[{");
                out.println(" scaleLabel:{");
                out.println("display: true,");
                out.println("labelString: \"Level (%)\"");
                out.println("},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}],");
                out.println("xAxes:[{");
                out.println(" scaleLabel:{");
                out.println("display: true,");
		if (days == 1)
		{
                	out.println("labelString: \"Hour\"");
		}
		else
		{
                	out.println("labelString: \"Date\"");
		}
                out.println("},");
                out.println(" gridLines:{");
                out.println("display:true,");
                out.println("color: \"rgb(211,211,211)\"");
                out.println("}");
                out.println("}]}");
                out.println("}");
                out.println("});</script>");
		return true;
	}
	public Boolean displayDaysTank(PrintWriter out,int days)
	{
		try
                {
                        //System.out.println("displayDaysTank" + days);
                        //out.println("<h3>" + days + " Days View</h3>");
                        out.println("<script src=\"Chart.js\"></script>");
                        out.println("<table>");
                        int tankNumber = 1;
                        int columnCount = 0;
                        for (String tank : tankList)
                        {
                                //System.out.println("DispTank:" + tank);
                                String tankName = getDeviceName(tank);
                                // Adjust Vertical position on the screen
                                if (columnCount == 0)
                                {
                                        out.println("<tr>");
                                }
                                out.println("<td>");
                                int gap = 120;
                                if (tankNumber == 1)
                                        gap = 0;
                                int position = (tankNumber * 150) + gap;
                                String vertPos = Integer.toString(position);
                                displayTank(out,vertPos,tankName,tank,days);
                                tankNumber++;
                                columnCount++;
                                out.println("</td>");
                                if (columnCount == 1)
                                {
                                        out.println("</tr>");
                                        columnCount = 0;
                                }
                        }
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;

	}
	public Boolean displayTrough(PrintWriter out,String vertPos,String troughName,String trough,int days)
	{
		String labels = "";
		String data = "";
		if (days == 1)
		{
			labels = generateXAxisTrough(trough);
			data = generateYAxisTrough(trough);
		}
		else
		{
			labels = generateXAxisDaysTrough(trough,days);
			data = generateYAxisDaysTrough(trough,days);
		}
		//System.out.println(labels);
		//System.out.println(data);
        out.println("<canvas id=\"myChart" + vertPos + "\" width=\"1200\" height=\"340\"</canvas></div>");
        out.println("<script>");
        out.println("var ctx" + vertPos + "= document.getElementById(\"myChart" + vertPos + "\").getContext(\'2d\');");
        out.println("Chart.defaults.global.defaultFontColor = \'black\';");
        out.println("Chart.scaleService.updateScaleDefaults(\'linear\', { ticks: { min: 0,max:100, fontSize: 12 } });");
        out.println("Chart.defaults.global.legend.display = true;");
		out.println("Chart.defaults.global.elements.line.fill = false;");
		out.println("Chart.defaults.global.title.fontSize = 16;");
        out.println("var myChart" + vertPos + "= new Chart(ctx" + vertPos + ", {  type: \'line\', data: {");
        //out.println("labels: [\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\"10\"],");
        out.println("labels: [" + labels + "],");
        out.println("datasets: [{");
        out.println(" label: \"" + troughName + "\",");
        out.println(" backgroundColor: \"rgb(0,0,255)\",");
        out.println("borderColor: \'black\',");
        out.println(" borderWidth: 1,");
        //out.println("data: [50,100,80,70,100,50, 40,70,100,80,],");
        out.println("data: [" + data + "],");
        out.println("}]},");
        out.println("options:{");
        //out.println("title:{display:true,text:\'" + tankName +  "\'},");
        out.println("scales:{");
        out.println("yAxes:[{");
        out.println(" scaleLabel:{");
        out.println("display: true,");
        out.println("labelString: \"Level (%)\"");
		out.println("},");
        out.println(" gridLines:{");
        out.println("display:true,");
        out.println("color: \"rgb(211,211,211)\"");
        out.println("}");
        out.println("}],");
        out.println("xAxes:[{");
        out.println(" scaleLabel:{");
        out.println("display: true,");
		if (days == 1)
		{
                	out.println("labelString: \"Hour\"");
		}
		else
		{
                	out.println("labelString: \"Date\"");
		}
        out.println("},");
        out.println(" gridLines:{");
        out.println("display:true,");
        out.println("color: \"rgb(211,211,211)\"");
        out.println("}");
        out.println("}]}");
        out.println("}");
        out.println("});</script>");
		return true;
	}
	public Boolean displayDaysTrough(PrintWriter out,int days)
	{
		try
        {
			//System.out.println("displayDaysTrough" + days);
			//out.println("<h3>" + days + " Days View</h3>");
			out.println("<script src=\"Chart.js\"></script>");
			out.println("<table>");
            int troughNumber = 1;
            int columnCount = 0;
            for (String trough : troughList)
            {
				//System.out.println("DispTank:" + tank);
				String troughName = getDeviceName(trough);
				// Adjust Vertical position on the screen
				if (columnCount == 0)
				{
					out.println("<tr>");
				}
				out.println("<td>");
				int gap = 120;
				if (troughNumber == 1)
					gap = 0;
				int position = (troughNumber * 150) + gap;
				String vertPos = Integer.toString(position);
				displayTrough(out,vertPos,troughName,trough,days);
				troughNumber++;
				columnCount++;
				out.println("</td>");
				if (columnCount == 1)
				{
					out.println("</tr>");
					columnCount = 0;
				}
             }
             out.println("</table>");
		}
		catch(Exception e)
		{
			//Handle errors for Class.forName
            e.printStackTrace();
            return false;
        }
        return true;
	}
	public Boolean displayTodayTank(PrintWriter out)
	{
		try
		{
			//System.out.println("displayTodayTank");
			out.println("<script src=\"Chart.js\"></script>");
			out.println("<table>");
			int tankNumber = 1;
			int columnCount = 0;
			for (String tank : tankList)
			{
				//System.out.println("DispTank:" + tank);
				String tankName = getDeviceName(tank);
                		// Adjust Vertical position on the screen
				if (columnCount == 0)
				{
					out.println("<tr>");
				}
				out.println("<td>");
                		int gap = 120;
				if (tankNumber == 1)
					gap = 0;
                		int position = (tankNumber * 150) + gap;
                		String vertPos = Integer.toString(position);
				displayTank(out,vertPos,tankName,tank);
				tankNumber++;
				columnCount++;
				out.println("</td>");
				if (columnCount == 1)
				{
					out.println("</tr>");
					columnCount = 0;
				}
			}
			out.println("</table>");
		}
		catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
		return true;
	
	}
	public Boolean displayTodayTrough(PrintWriter out)
	{
		try
		{
			//System.out.println("displayTodayTrough");
			out.println("<script src=\"Chart.js\"></script>");
			out.println("<table>");
			int troughNumber = 1;
			int columnCount = 0;
			for (String trough : troughList)
			{
				//System.out.println("DispTank:" + tank);
				String troughName = getDeviceName(trough);
                // Adjust Vertical position on the screen
				if (columnCount == 0)
				{
					out.println("<tr>");
				}
				out.println("<td>");
				int gap = 120;
				if (troughNumber == 1)
					gap = 0;
                int position = (troughNumber * 150) + gap;
                String vertPos = Integer.toString(position);
				displayTrough(out,vertPos,troughName,trough);
				troughNumber++;
				columnCount++;
				out.println("</td>");
				if (columnCount == 1)
				{
					out.println("</tr>");
					columnCount = 0;
				}
			}
			out.println("</table>");
		}
		catch(Exception e)
        {
			//Handle errors for Class.forName
			e.printStackTrace();
			return false;
		}
		return true;
	
	}
	public Boolean displayTodayBoreLog(PrintWriter out)
        {
                try
                {
                        //System.out.println("displayTodayBoreLog");
                        out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
                        out.println("<table>");
                        int boreNumber = 1;
                        int columnCount = 0;
                        for (String bore : boreList)
                        {
                                //System.out.println("DispBore:" + bore);
                                String boreName = getDeviceName(bore);
                                // Adjust Vertical position on the screen
                                if (columnCount == 0)
                                {
                                        out.println("<tr>");
                                }
                                out.println("<td>");
                                int gap = 120;
                                if (boreNumber == 1)
                                        gap = 0;
                                int position = (boreNumber * 150) + gap;
                                String vertPos = Integer.toString(position);
                                displayBoreLog(out,vertPos,boreName,bore);
                                boreNumber++;
                                columnCount++;
                                out.println("</td>");
                                if (columnCount == 1)
                                {
                                        out.println("</tr>");
                                        columnCount = 0;
                                }
                        }
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;

        }
	public Boolean displayTodayBore(PrintWriter out)
        {
                try
                {
                        //System.out.println("displayTodayBore");
                        out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
                        out.println("<table>");
                        int boreNumber = 1;
                        int columnCount = 0;
                        for (String bore : boreList)
                        {
                                //System.out.println("DispBore:" + bore);
                                String boreName = getDeviceName(bore);
                                // Adjust Vertical position on the screen
                                if (columnCount == 0)
                                {
                                        out.println("<tr>");
                                }
                                out.println("<td>");
                                int gap = 120;
                                if (boreNumber == 1)
                                        gap = 0;
                                int position = (boreNumber * 150) + gap;
                                String vertPos = Integer.toString(position);
                                //displayBoreNew(out,vertPos,boreName,bore);
                                displayBoreNew2(out,vertPos,boreName,bore);
                                boreNumber++;
                                columnCount++;
                                out.println("</td>");
                                if (columnCount == 1)
                                {
                                        out.println("</tr>");
                                        columnCount = 0;
                                }
                        }
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;

        }
	public Boolean displayDaysBore(PrintWriter out,int days)
        {
                try
                {
                        //System.out.println("displayDaysBore" + days);
                        //out.println("<h3>" + days + " Days View</h3>");
			out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
                        out.println("<table>");
                        int boreNumber = 1;
                        int columnCount = 0;
                        for (String bore : boreList)
                        {
                                //System.out.println("DispTank:" + tank);
                                String boreName = getDeviceName(bore);
                                // Adjust Vertical position on the screen
                                if (columnCount == 0)
                                {
                                        out.println("<tr>");
                                }
                                out.println("<td>");
                                int gap = 120;
                                if (boreNumber == 1)
                                        gap = 0;
                                int position = (boreNumber * 150) + gap;
                                String vertPos = Integer.toString(position);
                                //displayBoreNew(out,vertPos,boreName,bore,days);
                                displayBoreNew2(out,vertPos,boreName,bore,days);
                                boreNumber++;
                                columnCount++;
                                out.println("</td>");
                                if (columnCount == 1)
                                {
                                        out.println("</tr>");
                                        columnCount = 0;
                                }
                        }
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;

        }
	public Boolean displayDaysBoreLog(PrintWriter out,int days)
        {
                try
                {
                        //System.out.println("displayDaysBore" + days);
                        //out.println("<h3>" + days + " Days View</h3>");
                        out.println("<script src=\"moment.js\"></script>");
                        out.println("<script src=\"Chart.js\"></script>");
                        out.println("<table>");
                        int boreNumber = 1;
                        int columnCount = 0;
                        for (String bore : boreList)
                        {
                                //System.out.println("DispTank:" + tank);
                                String boreName = getDeviceName(bore);
                                // Adjust Vertical position on the screen
                                if (columnCount == 0)
                                {
                                        out.println("<tr>");
                                }
                                out.println("<td>");
                                int gap = 120;
                                if (boreNumber == 1)
                                        gap = 0;
                                int position = (boreNumber * 150) + gap;
                                String vertPos = Integer.toString(position);
                                displayBoreLog(out,vertPos,boreName,bore,days);
                                boreNumber++;
                                columnCount++;
                                out.println("</td>");
                                if (columnCount == 1)
                                {
                                        out.println("</tr>");
                                        columnCount = 0;
                                }
                        }
                        out.println("</table>");
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
                return true;

        }
	public void listBores(PrintWriter out)
        {
                //System.out.println("listDevices");
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID, deviceName from device where deviceType = 'Bore'";
                        //System.out.println("query:" + sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String deviceID = rs.getString("deviceID");
                                String deviceName = rs.getString("deviceName");
                                String asset = deviceID + "-" + deviceName;
                                out.println("<option value=\"" + deviceName + "\">" + deviceName + "</option>");
                        }
                        rs.close();
                        stmt.close();
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return;
                }
                return;
        }
	public void listWeatherStns(PrintWriter out)
        {
                //System.out.println("listDevices");
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT deviceID, deviceName from device where deviceType = 'WSTN'";
                        //System.out.println("query:" + sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String deviceID = rs.getString("deviceID");
                                String deviceName = rs.getString("deviceName");
                                //String asset = deviceID + "-" + deviceName;
                                out.println("<option value=\"" + deviceName + "\">" + deviceName + "</option>");
                        }
                        rs.close();
                        stmt.close();
                }
                catch(SQLException se)
                {
                        //Handle errors for JDBC
                        se.printStackTrace();
                        return;
                }
                catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return;
                }
                return;
        }
	public Boolean checkForNullField(String field)
	{
		if (field.equals(""))
		{
			return true;
		}
		else
		{
			return false;
		}
	}
	public String cleanUpZeros(String field)
	{
		String replace1 = "";
		String replace2 = "";
		replace1 = field.replace("+0", "+");
		replace2 = replace1.replace("-0", "-");
		return replace2;
	}	
	public String getRainFall24Hours(String weatherStn)
	{

		//System.out.println("generateAxesRain for:" + weatherStn);
                String deviceID = getDeviceID(weatherStn);
                String rainMin = "0";
                float rainMin_f = 0;
                String rainMax = "0";
                float rainMax_f = 0;
		String rainFall = "0";
		float rainFall_f = 0;
			
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "";
                        sql = "SELECT MAX(rainRunningTotalMM) as rainRunningTotalMax, MIN(rainRunningTotalMM) as rainRunningTotalMin from rain_hourly_history where deviceID = ? and rain_hourly_history.deviceStatusDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW() order by deviceStatusDate asc";
                        //System.out.println(sql);
                        PreparedStatement ps94 = dbcon.prepareStatement(sql);
                        stmt = ps94;
                        ps94.setString(1, String.valueOf((Object) deviceID));
                        ResultSet rs = ps94.executeQuery();
			while(rs.next())
                        {
                                rainMax = rs.getString("rainRunningTotalMax");
                                rainMin = rs.getString("rainRunningTotalMin");
                        }
                        rs.close();
                        stmt.close();
			rainMin_f = Float.parseFloat(rainMin);
			rainMax_f = Float.parseFloat(rainMax);
			rainFall_f = rainMax_f - rainMin_f;
			rainFall = Float.toString(rainFall_f);
                        return rainFall;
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
                        return "";
                }
        }
	public String generateAxisWstnRainHourly(String weatherStn, WeatherData weatherDataType)
	{
		//System.out.println("generateAxesRain for:" + weatherStn);
                String labels = "";
                String deviceID = getDeviceID(weatherStn);
                String weatherValue = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "";
			if (weatherDataType == WeatherData.RAINTOTAL)
                        {
                                sql = "SELECT DATE_FORMAT(rain_hourly_history.deviceStatusDate,'%Y-%m-%d %H:%i:%S') as deviceStatusDate,rainRunningTotalMM from rain_hourly_history where deviceID = ? and rain_hourly_history.deviceStatusDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW() order by deviceStatusDate asc";
                        }
                        //System.out.println(sql);
                        PreparedStatement ps95 = dbcon.prepareStatement(sql);
                        stmt = ps95;
                        ps95.setString(1, String.valueOf((Object) deviceID));
                        ResultSet rs = ps95.executeQuery();
                        while(rs.next())
                        {
                                String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (weatherDataType == WeatherData.RAINTOTAL)
                                {
                                        weatherValue = rs.getString("rainRunningTotalMM");
                                }
                                if (!checkForNullField(weatherValue))
                                {
                                        labels += "{ x: '" + deviceStatusDate + "', y: " + weatherValue + " },";
                                }
                        }
                        rs.close();
                        stmt.close();
			return labels;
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
                        return "";
                }
	}
	public String generateAxisWstnRain(String weatherStn, WeatherData weatherDataType)
        {
                System.out.println("generateAxesRain for:" + weatherStn);
                String labels = "";
                String deviceID = getDeviceID(weatherStn);
                String weatherValue = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "";
			if (weatherDataType == WeatherData.RAINTOTAL)
			{
                        	sql = "SELECT DATE_FORMAT(rain_history.deviceStatusDate,'%Y-%m-%d %H:%i:%S') as deviceStatusDate,rainDailyMM,rainRunningTotalMM from rain_history where deviceID = ? and rain_history.deviceStatusDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW() order by deviceStatusDate asc";
                       	}
			if (weatherDataType == WeatherData.RAIN)
			{
				sql = "SELECT SUM(rain_history.rainDailyMM) as rainDailyTotal,DATE_FORMAT(rain_history.deviceStatusDate, '%Y-%m-%d %H:%i:%S') as deviceStatusDate FROM XCIS_CENTRAL.rain_history where deviceID = ? and rain_history.deviceStatusDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW() GROUP BY DATE_FORMAT(rain_history.deviceStatusDate,'%Y-%m-%d') order by deviceStatusDate asc";
			} 
			System.out.println(sql);
                        PreparedStatement ps96 = dbcon.prepareStatement(sql);
                        stmt = ps96;
                        ps96.setString(1, String.valueOf((Object) deviceID));
                        ps96.setString(2, String.valueOf((Object) deviceID));
                        ResultSet rs = ps96.executeQuery();
                        while(rs.next())
                        {
                                String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (weatherDataType == WeatherData.RAINTOTAL)
                                {
                                        weatherValue = rs.getString("rainRunningTotalMM");
                                }
                                if (weatherDataType == WeatherData.RAIN)
                                {
                                        weatherValue = rs.getString("rainDailyTotal");
                                }
                                if (!checkForNullField(weatherValue))
                                {
                                        labels += "{ x: '" + deviceStatusDate + "', y: " + weatherValue + " },";
                                }
                        }
                        rs.close();
                        stmt.close();
			return labels;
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
                        return "";
                }
        }
	public String generateAxisWstn(String weatherStn, WeatherData weatherDataType)
        {
                //System.out.println("generateAxes for:" + weatherStn);
                String labels = "";
		String deviceID = getDeviceID(weatherStn);
		String weatherValue = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(weather_hourly_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,temperature,humidity,pressure from weather_hourly_history where deviceID = ? and weather_hourly_history.measureDate between DATE_SUB(NOW(), INTERVAL 24 HOUR) and NOW() order by measureDate asc";
                        //System.out.println(sql);
                        PreparedStatement ps97 = dbcon.prepareStatement(sql);
                        stmt = ps97;
                        ps97.setString(1, String.valueOf((Object) deviceID));
                        ResultSet rs = ps97.executeQuery();
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
				if (weatherDataType == WeatherData.TEMPERATURE)
				{
                                	weatherValue = rs.getString("temperature");
				}
				if (weatherDataType == WeatherData.HUMIDITY)
                                {
                                        weatherValue = rs.getString("humidity");
                                }
				if (weatherDataType == WeatherData.PRESSURE)
                                {
                                        weatherValue = rs.getString("pressure");
                                }
				if (!checkForNullField(weatherValue))
				{
                                	labels += "{ x: '" + measureTime + "', y: " + weatherValue + " },";
				}
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisWstnRainDays(String weatherStn, String d,WeatherData weatherDataType)
        {
                //System.out.println("generateAxesDays for:" + weatherStn);
                int days = Integer.parseInt(d);
                String labels = "";
                String deviceID = getDeviceID(weatherStn);
                String weatherValue = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql = "";
			if (weatherDataType == WeatherData.RAINTOTAL)
			{
                        	sql = "SELECT DATE_FORMAT(rain_history.deviceStatusDate,'%Y-%m-%d %H:%i:%S') as deviceStatusDate,rainRunningTotalMM, rainDailyMM from rain_history where deviceID = '" + deviceID + "' and deviceStatusDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE() order by deviceStatusDate asc";
			}
			if (weatherDataType == WeatherData.RAIN)
                        {
                                sql = "SELECT SUM(rain_history.rainDailyMM) as rainDailyTotal,DATE_FORMAT(rain_history.deviceStatusDate, '%Y-%m-%d %H:%i:%S') as deviceStatusDate FROM XCIS_CENTRAL.rain_history where deviceID = '" + deviceID + "' and rain_history.deviceStatusDate between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE() GROUP BY DATE_FORMAT(rain_history.deviceStatusDate,'%Y-%m-%d') order by deviceStatusDate asc";
                        }
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
				String deviceStatusDate = rs.getString("deviceStatusDate");
                                if (weatherDataType == WeatherData.RAINTOTAL)
                                {
                                        weatherValue = rs.getString("rainRunningTotalMM");
                                }
                                if (weatherDataType == WeatherData.RAIN)
                                {
                                        weatherValue = rs.getString("rainDailyTotal");
                                }
				if (!checkForNullField(weatherValue))
                                {
                                        labels += "{ x: '" + deviceStatusDate + "', y: " + weatherValue + " },";
                                }
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }
	public String generateAxisWstnDays(String weatherStn, String d,WeatherData weatherDataType)
        {
                //System.out.println("generateAxesDays for:" + weatherStn);
		int days = Integer.parseInt(d);	
                String labels = "";
		String deviceID = getDeviceID(weatherStn);
		String weatherValue = "";
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT DATE_FORMAT(weather_daily_history.measureDate,'%Y-%m-%d %H:%i:%S') as measureTime,temperature,pressure,humidity,temperatureMax,temperatureMin,pressureMax,pressureMin,humidityMax,humidityMin from weather_daily_history where deviceID = '" + deviceID + "' and measureDate  between DATE_SUB(CURDATE(), INTERVAL " + days + " DAY) and CURDATE() order by measureDate asc";
                        //System.out.println(sql);
                        ResultSet rs = stmt.executeQuery(sql);
                        while(rs.next())
                        {
                                String measureTime = rs.getString("measureTime");
				if (weatherDataType == WeatherData.TEMPERATURE)
                                {
                                        weatherValue = rs.getString("temperature");
                                }
                                if (weatherDataType == WeatherData.HUMIDITY)
                                {
                                        weatherValue = rs.getString("humidity");
                                }
                                if (weatherDataType == WeatherData.PRESSURE)
                                {
                                        weatherValue = rs.getString("pressure");
                                }
				if (weatherDataType == WeatherData.TEMPERATURE_MAX)
                                {
                                        weatherValue = rs.getString("temperatureMax");
                                }
                                if (weatherDataType == WeatherData.TEMPERATURE_MIN)
                                {
                                        weatherValue = rs.getString("temperatureMin");
                                }
				if (weatherDataType == WeatherData.HUMIDITY_MAX)
                                {
                                        weatherValue = rs.getString("humidityMax");
                                }
                                if (weatherDataType == WeatherData.HUMIDITY_MIN)
                                {
                                        weatherValue = rs.getString("humidityMin");
                                }
                                if (weatherDataType == WeatherData.PRESSURE_MAX)
                                {
                                        weatherValue = rs.getString("pressureMax");
                                }
                                if (weatherDataType == WeatherData.PRESSURE_MIN)
                                {
                                        weatherValue = rs.getString("pressureMin");
                                }
				if (!checkForNullField(weatherValue))
				{
                                	labels += "{ x: '" + measureTime + "', y: " + cleanUpZeros(weatherValue) + " },";
				}
                        }
                        rs.close();
                        stmt.close();
                        return labels;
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
                        return "";
                }
        }


}

