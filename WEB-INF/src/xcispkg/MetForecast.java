package xcispkg;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Weather forecast for Gauge AI from MET Norway's Locationforecast 2.0
 * (https://api.met.no, free including commercial use, CC BY 4.0: credit "MET Norway").
 *
 * Forecast points ("sites"): the farm's location from sysconfig (propertyLAT / propertyLONG /
 * propertyAltitude), plus any weather station with its own location more than SAME_SITE_KM
 * from the others; at most MAX_SITES. Stations without a location are taken to be at the farm.
 *
 * From MET's hourly forecast (about 2.5 days hourly, then 6-hourly to about 9 days) this works
 * out, as a short text block for Gauge:
 *   - the next 48 hours every 3 hours (temperature, humidity, Delta-T, wind, rain, cloud)
 *   - spraying windows (GRDC guide: Delta-T 2 to 8, wind 3 to 15 km/h, no rain that hour or the
 *     next 2, daylight) and still nights (surface inversion risk)
 *   - frost risk, hot days, and hot, dry and windy hours
 *   - each day's low, high, rain, strongest wind and conditions
 *   - how the day-ahead forecast compared with the site's weather stations over the last 3 days
 *     (forecast_hourly, see scripts_v3/create_table_forecast_hourly.sql)
 *
 * MET terms: requests carry USER_AGENT; each forecast is kept at least MIN_CACHE (3 hours
 * outside the Nordic countries) and until its Expires time, and refreshed with
 * If-Modified-Since. The last forecast is also saved to disk so a Tomcat restart doesn't
 * fetch again early, and so a gateway with patchy internet keeps a forecast.
 *
 * forecastBlock() never throws: it returns the last good forecast, or "" when there is none.
 *
 * Test from the command line:
 *   java -cp "classes:lib/*" xcispkg.MetForecast                  the farm, from the database
 *   java -cp "classes:lib/*" xcispkg.MetForecast -33.74 151.15 150  a given point (no database)
 *   java -cp "classes:lib/*" xcispkg.MetForecast -33.74 151.15 150 saved.json  from a saved reply
 */
public final class MetForecast
{
  static final String USER_AGENT = "XCIS-Gauge/1.0 https://xcis.com.au";
  private static final String URL = "https://api.met.no/weatherapi/locationforecast/2.0/complete";

  private static final double SAME_SITE_KM = 5;
  private static final int MAX_SITES = 3;
  private static final long MINUTE = 60_000L, HOUR = 60 * MINUTE;
  private static final long MIN_CACHE = 3 * HOUR;
  private static final long RETRY_AFTER_FAILURE = 15 * MINUTE;
  private static final long MAX_AGE = 48 * HOUR;
  private static final long SITES_TTL = 10 * MINUTE;
  private static final long BLOCK_TTL = 10 * MINUTE;
  private static final int TIMEOUT_S = 20;

  // Spraying (GRDC guide), frost and heat.
  static final double DELTA_T_MIN = 2, DELTA_T_MAX = 8;
  static final double WIND_MIN_KMH = 3, WIND_MAX_KMH = 15;
  static final double RAIN_MM = 0.2;
  static final int RAIN_FREE_HOURS_AFTER = 2;
  static final double FROST_LIKELY_C = 2, FROST_POSSIBLE_C = 4;
  static final double HOT_C = 35, VERY_HOT_C = 40;
  static final double FIRE_WEATHER_TEMP_C = 30, FIRE_WEATHER_RH = 20, FIRE_WEATHER_WIND_KMH = 30;

  private static final int TABLE_HOURS = 48, TABLE_STEP = 3;

  // Station comparison.
  private static final int STORE_LEAD_MIN_H = 12, STORE_LEAD_MAX_H = 36;
  private static final int KEEP_DAYS = 14;
  private static final int COMPARE_DAYS = 3;
  private static final int COMPARE_MIN_HOURS = 12;

  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
  private static final String[] COMPASS = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
                                           "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};

  /** A forecast point and the weather stations taken to be there. */
  static final class Site
  {
    final String name;           // "the farm", or the first station's name
    final double lat, lon;       // rounded to 4 decimals, as MET asks
    final Integer altitude;      // metres, or null
    final List<String[]> stations = new ArrayList<>();   // {deviceID, deviceName}
    Site(String name, double lat, double lon, Integer altitude)
    { this.name = name; this.lat = round4(lat); this.lon = round4(lon); this.altitude = altitude; }
    String key() { return String.format(Locale.ROOT, "%.4f_%.4f_%s", lat, lon, altitude == null ? "" : altitude); }
  }

  /** One time step of MET's forecast. */
  static final class Step
  {
    Instant time;
    Double temp, rh, dew, windMs, windDir, cloud, pressureSea;
    Double rain1, rain6, tmin6, tmax6;   // next_1_hours / next_6_hours
    String sym1, sym6;
    double windKmh() { return windMs == null ? Double.NaN : windMs * 3.6; }
  }

  /** A fetched forecast. */
  static final class Forecast
  {
    String url, lastModified, body;
    long fetchedAt, nextFetchAt;
    Instant updatedAt;
    List<Step> steps;
  }

  private static final HttpClient HTTP = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(TIMEOUT_S)).followRedirects(HttpClient.Redirect.NORMAL).build();

  private static List<Site> sites;
  private static long sitesExpireAt;
  private static final Map<String, Forecast> forecasts = new HashMap<>();
  private static final Map<String, Long> retryAt = new HashMap<>();
  private static String cachedBlock;
  private static long cachedBlockUntil;

  private MetForecast() { }

  // ---------------------------------------------------------------- public

  /** The <weather_forecast> block for the property, or "" when there is none. */
  public static synchronized String forecastBlock()
  {
    long now = System.currentTimeMillis();
    try {
      List<Site> list = sites();
      boolean refreshDue = false;
      for (Site s : list) {
        Forecast f = forecasts.get(s.key());
        if (f == null || now >= f.nextFetchAt) refreshDue = true;
      }
      if (cachedBlock != null && now < cachedBlockUntil && !refreshDue) return cachedBlock;
      cachedBlock = forecastBlock(list, now, true);
    } catch (Exception e) {
      System.out.println("MetForecast: " + e);
      if (cachedBlock == null) cachedBlock = "";
    }
    cachedBlockUntil = now + BLOCK_TTL;
    return cachedBlock;
  }

  // ---------------------------------------------------------------- sites

  private static List<Site> sites() throws Exception
  {
    long now = System.currentTimeMillis();
    if (sites != null && now < sitesExpireAt) return sites;
    List<Site> list = new ArrayList<>();
    try (Connection conn = Db.connect(); Statement st = conn.createStatement()) {
      Integer farmAlt = null;
      Site farm = null;
      try (ResultSet rs = st.executeQuery("SELECT propertyLAT, propertyLONG, propertyAltitude FROM sysconfig LIMIT 1")) {
        if (rs.next()) {
          farmAlt = intOrNull(rs, "propertyAltitude");
          double[] p = point(rs.getString("propertyLAT"), rs.getString("propertyLONG"));
          if (p != null) { farm = new Site("the farm", p[0], p[1], farmAlt); list.add(farm); }
        }
      }
      try (ResultSet rs = st.executeQuery(
          "SELECT deviceID, deviceName, deviceLAT, deviceLONG, deviceAltitude FROM device"
          + " WHERE deviceType = 'WSTN' ORDER BY deviceName")) {
        while (rs.next()) {
          String[] station = {rs.getString("deviceID"), rs.getString("deviceName")};
          Integer alt = intOrNull(rs, "deviceAltitude");
          double[] p = point(rs.getString("deviceLAT"), rs.getString("deviceLONG"));
          if (p == null) {                       // no location: taken to be at the farm
            if (farm != null) farm.stations.add(station);
            continue;
          }
          Site near = null;
          for (Site s : list) if (km(s.lat, s.lon, p[0], p[1]) <= SAME_SITE_KM) { near = s; break; }
          if (near != null) near.stations.add(station);
          else if (list.size() < MAX_SITES) {
            Site s = new Site(station[1], p[0], p[1], alt != null ? alt : farmAlt);
            s.stations.add(station);
            list.add(s);
          }
        }
      }
    }
    sites = list;
    sitesExpireAt = now + SITES_TTL;
    return sites;
  }

  // ---------------------------------------------------------------- fetch and cache

  /** The forecast for a site: from memory, disk or MET. null when there is none. */
  private static Forecast forecast(Site s, long now, boolean store)
  {
    String key = s.key();
    Forecast f = forecasts.get(key);
    if (f == null) {
      f = loadSaved(s);
      if (f != null) forecasts.put(key, f);
    }
    if ((f == null || now >= f.nextFetchAt) && now >= retryAt.getOrDefault(key, 0L)) {
      try {
        Forecast fresh = fetch(s, f, now);
        if (fresh != f && store) storeDayAhead(s, fresh);
        f = fresh;
        forecasts.put(key, f);
        save(s, f);
      } catch (Exception e) {
        System.out.println("MetForecast: fetch failed for " + s.name + ": " + e);
        retryAt.put(key, now + RETRY_AFTER_FAILURE);
      }
    }
    if (f != null && now - f.fetchedAt > MAX_AGE) return null;
    return f;
  }

  private static String url(Site s)
  {
    return String.format(Locale.ROOT, "%s?lat=%.4f&lon=%.4f", URL, s.lat, s.lon)
        + (s.altitude == null ? "" : "&altitude=" + s.altitude);
  }

  /** Fetches from MET; returns old (with new times) on 304 Not Modified. */
  static Forecast fetch(Site s, Forecast old, long now) throws Exception
  {
    String url = url(s);
    HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(TIMEOUT_S))
        .header("User-Agent", USER_AGENT)
        .header("Accept-Encoding", "gzip");
    if (old != null && old.lastModified != null && url.equals(old.url)) req.header("If-Modified-Since", old.lastModified);
    HttpResponse<InputStream> r = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofInputStream());

    long expires = now + 30 * MINUTE;
    Optional<String> exp = r.headers().firstValue("Expires");
    if (exp.isPresent()) {
      try { expires = ZonedDateTime.parse(exp.get(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli(); }
      catch (Exception ignored) { }
    }
    long next = Math.max(expires, now + MIN_CACHE);

    int code = r.statusCode();
    if (code == 304 && old != null) {
      try (InputStream in = r.body()) { in.readAllBytes(); }
      old.fetchedAt = now;
      old.nextFetchAt = next;
      System.out.println("MetForecast: " + s.name + " not modified, next fetch in "
          + (next - now) / MINUTE + " min");
      return old;
    }
    byte[] bytes;
    try (InputStream in = r.body()) {
      InputStream body = "gzip".equalsIgnoreCase(r.headers().firstValue("Content-Encoding").orElse(""))
          ? new GZIPInputStream(in) : in;
      bytes = body.readAllBytes();
    }
    if (code == 203) System.out.println("MetForecast: MET says this product version is deprecated (HTTP 203)");
    if (code != 200 && code != 203) throw new IOException("HTTP " + code);

    Forecast f = parse(new String(bytes, StandardCharsets.UTF_8));
    f.url = url;
    f.lastModified = r.headers().firstValue("Last-Modified").orElse(null);
    f.fetchedAt = now;
    f.nextFetchAt = next;
    System.out.println("MetForecast: loaded " + s.name + ", " + f.steps.size() + " steps, updated "
        + f.updatedAt + ", next fetch in " + (next - now) / MINUTE + " min");
    return f;
  }

  static Forecast parse(String body)
  {
    JSONObject props = new JSONObject(body).getJSONObject("properties");
    Forecast f = new Forecast();
    f.body = body;
    f.updatedAt = Instant.parse(props.getJSONObject("meta").getString("updated_at"));
    f.steps = new ArrayList<>();
    JSONArray ts = props.getJSONArray("timeseries");
    for (int i = 0; i < ts.length(); i++) {
      JSONObject t = ts.getJSONObject(i);
      JSONObject data = t.getJSONObject("data");
      JSONObject d = data.getJSONObject("instant").optJSONObject("details");
      if (d == null) continue;
      Step s = new Step();
      s.time = Instant.parse(t.getString("time"));
      s.temp = num(d, "air_temperature");
      s.rh = num(d, "relative_humidity");
      s.dew = num(d, "dew_point_temperature");
      s.windMs = num(d, "wind_speed");
      s.windDir = num(d, "wind_from_direction");
      s.cloud = num(d, "cloud_area_fraction");
      s.pressureSea = num(d, "air_pressure_at_sea_level");
      JSONObject n1 = data.optJSONObject("next_1_hours");
      if (n1 != null) {
        s.rain1 = num(n1.optJSONObject("details"), "precipitation_amount");
        s.sym1 = symbol(n1);
      }
      JSONObject n6 = data.optJSONObject("next_6_hours");
      if (n6 != null) {
        JSONObject d6 = n6.optJSONObject("details");
        s.rain6 = num(d6, "precipitation_amount");
        s.tmin6 = num(d6, "air_temperature_min");
        s.tmax6 = num(d6, "air_temperature_max");
        s.sym6 = symbol(n6);
      }
      f.steps.add(s);
    }
    return f;
  }

  private static Path savedPath(Site s)
  {
    String base = System.getProperty("catalina.base");
    Path dir = base != null ? Paths.get(base, "temp") : Paths.get(System.getProperty("java.io.tmpdir"));
    return dir.resolve("met-forecast-" + s.key() + ".json");
  }

  private static void save(Site s, Forecast f)
  {
    try {
      JSONObject o = new JSONObject()
          .put("url", f.url).put("lastModified", f.lastModified == null ? "" : f.lastModified)
          .put("fetchedAt", f.fetchedAt).put("nextFetchAt", f.nextFetchAt).put("body", f.body);
      Path p = savedPath(s), tmp = p.resolveSibling(p.getFileName() + ".tmp");
      Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
      Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    } catch (Exception e) {
      System.out.println("MetForecast: could not save the forecast: " + e);
    }
  }

  private static Forecast loadSaved(Site s)
  {
    Path p = savedPath(s);
    if (!Files.isRegularFile(p)) return null;
    try {
      JSONObject o = new JSONObject(Files.readString(p, StandardCharsets.UTF_8));
      Forecast f = parse(o.getString("body"));
      f.url = o.optString("url", null);
      f.lastModified = o.optString("lastModified", "").isEmpty() ? null : o.getString("lastModified");
      f.fetchedAt = o.getLong("fetchedAt");
      f.nextFetchAt = o.getLong("nextFetchAt");
      return f;
    } catch (Exception e) {
      System.out.println("MetForecast: ignoring saved forecast " + p.getFileName() + ": " + e);
      return null;
    }
  }

  // ---------------------------------------------------------------- the block

  static String forecastBlock(List<Site> list, long now, boolean useDb)
  {
    ZoneId zone = ZoneId.systemDefault();
    StringBuilder b = new StringBuilder("<weather_forecast>\n");
    if (list.isEmpty()) {
      b.append("No forecast: the farm's location isn't set. It is set on the Configuration page"
          + " (property latitude and longitude), or on a weather station's settings.\n");
      return b.append("</weather_forecast>").toString();
    }
    b.append("Source: MET Norway Locationforecast, a computer-model forecast for the exact"
        + " location below (not a Bureau of Meteorology forecast). Credit when quoting it:"
        + " \"Forecast data: MET Norway\".\n")
     .append("Times are local (").append(zone.getId()).append("). Wind is where it blows from, in km/h"
        + " (10 m above ground, no gusts). Delta-T is worked out from the forecast temperature,"
        + " humidity and pressure. No chance-of-rain figure: rain is the forecast amount.\n");
    int shown = 0;
    for (Site s : list) {
      Forecast f = forecast(s, now, useDb);
      b.append('\n').append("Forecast for ").append(s.name).append(String.format(Locale.ROOT, " (%.4f, %.4f", s.lat, s.lon))
       .append(s.altitude == null ? "" : ", " + s.altitude + " m").append(")");
      if (!s.stations.isEmpty()) {
        List<String> names = new ArrayList<>();
        for (String[] st : s.stations) names.add(st[1]);
        b.append("; weather stations here: ").append(String.join(", ", names));
      }
      b.append(".\n");
      if (f == null) { b.append("Not available right now (MET Norway couldn't be reached).\n"); continue; }
      b.append(siteForecast(s, f, Instant.ofEpochMilli(now), zone));
      if (useDb) b.append(comparison(s, zone));
      shown++;
    }
    b.append("</weather_forecast>");
    return shown == 0 && list.size() > 0 && cachedBlock != null && !cachedBlock.isEmpty()
        ? cachedBlock : b.toString();
  }

  static String siteForecast(Site site, Forecast f, Instant now, ZoneId zone)
  {
    StringBuilder b = new StringBuilder();
    b.append("Issued ").append(time(f.updatedAt, zone, true)).append(".\n");

    // Steps from the current hour on.
    Instant from = now.truncatedTo(ChronoUnit.HOURS);
    List<Step> steps = new ArrayList<>();
    for (Step s : f.steps) if (!s.time.isBefore(from)) steps.add(s);
    if (steps.isEmpty()) return b.append("The saved forecast has run out.\n").toString();

    // Hourly part: consecutive steps with next_1_hours.
    List<Step> hourly = new ArrayList<>();
    for (Step s : steps) { if (s.rain1 == null && s.sym1 == null) break; hourly.add(s); }

    // Next 48 hours, every 3 hours.
    b.append("\nNext ").append(TABLE_HOURS).append(" hours, every ").append(TABLE_STEP).append(" hours:\n");
    Instant end = from.plus(TABLE_HOURS, ChronoUnit.HOURS);
    for (int i = 0; i < hourly.size(); i += TABLE_STEP) {
      Step s = hourly.get(i);
      if (s.time.isAfter(end)) break;
      double rain = 0;
      for (int j = i; j < Math.min(i + TABLE_STEP, hourly.size()); j++) rain += nz(hourly.get(j).rain1);
      b.append(time(s.time, zone, true)).append(": ").append(c0(s.temp))
       .append(", humidity ").append(pct(s.rh))
       .append(", Delta-T ").append(d1(deltaT(s, site)))
       .append(", wind ").append(wind(s))
       .append(", rain ").append(mm(rain)).append(" mm in ").append(TABLE_STEP).append(" h")
       .append(", cloud ").append(pct(s.cloud))
       .append(isDay(s.time, site) ? "" : ", dark")
       .append('\n');
    }

    b.append(spraying(site, hourly, zone));
    b.append(frostAndHeat(site, steps, hourly, zone));
    b.append(daily(site, steps, now, zone));
    return b.toString();
  }

  /** Spraying windows and still (inversion-risk) nights, from the hourly part. */
  static String spraying(Site site, List<Step> hourly, ZoneId zone)
  {
    StringBuilder b = new StringBuilder();
    if (hourly.size() < 2) return "";
    Instant hourlyEnd = hourly.get(hourly.size() - 1).time;
    b.append("\nSpraying windows (GRDC guide: Delta-T ").append(fmt(DELTA_T_MIN)).append(" to ").append(fmt(DELTA_T_MAX))
     .append(", wind ").append(fmt(WIND_MIN_KMH)).append(" to ").append(fmt(WIND_MAX_KMH))
     .append(" km/h, no rain that hour or the next ").append(RAIN_FREE_HOURS_AFTER)
     .append(", daylight), worked out until ").append(time(hourlyEnd, zone, true))
     .append(" when the hourly forecast ends:\n");

    // Each hour [i, i+1) in daylight: passes, or the reason it fails.
    Map<LocalDate, int[]> reasons = new LinkedHashMap<>();   // per day: too still, too windy, delta-T low, delta-T high, rain
    Map<LocalDate, Boolean> dayHasWindow = new LinkedHashMap<>();
    List<int[]> windows = new ArrayList<>();
    int start = -1;
    for (int i = 0; i + 1 < hourly.size(); i++) {
      Step a = hourly.get(i), z = hourly.get(i + 1);
      Instant mid = a.time.plus(30, ChronoUnit.MINUTES);
      boolean day = isDay(mid, site);
      LocalDate date = LocalDateTime.ofInstant(a.time, zone).toLocalDate();
      boolean ok = false;
      if (day) {
        reasons.computeIfAbsent(date, k -> new int[5]);
        dayHasWindow.putIfAbsent(date, false);
        Double dtA = deltaT(a, site), dtZ = deltaT(z, site);
        double wA = a.windKmh(), wZ = z.windKmh();
        boolean rain = false;
        for (int j = i; j <= Math.min(i + RAIN_FREE_HOURS_AFTER, hourly.size() - 1); j++)
          if (nz(hourly.get(j).rain1) >= RAIN_MM) rain = true;
        int[] r = reasons.get(date);
        if (rain) r[4]++;
        else if (Double.isNaN(wA) || Double.isNaN(wZ) || dtA == null || dtZ == null) { }
        else if (Math.min(wA, wZ) < WIND_MIN_KMH) r[0]++;
        else if (Math.max(wA, wZ) > WIND_MAX_KMH) r[1]++;
        else if (Math.min(dtA, dtZ) < DELTA_T_MIN) r[2]++;
        else if (Math.max(dtA, dtZ) > DELTA_T_MAX) r[3]++;
        else ok = true;
      }
      if (ok) { if (start < 0) start = i; dayHasWindow.put(date, true); }
      if (!ok && start >= 0) { windows.add(new int[]{start, i}); start = -1; }
    }
    if (start >= 0) windows.add(new int[]{start, hourly.size() - 1});

    for (int[] w : windows) {
      double dtMin = 99, dtMax = -99, wMin = 999, wMax = -1;
      Map<String, Integer> dirs = new HashMap<>();
      for (int j = w[0]; j <= w[1]; j++) {
        Step s = hourly.get(j);
        Double dt = deltaT(s, site);
        if (dt != null) { dtMin = Math.min(dtMin, dt); dtMax = Math.max(dtMax, dt); }
        wMin = Math.min(wMin, s.windKmh()); wMax = Math.max(wMax, s.windKmh());
        if (s.windDir != null) dirs.merge(compass(s.windDir), 1, Integer::sum);
      }
      String dir = dirs.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
      b.append(time(hourly.get(w[0]).time, zone, true)).append(" to ").append(time(hourly.get(w[1]).time, zone, false))
       .append(": Delta-T ").append(range(dtMin, dtMax, 1)).append(", wind ").append(dir.isEmpty() ? "" : dir + " ")
       .append(range(wMin, wMax, 0)).append(" km/h\n");
    }
    String[] why = {"too still (wind under " + fmt(WIND_MIN_KMH) + " km/h)", "too windy (over " + fmt(WIND_MAX_KMH) + " km/h)",
                    "Delta-T under " + fmt(DELTA_T_MIN), "Delta-T over " + fmt(DELTA_T_MAX), "rain"};
    for (Map.Entry<LocalDate, Boolean> e : dayHasWindow.entrySet()) {
      if (e.getValue()) continue;
      int[] r = reasons.get(e.getKey());
      List<String> parts = new ArrayList<>();
      Integer[] order = {0, 1, 2, 3, 4};
      Arrays.sort(order, (x, y) -> r[y] - r[x]);
      for (int k : order) if (r[k] > 0 && parts.size() < 2) parts.add(why[k]);
      b.append(DAY.format(e.getKey())).append(": no spraying window in daylight")
       .append(parts.isEmpty() ? "" : ", mostly " + String.join(", then ", parts)).append('\n');
    }

    // Still nights: wind under WIND_MIN_KMH in the dark, 2 hours or more.
    List<String> still = new ArrayList<>();
    int s0 = -1;
    for (int i = 0; i <= hourly.size(); i++) {
      boolean calm = i < hourly.size() && !isDay(hourly.get(i).time, site)
          && hourly.get(i).windKmh() < WIND_MIN_KMH;
      if (calm && s0 < 0) s0 = i;
      if (!calm && s0 >= 0) {
        if (i - s0 >= 2) {
          double cloud = 0; int n = 0;
          for (int j = s0; j < i; j++) if (hourly.get(j).cloud != null) { cloud += hourly.get(j).cloud; n++; }
          still.add(time(hourly.get(s0).time, zone, true) + " to " + time(hourly.get(i - 1).time, zone, false)
              + (n > 0 && cloud / n < 30 ? " (clear, so a strong inversion is likely)" : ""));
        }
        s0 = -1;
      }
    }
    if (!still.isEmpty()) {
      b.append("Still in the dark (wind under ").append(fmt(WIND_MIN_KMH))
       .append(" km/h), surface inversion risk: don't spray, drift can travel far:\n");
      for (String s : still) b.append(s).append('\n');
    }
    return b.toString();
  }

  /** Frost risk each night, hot days, and hot, dry and windy hours. */
  static String frostAndHeat(Site site, List<Step> steps, List<Step> hourly, ZoneId zone)
  {
    StringBuilder b = new StringBuilder("\n");
    // Nights: 6 pm to 9 am, named by the evening's date.
    Map<LocalDate, Double> nightMin = new LinkedHashMap<>();
    Map<LocalDate, Double> nightDew = new HashMap<>();
    for (Step s : steps) {
      for (int k = 0; k < (s.tmin6 != null && s.rain1 == null ? 2 : 1); k++) {
        // k = 0: the instant value; k = 1: the 6-hour minimum (6-hourly part only).
        Double t = k == 0 ? s.temp : s.tmin6;
        Instant at = k == 0 ? s.time : s.time.plus(3, ChronoUnit.HOURS);
        if (t == null) continue;
        LocalDateTime lt = LocalDateTime.ofInstant(at, zone);
        int h = lt.getHour();
        if (h < 18 && h >= 9) continue;
        LocalDate night = h >= 18 ? lt.toLocalDate() : lt.toLocalDate().minusDays(1);
        if (!nightMin.containsKey(night) || t < nightMin.get(night)) {
          nightMin.put(night, t);
          if (s.dew != null) nightDew.put(night, s.dew);
        }
      }
    }
    List<String> frost = new ArrayList<>();
    LocalDate coldest = null;
    for (Map.Entry<LocalDate, Double> e : nightMin.entrySet()) {
      if (coldest == null || e.getValue() < nightMin.get(coldest)) coldest = e.getKey();
      if (e.getValue() <= FROST_POSSIBLE_C) {
        Double dew = nightDew.get(e.getKey());
        frost.add("Night of " + DAY.format(e.getKey()) + ": low " + c1(e.getValue())
            + (dew == null ? "" : ", dew point " + c1(dew))
            + (e.getValue() <= FROST_LIKELY_C ? ": frost likely" : ": frost possible"));
      }
    }
    if (frost.isEmpty())
      b.append("Frost: none forecast").append(coldest == null ? "" : "; coldest night " + DAY.format(coldest)
          + ", low " + c0(nightMin.get(coldest))).append(".\n");
    else {
      b.append("Frost (low ").append(fmt(FROST_LIKELY_C)).append("°C or below likely, up to ")
       .append(fmt(FROST_POSSIBLE_C)).append("°C possible; ground frost can form when the air is a few degrees above 0):\n");
      for (String s : frost) b.append(s).append('\n');
    }

    // Hot days.
    Map<LocalDate, Double> dayMax = new LinkedHashMap<>();
    for (Step s : steps) {
      LocalDate d = LocalDateTime.ofInstant(s.time, zone).toLocalDate();
      if (s.temp != null) dayMax.merge(d, s.temp, Math::max);
      if (s.tmax6 != null && s.rain1 == null) dayMax.merge(LocalDateTime.ofInstant(s.time.plus(3, ChronoUnit.HOURS), zone).toLocalDate(), s.tmax6, Math::max);
    }
    List<String> hot = new ArrayList<>();
    for (Map.Entry<LocalDate, Double> e : dayMax.entrySet())
      if (e.getValue() >= HOT_C)
        hot.add(DAY.format(e.getKey()) + ": high " + c0(e.getValue()) + (e.getValue() >= VERY_HOT_C ? " (very hot)" : " (hot)"));
    if (hot.isEmpty()) b.append("Heat: no days of ").append(fmt(HOT_C)).append("°C or more forecast.\n");
    else { b.append("Hot days:\n"); for (String s : hot) b.append(s).append('\n'); }

    // Hot, dry and windy hours (hourly part).
    List<String> fire = new ArrayList<>();
    LocalDate last = null;
    for (Step s : hourly) {
      if (s.temp == null || s.rh == null || s.windMs == null) continue;
      if (s.temp >= FIRE_WEATHER_TEMP_C && s.rh <= FIRE_WEATHER_RH && s.windKmh() >= FIRE_WEATHER_WIND_KMH) {
        LocalDate d = LocalDateTime.ofInstant(s.time, zone).toLocalDate();
        if (!d.equals(last)) fire.add(time(s.time, zone, true) + ": " + c0(s.temp) + ", humidity " + pct(s.rh) + ", wind " + wind(s));
        last = d;
      }
    }
    if (!fire.isEmpty()) {
      b.append("Hot, dry and windy (").append(fmt(FIRE_WEATHER_TEMP_C)).append("°C or more, humidity ")
       .append(fmt(FIRE_WEATHER_RH)).append("% or less, wind ").append(fmt(FIRE_WEATHER_WIND_KMH))
       .append(" km/h or more; not an official fire danger rating, check the Bureau of Meteorology and the fire service):\n");
      for (String s : fire) b.append(s).append('\n');
    }
    return b.toString();
  }

  /** Each day: low, high, rain, strongest wind, conditions. */
  static String daily(Site site, List<Step> steps, Instant now, ZoneId zone)
  {
    final class Day { double min = 99, max = -99, rain, wind = -1, hours; String windDir = ""; Map<String, Double> sym = new HashMap<>(); }
    Map<LocalDate, Day> days = new LinkedHashMap<>();
    Instant covered = Instant.MIN;
    for (Step s : steps) {
      LocalDate d = LocalDateTime.ofInstant(s.time, zone).toLocalDate();
      Day day = days.computeIfAbsent(d, k -> new Day());
      if (s.temp != null) { day.min = Math.min(day.min, s.temp); day.max = Math.max(day.max, s.temp); }
      if (s.windMs != null && s.windKmh() > day.wind) { day.wind = s.windKmh(); day.windDir = s.windDir == null ? "" : compass(s.windDir); }
      if (s.rain1 != null || s.sym1 != null) {
        day.rain += nz(s.rain1); day.hours += 1;
        covered = s.time.plus(1, ChronoUnit.HOURS);
        if (s.sym1 != null && isDay(s.time.plus(30, ChronoUnit.MINUTES), site)) day.sym.merge(s.sym1, 1.0, Double::sum);
      } else if (s.rain6 != null || s.sym6 != null || s.tmin6 != null) {
        if (s.time.isBefore(covered)) continue;
        // A 6-hour period counts for the day it is mostly in.
        LocalDate pd = LocalDateTime.ofInstant(s.time.plus(3, ChronoUnit.HOURS), zone).toLocalDate();
        Day p = days.computeIfAbsent(pd, k -> new Day());
        p.rain += nz(s.rain6); p.hours += 6;
        if (s.tmin6 != null) p.min = Math.min(p.min, s.tmin6);
        if (s.tmax6 != null) p.max = Math.max(p.max, s.tmax6);
        if (s.sym6 != null && isDay(s.time.plus(3, ChronoUnit.HOURS), site)) p.sym.merge(s.sym6, 6.0, Double::sum);
        covered = s.time.plus(6, ChronoUnit.HOURS);
      }
    }
    LocalDate today = LocalDateTime.ofInstant(now, zone).toLocalDate();
    StringBuilder b = new StringBuilder("\nDaily:\n");
    for (Map.Entry<LocalDate, Day> e : days.entrySet()) {
      Day day = e.getValue();
      boolean isToday = e.getKey().equals(today);
      if (!isToday && day.hours < 18) continue;     // part day at the end of the forecast
      if (day.max < -90) continue;
      String sym = day.sym.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
      b.append(DAY.format(e.getKey())).append(isToday ? " (rest of today)" : "").append(": ")
       .append(Math.round(day.min)).append(" to ").append(c0(day.max))
       .append(", rain ").append(mm(day.rain)).append(" mm")
       .append(day.wind < 0 ? "" : ", wind up to " + Math.round(day.wind) + " km/h" + (day.windDir.isEmpty() ? "" : " " + day.windDir))
       .append(sym == null ? "" : ", " + words(sym))
       .append('\n');
    }
    return b.toString();
  }

  // ---------------------------------------------------------------- station comparison

  /** Saves the hours STORE_LEAD_MIN_H to STORE_LEAD_MAX_H ahead, to compare with the stations later. */
  private static void storeDayAhead(Site site, Forecast f)
  {
    if (site.stations.isEmpty()) return;
    ZoneId zone = ZoneId.systemDefault();
    String sql = "INSERT INTO forecast_hourly (siteLAT, siteLONG, forecastFor, issuedAt, temperature, humidity, windKmh, rainMM)"
        + " VALUES (?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE issuedAt=VALUES(issuedAt), temperature=VALUES(temperature),"
        + " humidity=VALUES(humidity), windKmh=VALUES(windKmh), rainMM=VALUES(rainMM)";
    int n = 0;
    try (Connection conn = Db.connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
      for (Step s : f.steps) {
        if (s.rain1 == null && s.sym1 == null) break;
        long lead = Duration.between(f.updatedAt, s.time).toHours();
        if (lead < STORE_LEAD_MIN_H || lead > STORE_LEAD_MAX_H) continue;
        ps.setDouble(1, site.lat);
        ps.setDouble(2, site.lon);
        ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.ofInstant(s.time, zone)));
        ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.ofInstant(f.updatedAt, zone)));
        setOrNull(ps, 5, s.temp);
        setOrNull(ps, 6, s.rh);
        setOrNull(ps, 7, s.windMs == null ? null : s.windKmh());
        setOrNull(ps, 8, s.rain1);
        ps.addBatch();
        n++;
      }
      ps.executeBatch();
      try (Statement st = conn.createStatement()) {
        st.executeUpdate("DELETE FROM forecast_hourly WHERE forecastFor < NOW() - INTERVAL " + KEEP_DAYS + " DAY");
      }
      System.out.println("MetForecast: saved " + n + " day-ahead hours for " + site.name);
    } catch (Exception e) {
      System.out.println("MetForecast: could not save day-ahead hours: " + e);
    }
  }

  /** How the day-ahead forecast compared with each station at the site over the last COMPARE_DAYS days. */
  private static String comparison(Site site, ZoneId zone)
  {
    if (site.stations.isEmpty()) return "";
    StringBuilder b = new StringBuilder("\nDay-ahead forecast compared with this site's weather stations, last "
        + COMPARE_DAYS + " days (forecast minus measured; hourly averages of the readings):\n");
    LocalDateTime since = LocalDateTime.now(zone).truncatedTo(ChronoUnit.HOURS).minusDays(COMPARE_DAYS);
    try (Connection conn = Db.connect()) {
      Map<LocalDateTime, double[]> fc = new HashMap<>();
      try (PreparedStatement ps = conn.prepareStatement(
          "SELECT forecastFor, temperature, humidity FROM forecast_hourly WHERE siteLAT = ? AND siteLONG = ?"
          + " AND forecastFor >= ? AND forecastFor < NOW()")) {
        ps.setDouble(1, site.lat);
        ps.setDouble(2, site.lon);
        ps.setTimestamp(3, Timestamp.valueOf(since));
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) fc.put(rs.getTimestamp(1).toLocalDateTime(),
              new double[]{dbl(rs, 2), dbl(rs, 3)});
        }
      }
      for (String[] station : site.stations) {
        Map<LocalDateTime, double[]> meas = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(
            "SELECT DATE_FORMAT(deviceStatusDate + INTERVAL 30 MINUTE, '%Y-%m-%d %H:00:00') AS h,"
            + " AVG(temperature), AVG(NULLIF(humidity, 0)) FROM weather_history"
            + " WHERE deviceID = ? AND deviceStatusDate >= ? AND temperature IS NOT NULL GROUP BY h")) {
          ps.setString(1, station[0]);
          ps.setTimestamp(2, Timestamp.valueOf(since.minusMinutes(30)));
          try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) meas.put(LocalDateTime.parse(rs.getString(1).replace(' ', 'T')),
                new double[]{dbl(rs, 2), dbl(rs, 3)});
          }
        }
        b.append(station[1]).append(": ").append(compare(fc, meas)).append('\n');
      }
    } catch (Exception e) {
      System.out.println("MetForecast: comparison failed: " + e);
      return "";
    }
    return b.toString();
  }

  /** The comparison sentence for one station, from forecast and measured {temp, humidity} by local hour. */
  static String compare(Map<LocalDateTime, double[]> fc, Map<LocalDateTime, double[]> meas)
  {
    double tSum = 0, tAbs = 0, hSum = 0; int tn = 0, hn = 0;
    Map<LocalDate, double[]> lows = new TreeMap<>();   // {forecast min, measured min, hours}
    for (Map.Entry<LocalDateTime, double[]> e : fc.entrySet()) {
      double[] m = meas.get(e.getKey()), f = e.getValue();
      if (m == null) continue;
      if (!Double.isNaN(f[0]) && !Double.isNaN(m[0])) {
        double d = f[0] - m[0]; tSum += d; tAbs += Math.abs(d); tn++;
        int h = e.getKey().getHour();
        if (h <= 8) {
          double[] l = lows.computeIfAbsent(e.getKey().toLocalDate(), k -> new double[]{99, 99, 0});
          l[0] = Math.min(l[0], f[0]); l[1] = Math.min(l[1], m[0]); l[2]++;
        }
      }
      if (!Double.isNaN(f[1]) && !Double.isNaN(m[1])) { hSum += f[1] - m[1]; hn++; }
    }
    if (tn < COMPARE_MIN_HOURS)
      return "not enough saved forecasts to compare yet (" + tn + " hours; it needs " + COMPARE_MIN_HOURS
          + ", which takes a day or two after forecasts start being saved)";
    StringBuilder b = new StringBuilder(tn + " hours compared: temperature " + signed(tSum / tn, "°C")
        + " on average (typical miss " + String.format(Locale.ROOT, "%.1f", tAbs / tn) + "°C)");
    double lSum = 0; int ln = 0;
    for (double[] l : lows.values()) if (l[2] >= 6) { lSum += l[0] - l[1]; ln++; }
    if (ln > 0) b.append("; overnight lows ").append(signed(lSum / ln, "°C")).append(" (").append(ln).append(ln == 1 ? " night)" : " nights)");
    if (hn >= COMPARE_MIN_HOURS) b.append("; humidity ").append(signed(hSum / hn, "%"));
    return b.toString();
  }

  private static String signed(double v, String unit)
  {
    if (Math.abs(v) < 0.5) return "about right (" + String.format(Locale.ROOT, "%+.1f", v) + unit + ")";
    return String.format(Locale.ROOT, "%+.1f", v) + unit + (v > 0 ? " (forecast too high)" : " (forecast too low)");
  }

  // ---------------------------------------------------------------- helpers

  /** Delta-T at a step, with the pressure at the site's altitude. */
  static Double deltaT(Step s, Site site)
  {
    if (s.temp == null || s.rh == null) return null;
    Double p = s.pressureSea;
    if (p != null && site.altitude != null) p = p * Math.pow(1 - site.altitude / 44330.0, 5.255);
    return NotificationMetrics.deltaT(s.temp, s.rh, p);
  }

  /** The sun's elevation in degrees (NOAA approximation, good to about a degree). */
  static double sunElevation(Instant t, double lat, double lon)
  {
    double n = t.toEpochMilli() / 86_400_000.0 + 2440587.5 - 2451545.0;
    double g = Math.toRadians(norm(357.528 + 0.9856003 * n));
    double lambda = Math.toRadians(norm(280.460 + 0.9856474 * n) + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g));
    double eps = Math.toRadians(23.439 - 0.0000004 * n);
    double ra = Math.atan2(Math.cos(eps) * Math.sin(lambda), Math.cos(lambda));
    double dec = Math.asin(Math.sin(eps) * Math.sin(lambda));
    double ha = Math.toRadians(norm(280.46061837 + 360.98564736629 * n) + lon) - ra;
    double la = Math.toRadians(lat);
    return Math.toDegrees(Math.asin(Math.sin(la) * Math.sin(dec) + Math.cos(la) * Math.cos(dec) * Math.cos(ha)));
  }

  private static boolean isDay(Instant t, Site s) { return sunElevation(t, s.lat, s.lon) > 0; }

  private static double norm(double deg) { return ((deg % 360) + 360) % 360; }

  /** "Sun 3 Jan 6 am", or just "6 am" / "midnight". */
  static String time(Instant t, ZoneId zone, boolean withDay)
  {
    LocalDateTime lt = LocalDateTime.ofInstant(t, zone);
    int h = lt.getHour(), m = lt.getMinute();
    String hm = h == 0 && m == 0 ? "midnight" : h == 12 && m == 0 ? "noon"
        : (h % 12 == 0 ? 12 : h % 12) + (m == 0 ? "" : String.format(":%02d", m)) + (h < 12 ? " am" : " pm");
    return withDay ? DAY.format(lt) + " " + hm : hm;
  }

  /** "cloudy", "light rain showers and thunder" from MET's symbol code. */
  static String words(String code)
  {
    String c = code.replaceAll("_(day|night|polartwilight)$", "");
    switch (c) {
      case "clearsky": return "clear";
      case "fair": return "mostly clear";
      case "partlycloudy": return "partly cloudy";
      default:
        return c.replace("andthunder", " and thunder").replace("showers", " showers")
                .replaceAll("^(light|heavy)ss", "$1 s").replaceAll("^(light|heavy)", "$1 ").replace("  ", " ").trim();
    }
  }

  private static String symbol(JSONObject period)
  {
    JSONObject s = period.optJSONObject("summary");
    return s == null ? null : s.optString("symbol_code", null);
  }

  private static String wind(Step s)
  {
    if (s.windMs == null) return "?";
    return (s.windDir == null ? "" : compass(s.windDir) + " ") + Math.round(s.windKmh()) + " km/h";
  }

  static String compass(double deg) { return COMPASS[(int) Math.round(norm(deg) / 22.5) % 16]; }

  private static String c0(Double v) { return v == null ? "?" : Math.round(v) + "°C"; }
  private static String c1(Double v) { return v == null ? "?" : String.format(Locale.ROOT, "%.1f°C", v); }
  private static String d1(Double v) { return v == null ? "?" : String.format(Locale.ROOT, "%.1f", v); }
  private static String pct(Double v) { return v == null ? "?" : Math.round(v) + "%"; }
  private static String mm(double v) { return v < 0.05 ? "0" : String.format(Locale.ROOT, "%.1f", v); }
  private static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }
  private static double nz(Double v) { return v == null ? 0 : v; }

  private static String range(double lo, double hi, int decimals)
  {
    String f = decimals == 0 ? "%.0f" : "%." + decimals + "f";
    String a = String.format(Locale.ROOT, f, lo), z = String.format(Locale.ROOT, f, hi);
    return a.equals(z) ? a : a + " to " + z;
  }

  private static Double num(JSONObject o, String key)
  {
    if (o == null || !o.has(key) || o.isNull(key)) return null;
    double v = o.optDouble(key, Double.NaN);
    return Double.isNaN(v) ? null : v;
  }

  private static double round4(double v) { return Math.round(v * 10_000) / 10_000.0; }

  private static double[] point(String lat, String lon)
  {
    try {
      double a = Double.parseDouble(lat.trim()), o = Double.parseDouble(lon.trim());
      if (a < -90 || a > 90 || o < -180 || o > 180 || (a == 0 && o == 0)) return null;
      return new double[]{a, o};
    } catch (Exception e) {
      return null;
    }
  }

  private static Integer intOrNull(ResultSet rs, String col) throws java.sql.SQLException
  {
    int v = rs.getInt(col);
    return rs.wasNull() ? null : v;
  }

  private static double dbl(ResultSet rs, int col) throws java.sql.SQLException
  {
    double v = rs.getDouble(col);
    return rs.wasNull() ? Double.NaN : v;
  }

  private static void setOrNull(PreparedStatement ps, int i, Double v) throws java.sql.SQLException
  {
    if (v == null) ps.setNull(i, java.sql.Types.DECIMAL);
    else ps.setDouble(i, Math.round(v * 10) / 10.0);
  }

  static double km(double lat1, double lon1, double lat2, double lon2)
  {
    double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
    double dp = p2 - p1, dl = Math.toRadians(lon2 - lon1);
    double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
    return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }

  // ---------------------------------------------------------------- command line

  public static void main(String[] args) throws Exception
  {
    long now = System.currentTimeMillis();
    if (args.length == 0) {
      System.out.println(forecastBlock());
      return;
    }
    Site s = new Site("test location", Double.parseDouble(args[0]), Double.parseDouble(args[1]),
        args.length > 2 ? Integer.valueOf(args[2]) : null);
    Forecast f = args.length > 3 ? parse(Files.readString(Paths.get(args[3]), StandardCharsets.UTF_8))
                                 : fetch(s, null, now);
    System.out.println(siteForecast(s, f, Instant.ofEpochMilli(now), ZoneId.systemDefault()));
  }
}
