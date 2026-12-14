package xcispkg;

import java.io.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.apache.commons.io.IOUtils;
import org.json.*;

/**
 * Returns the gateway's RHMesh routing table as recorded by xcismeshserver
 * (tables mesh_route_snapshot and mesh_route).
 *
 * Request, all optional:
 *   GET  /xcismeshrouterest                  latest snapshot
 *   GET  /xcismeshrouterest?snapshotID=123   a given snapshot
 *   POST /xcismeshrouterest  {"snapshotID": 123}
 *
 * Response:
 *   {"snapshot": {"id":123,"taken":"2026-12-11 10:15:00","gateway":1,"route_count":4},
 *    "meshRoutes": [{"destination":25,"next_hop":25,"state":2,"state_name":"Valid","direct":true,
 *                    "destination_deviceID":"...","destination_name":"...","next_hop_name":"..."}]}
 *   "snapshot" is null when nothing has been recorded yet.
 */
public class XcisMeshRouteServletRest extends HttpServlet
{
  @Override
  public void doGet(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
  {
    System.out.println("XcisMeshRouteServletRest");
    Integer snapshotID = null;
    try
    {
      String param = request.getParameter("snapshotID");
      if (param != null && !param.isBlank())
      {
        snapshotID = Integer.valueOf(param.trim());
      }
      else
      {
        String jsonString = IOUtils.toString(request.getInputStream(), "UTF-8");
        if (jsonString != null && !jsonString.isBlank())
        {
          JSONObject obj = new JSONObject(jsonString);
          if (obj.has("snapshotID") && !obj.isNull("snapshotID"))
          {
            snapshotID = obj.getInt("snapshotID");
          }
        }
      }
    }
    catch (NumberFormatException | JSONException e)
    {
      response.setContentType("application/json");
      response.setStatus(400);
      response.getWriter().print("{\"error\":\"snapshotID must be a number\"}");
      return;
    }

    response.setContentType("application/json");
    PrintWriter out = response.getWriter();
    API api = new API();
    boolean ok = api.getMeshRoutesJSON(out, snapshotID);
    api.close();
    response.setStatus(ok ? 200 : 500);
    out.flush();
    out.close();
  }

  @Override
  public void doPost(HttpServletRequest request, HttpServletResponse response)
               throws IOException, ServletException
  {
    doGet(request, response);
  }
}