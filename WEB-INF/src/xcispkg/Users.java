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
import org.json.*;

public class Users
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
	public Users()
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
	public Boolean displayUserAdminMenu(PrintWriter out, String action)
	{
		//System.out.println("displayUserAdminMenu");
		try
		{
			//System.out.println("action:" + action);
			if (action.equals("addUser"))
			{
				out.println("<a href=\"xcisusers?action=dispUsers\" style=\"top:180px;left:8px;position:fixed;\"><button class=\"buttonStyleDisabled\" disabled>List Users</button></a>");
				out.println("<a href=\"xcisusers?action=addUser\" style=\"top:180px;left:120px;position:fixed;\"><button class=\"buttonStyle\">Add User</button></a>");
				out.println("<a href=\"xcisusers?action=dispUsers\" style=\"top:180px;left:340px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");
			}
			else
			{
			out.println("<a href=\"xcisusers?action=dispUsers\" style=\"top:180px;left:8px;position:fixed;\"><button class=\"buttonStyle\">List Users</button></a>");
			out.println("<a href=\"xcisusers?action=addUser\" style=\"top:180px;left:120px;position:fixed;\"><button class=\"buttonStyle\">Add User</button></a>");
			out.println("<a href=\"xcissysadmin\" style=\"top:180px;left:340px;position:fixed;\"><button class=\"buttonStyle\">Back</button></a>");

			}
                        out.println("</div>");
			return true;
		}
		catch(Exception e)
		{	
                	//Handle errors for Class.forName
                	e.printStackTrace();
			return false;
        	}
	}
	public Boolean actionRequest(PrintWriter out, String action)
	{
		//System.out.println("actionRequest");
		try
		{
			//System.out.println("action:" + action);
			if (action.equals("dispUsers") || action.equals("userMenu") || action.equals("passwordError") || action.equals("cancelEdit"))
			{
				listUsers(out,action);
			}
			if (action.equals("addUser") || action.equals("editUser"))
                        {
                                addUser(out,action);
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
	public Boolean createUser(String userName,String userID, String password, String password1, String role, String email, String mobile, String updates, String alarms,String events) throws SQLException, Exception
	{
		//System.out.println("createUser");
		try
		{
			stmt = dbcon.createStatement();
                        String sql;
                        sql = "INSERT INTO user (userName, userID,password,role, email,mobile, updates, alarms, events) VALUES (";
			sql += "?,?,?,?,?,?,\"";
			sql += updates + "\",?,?);";
                        //System.out.println("query:" + sql);
                        PreparedStatement ps74 = dbcon.prepareStatement(sql);
                        stmt = ps74;
                        ps74.setString(1, String.valueOf((Object) userName));
                        ps74.setString(2, String.valueOf((Object) userID));
                        ps74.setString(3, String.valueOf((Object) password));
                        ps74.setString(4, String.valueOf((Object) role));
                        ps74.setString(5, String.valueOf((Object) email));
                        ps74.setString(6, String.valueOf((Object) mobile));
                        ps74.setString(7, String.valueOf((Object) alarms));
                        ps74.setString(8, String.valueOf((Object) events));
                        ps74.executeUpdate();
                        stmt.close();
                        return true;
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
                stmt.close();
                return false;
	}
	public Boolean deleteUser(String userID) throws SQLException, Exception
        {
                //System.out.println("updateUser");
                try
                {
                        stmt = dbcon.createStatement();
                        String sql;
                        sql = "delete from user where userID = ";
                        sql += "?";
                        //System.out.println("query:" + sql);
                        PreparedStatement ps75 = dbcon.prepareStatement(sql);
                        stmt = ps75;
                        ps75.setString(1, String.valueOf((Object) userID));
                        ps75.executeUpdate();
                        stmt.close();
                        return true;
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
                stmt.close();
                return false;
        }
	public Boolean editUser(PrintWriter out, String uID)
        {
                //System.out.println("editUser");
                try
                {
			stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT userName, userID, password, role, email, mobile, updates,alarms,events from user where userID = " + "?";
                        //System.out.println("query:" + sql);
                        PreparedStatement ps76 = dbcon.prepareStatement(sql);
                        stmt = ps76;
                        ps76.setString(1, String.valueOf((Object) uID));
                        ResultSet rs = ps76.executeQuery();
			rs.next();
                        String userName = rs.getString("userName");
                        String userID = rs.getString("userID");
                        String password = rs.getString("password");
                        String role = rs.getString("role");
                        String email = rs.getString("email");
                        String mobile = rs.getString("mobile");
                        String updates = rs.getString("updates");
                        String alarms = rs.getString("alarms");
                        String events = rs.getString("events");
                        out.println("<div id=\"selected\" style=\"position:fixed;top:210px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightblue;color:black;font-size:14px;\">");
                        out.println("<b>&nbsp&nbspEdit User</b></div>");
                        out.println("<div class=\"formBox\"style=\"top:240px;left:10px;position:fixed;\"></div>");
                        out.println("<form action=\"xcisedituser\" method=\"post\" style=\"top:250px;left:10px;position:fixed;\">");
                        out.println("<h4 style=\"top:240px;left:20px;position:fixed;\">User&nbspName:</h4>");
                        out.println("<input type=\"text\" style=\"font-size:12px;top:253px;left:100px;width:200px;position:fixed;\" name=\"userName\" value=\"" + userName + "\"><br>");
                        out.println("<h4 style=\"top:270px;left:20px;position:fixed;\">User&nbspID:</h4>");
                        out.println("<input type=\"text\" style=\"font-size:12px;top:283px;left:100px;width:200px;position:fixed;\" name=\"userID\" value=\"" + userID + "\"><br>");
                        out.println("<h4 style=\"top:300px;left:20px;position:fixed;\">Password:</h4>");
                        out.println("<input type=\"password\" style=\"font-size:12px;top:313px;left:100px;width:200px;position:fixed;\" name=\"password\" value=\"" + password + "\" id=\"password\"><br>");
			out.println("<input type=\"checkbox\" onclick=\"myFunction()\" style=\"font-size:12px;top:313px;left:310px;position:fixed;\">");
                        out.println("<h4 style=\"top:300px;left:330px;position:fixed;\">Show</h4>");

                        out.println("<h4 style=\"top:330px;left:20px;position:fixed;\">Confirm:</h4>");
                        out.println("<input type=\"password\" style=\"font-size:12px;top:343px;left:100px;width:200px;position:fixed;\" name=\"password1\" value=\"" + password + "\"><br>");
                        out.println("<h4 style=\"top:360px;left:20px;position:fixed;\">Role:</h4>");
                        //out.println("<input type=\"text\" style=\"font-size:12px;top:373px;left:100px;width:200px;position:fixed;\" name=\"role\" value=\"" + role + "\"><br>");
			out.println("<select name=\"role\" style=\"font-size:12px;top:373px;left:100px;position:fixed;\">");
        		out.println("<option value=\"Administrator\">Administrator</option>");
        		out.println("<option value=\"Manager\">Manager</option>");
        		out.println("<option value=\"User\">User</option>");
        		out.println("<option value=\"Guest\">Guest</option>");
        		out.println("<option selected=\"selected\">" + role + "</option>");
        		out.println("</select>");
                        out.println("<h4 style=\"top:390px;left:20px;position:fixed;\">Email:</h4>");
                        out.println("<input type=\"email\" style=\"font-size:12px;top:403px;left:100px;width:200px;position:fixed;\" name=\"email\" value=\"" + email + "\"><br>");
                        out.println("<h4 style=\"top:420px;left:20px;position:fixed;\">Mobile:&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp+</h4>");
                        out.println("<input type=\"tel\" style=\"font-size:12px;top:433px;left:100px;width:200px;position:fixed;\" name=\"mobile\" value=\"" + mobile + "\"><br>");
                        out.println("<hr style=\"width:280px;top:455px;left:20px;position:fixed;\">");
                        out.println("<h4 style=\"top:455px;left:20px;position:fixed;\"><b>Notifications</b></h4>");
                        out.println("<h4 style=\"top:485px;left:20px;position:fixed;\">Updates Active:</h4>");
			if (updates.equals("Y"))
			{
                        	out.println("<input type=\"checkbox\" style=\"font-size:12px;top:500px;left:140px;position:fixed;\" name=\"updatesFlag\" value=\"Y\" checked>");
			}
			else
			{
				out.println("<input type=\"checkbox\" style=\"font-size:12px;top:500px;left:140px;position:fixed;\" name=\"updatesFlag\" value=\"N\">");
			}
                        out.println("<h4 style=\"top:515px;left:20px;position:fixed;\">Alarms Active:</h4>");
			if (alarms.equals("Y"))
			{
                        	out.println("<input type=\"checkbox\" style=\"font-size:12px;top:530px;left:140px;position:fixed;\" name=\"alarmsFlag\" value=\"Y\" checked>");
			}
			else
			{
				out.println("<input type=\"checkbox\" style=\"font-size:12px;top:530px;left:140px;position:fixed;\" name=\"alarmsFlag\" value=\"N\">");
			}
                        out.println("<h4 style=\"top:545px;left:20px;position:fixed;\">Events Active:</h4>");
			if (events.equals("Y"))
			{
                        	out.println("<input type=\"checkbox\" style=\"font-size:12px;top:560px;left:140px;position:fixed;\" name=\"eventsFlag\" value=\"Y\" checked>");
			}
			else
			{
				 out.println("<input type=\"checkbox\" style=\"font-size:12px;top:560px;left:140px;position:fixed;\" name=\"eventsFlag\" value=\"N\">");
			}
			out.println("<input type=\"hidden\" id=\"editAction\" name=\"editAction\" value=\"save\">");
                        out.println("<input type=\"submit\" class=\"buttonStyle\" style=\"top:600px;left:8px;position:fixed;\" value=\"Save\"/>");
                        //out.println("<input type=\"reset\" class=\"buttonStyle\" style=\"top:600px;left:140px;position:fixed;\" value=\"Cancel\"/>");
                        out.println("</form>");
			out.println("<a href=\"xcisusers?action=cancelEdit\" style=\"top:600px;left:140px;position:fixed;\"><button class=\"buttonStyle\">Cancel</button></a>");
                        rs.close();
                        stmt.close();
                        return true;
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
                return true;
        }
	public Boolean addUser(PrintWriter out, String action)
        {
                //System.out.println("addUser");
                try
                {
			out.println("<div id=\"selected\" style=\"position:fixed;top:210px;left:10px;height:10px;right:0px;overflow:hidden;padding-bottom:10px;background-color:lightblue;color:black;font-size:14px;\">");
                        out.println("<b>&nbsp&nbspAdd User</b></div>");
			out.println("<div class=\"formBox\"style=\"top:240px;left:10px;position:fixed;\"></div>");
			out.println("<form action=\"xcisadduser\" method=\"post\" style=\"top:250px;left:10px;position:fixed;\">");
			out.println("<h4 style=\"top:240px;left:20px;position:fixed;\">User&nbspName:</h4>");
        		out.println("<input type=\"text\" style=\"font-size:12px;top:253px;left:100px;width:200px;position:fixed;\" name=\"userName\"><br>");
			out.println("<h4 style=\"top:270px;left:20px;position:fixed;\">User&nbspID:</h4>");
        		out.println("<input type=\"text\" style=\"font-size:12px;top:283px;left:100px;width:200px;position:fixed;\" name=\"userID\"><br>");

			out.println("<h4 style=\"top:300px;left:20px;position:fixed;\">Password:</h4>");
                        out.println("<input type=\"password\" style=\"font-size:12px;top:313px;left:100px;width:200px;position:fixed;\" name=\"password\" id=\"password\"><br>");
                        out.println("<input type=\"checkbox\" onclick=\"myFunction()\" style=\"font-size:12px;top:313px;left:310px;position:fixed;\">");
                        out.println("<h4 style=\"top:300px;left:330px;position:fixed;\">Show</h4>");

			out.println("<h4 style=\"top:330px;left:20px;position:fixed;\">Confirm:</h4>");
        		out.println("<input type=\"password\" style=\"font-size:12px;top:343px;left:100px;width:200px;position:fixed;\" name=\"password1\"><br>");
			out.println("<h4 style=\"top:360px;left:20px;position:fixed;\">Role:</h4>");
        		//out.println("<input type=\"text\" style=\"font-size:12px;top:373px;left:100px;width:200px;position:fixed;\" name=\"role\"<br>");
			out.println("<select name=\"role\" style=\"font-size:12px;top:373px;left:100px;position:fixed;\">");
                        out.println("<option value=\"Administrator\">Administrator</option>");
                        out.println("<option value=\"Manager\">Manager</option>");
			out.println("<option value=\"Guest\">Guest</option>");
                        out.println("<option value=\"User\">User</option>");
                        out.println("</select>");
			out.println("<h4 style=\"top:390px;left:20px;position:fixed;\">Email:</h4>");
        		out.println("<input type=\"email\" style=\"font-size:12px;top:403px;left:100px;width:200px;position:fixed;\" name=\"email\"><br>");
			out.println("<h4 style=\"top:420px;left:20px;position:fixed;\">Mobile:&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp&nbsp+</h4>");
        		out.println("<input type=\"tel\" style=\"font-size:12px;top:433px;left:100px;width:200px;position:fixed;\" name=\"mobile\"><br>");
			out.println("<hr style=\"width:280px;top:455px;left:20px;position:fixed;\">");
			out.println("<h4 style=\"top:455px;left:20px;position:fixed;\"><b>Notifications</b></h4>");
			out.println("<h4 style=\"top:485px;left:20px;position:fixed;\">Updates Active:</h4>");
			out.println("<input type=\"checkbox\" style=\"font-size:12px;top:500px;left:140px;position:fixed;\" name=\"updatesFlag\">");
			out.println("<h4 style=\"top:515px;left:20px;position:fixed;\">Alarms Active:</h4>");
			out.println("<input type=\"checkbox\" style=\"font-size:12px;top:530px;left:140px;position:fixed;\" name=\"alarmsFlag\">");
			out.println("<h4 style=\"top:545px;left:20px;position:fixed;\">Events Active:</h4>");
			out.println("<input type=\"checkbox\" style=\"font-size:12px;top:560px;left:140px;position:fixed;\" name=\"eventsFlag\">");
			out.println("<input type=\"submit\" class=\"buttonStyle\" style=\"top:600px;left:8px;position:fixed;\" value=\"Save\"/>");
        		out.println("<input type=\"reset\" class=\"buttonStyle\" style=\"top:600px;left:140px;position:fixed;\" value=\"Clear\"/>");
			out.println("</form>");
			out.println("<a href=\"xcisusers?action=cancelEdit\" style=\"top:600px;left:272px;position:fixed;\"><button class=\"buttonStyle\">Cancel</button></a>");
			return true;
	
		}
		catch(Exception e)
                {
                        //Handle errors for Class.forName
                        e.printStackTrace();
                        return false;
                }
	}
	public Boolean listUsers(PrintWriter out, String action)
	{
		//System.out.println("listUsers");
                try
                {
			out.println("<div id=\"content\" style=\"position:absolute;top:210px;bottom:10px;left:5px;right:0px;overflow:auto;\">");
                        out.println("<br>");
                        out.println("<table style=\"border:1px solid white;border-collapse:collapse;\">");
                        out.println("<tr>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:175px;text-align:center;padding:2px;\">User&nbspName</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:175px;text-align:center;padding:2px;\">User&nbspID</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:175px;text-align:center;padding:2px;\">Role</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:175px;text-align:center;padding:2px;\">Email&nbspAddress</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:175px;text-align:center;padding:2px;\">Mobile&nbspNumber</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Updates&nbspActive</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Alarms&nbspActive</th>");
                        out.println("<th style=\"background-color:Navy;border:1px solid black;font-family: Arial; font-size: 10pt;color:white;width:75px;text-align:center;padding:2px;\">Events&nbspActive</th>");
                        out.println("</tr>");
			stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT userName, userID, role, email, mobile, updates,alarms,events from user order by userName";
                        //System.out.println("query:" + sql);
                        ResultSet rs = stmt.executeQuery(sql);
			while(rs.next())
                        {
				String userName = rs.getString("userName");
                                String userID = rs.getString("userID");
                                String role = rs.getString("role");
                                String email = rs.getString("email");
                                String mobile = rs.getString("mobile");
                                String updates = rs.getString("updates");
                                String alarms = rs.getString("alarms");
                                String events = rs.getString("events");
				//System.out.println("listUsers:" + userName + ":" + userID + ":" + role + ":" + email + ":" + mobile + ":" + updates + ": " + alarms + ":" + events);
				out.println("<tr style=\"font-family: Arial; font-size: 10pt;color:Black;text-align: center;\">");
				out.println("<td style=\"border:1px solid black;padding:5px;background-color:lightgrey;\"><b>" + userName + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + userID + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + role + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + email + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>+" + mobile + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + updates + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + alarms + "</b></td>");
                                out.println("<td style=\"border:1px solid black;padding:5px;background-color:#DEDEDE;\"><b>" + events + "</b></td>");
				out.println("<td><a href=\"xcisedituser?userID=" + userID + "\"><button class=\"buttonStyle5\">Edit</button></a></td>");
				out.println("<td><a href=\"xcisdeluser?userID=" + userID + "\"><button class=\"buttonStyle4\">Delete</button></a></td>");
				out.println("</tr>");
			}
			out.println("</table>");
			if (action.equals("passwordError"))
			{
				//System.out.println("Password mismatch");
				out.println("<br>");
				out.println("<h4>Password mismatch - user not created</h4>");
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
	public Boolean getUserDetails(PrintWriter out, String userID, String token)
	{
		//System.out.println("listUsers");
                try
                {
			stmt = dbcon.createStatement();
                        String sql;
                        sql = "SELECT userName, userID, role, email, mobile, updates,alarms,events from user where userID = ?";
                        System.out.println("query:" + sql);
			String username ="";
			String role="";
			String email="";
			String mobile="";
			String updates="";
			String alarms="";
			String events="";
                        PreparedStatement ps77 = dbcon.prepareStatement(sql);
                        stmt = ps77;
                        ps77.setString(1, String.valueOf((Object) userID));
                        ResultSet rs = ps77.executeQuery();
			while(rs.next())
                        {
				username = rs.getString("userName");
                                userID = rs.getString("userID");
                                role = rs.getString("role");
                                email = rs.getString("email");
                                mobile = rs.getString("mobile");
                                updates = rs.getString("updates");
                                alarms = rs.getString("alarms");
                                events = rs.getString("events");
			}
			JSONObject userdetails = new JSONObject();
			userdetails.put("username", username);
			userdetails.put("userID",userID);
			userdetails.put("role",role);
			userdetails.put("email",email);
			userdetails.put("mobile",mobile);
			userdetails.put("updates",updates);
			userdetails.put("alarms",alarms);
			userdetails.put("events",events);
			userdetails.put("token",token);

			JSONObject userData = new JSONObject();
			userData.put("userData", userdetails);
			
			out.print(userData.toString());
			// (removed: logged the session token)
			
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

