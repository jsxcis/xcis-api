package xcispkg;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * History of every device, as a compact text block for Gauge AI. For each device:
 *
 *   - the last HOURS hours, hour by hour
 *   - the last DAYS days, day by day
 *   - the last MONTHS months, month by month (averages or totals of the daily values)
 *   - bores: each run in the last RUN_DAYS days
 *
 * Tables used (only these; see SPECS):
 *   Tank        tank_history (hourly, daily, monthly)
 *   Fence       fence_hourly_history (hourly), fence_daily_history (daily, monthly)
 *   RainGauge   rain_history (hourly, from rainMMPerScan), rain_daily_history (daily, monthly)
 *   FlowMeter   flow_history (hourly, daily litres from flowLPerScan), flow_daily_history (daily, monthly)
 *   Bore        bore_history (hourly, daily, monthly, and runs), bore_run_log (runs)
 *   WSTN        weather_history (hourly, daily, monthly)
 *   WindSensor  wind_history (hourly, daily, monthly)
 *
 * historyBlock() never throws, and caches the block for CACHE_MS.
 */
public final class DeviceHistory
{
  private static final int HOURS = 24;
  private static final int DAYS = 30;
  private static final int MONTHS = 12;
  private static final int RUN_DAYS = 7;
  private static final int MAX_RUNS = 40;
  private static final int MAX_CHARS = 80_000;
  private static final long CACHE_MS = 10 * 60_000L;

  private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM-dd");
  private static final DateTimeFormatter MONTH_DAY_TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");
  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
  private static final DateTimeFormatter SQL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  enum Monthly { AVERAGE, TOTAL, NONE }

  /** How to read one device type's history. */
  static final class Spec
  {
    final String type, title, table, dateCol, legend;
    final String[] exprs;
    final Monthly monthly;
    // Optional extra daily value from a second (raw) table, last DAYS days only, not in monthly figures.
    String extraTable, extraDateCol, extraExpr;
    // Optional hour-by-hour values for the last HOURS hours.
    String hourlyTable, hourlyDateCol, hourlyLegend;
    String[] hourlyExprs;
    // Bores: list runs from bore_run_log.
    boolean runs;

    Spec(String type, String title, String table, String dateCol, String legend, Monthly monthly, String... exprs)
    {
      this.type = type; this.title = title; this.table = table; this.dateCol = dateCol;
      this.legend = legend; this.monthly = monthly; this.exprs = exprs;
    }

    Spec withDailyExtra(String table, String dateCol, String expr)
    {
      this.extraTable = table; this.extraDateCol = dateCol; this.extraExpr = expr;
      return this;
    }

    Spec withHourly(String table, String dateCol, String legend, String... exprs)
    {
      this.hourlyTable = table; this.hourlyDateCol = dateCol; this.hourlyLegend = legend; this.hourlyExprs = exprs;
      return this;
    }

    Spec withRuns() { this.runs = true; return this; }

    int valueCount() { return exprs.length + (extraTable == null ? 0 : 1); }
  }

  /** Many history columns are stored as text: treat "" and "nan" as no value, else as a number. */
  private static String num(String col)
  {
    return "(NULLIF(NULLIF(LOWER(TRIM(" + col + ")),''),'nan')+0)";
  }

  /** A bore_history reading counts as running when boreState is RUNNING. */
  private static final String BORE_RUNNING = "(boreState = 'RUNNING')";

  private static final List<Spec> SPECS = List.of(
      // Tanks: everything from the raw readings in tank_history.
      new Spec("Tank", "Tank", "tank_history", "deviceStatusDate",
               "average level % / average available litres", Monthly.AVERAGE,
               "AVG(" + num("deviceLevel") + ")", "AVG(" + num("availVolume") + ")")
          .withHourly("tank_history", "deviceStatusDate", "average level % / average available litres",
                      "AVG(" + num("deviceLevel") + ")", "AVG(" + num("availVolume") + ")"),
      new Spec("Fence", "Electric fence", "fence_daily_history", "levelDate",
               "average fence reading, as recorded in the fence history", Monthly.AVERAGE,
               "AVG(" + num("averageLevel") + ")")
          .withHourly("fence_hourly_history", "levelDate", "average fence reading",
                      "AVG(" + num("averageLevel") + ")"),
      // Rain: daily totals from rain_daily_history; each rain_history row holds the mm
      // measured in that scan, so their sum is the rain in that hour.
      new Spec("RainGauge", "Rain gauge", "rain_daily_history", "rainDate",
               "rain mm per day", Monthly.TOTAL, "MAX(" + num("rainDailyMM") + ")")
          .withHourly("rain_history", "deviceStatusDate", "rain mm in the hour",
                      "COALESCE(SUM(" + num("rainMMPerScan") + "), 0)"),
      // Flow: daily totals from flow_daily_history, plus litres added up from the raw
      // flow_history readings (each holds the litres measured in that scan).
      new Spec("FlowMeter", "Flow meter", "flow_daily_history", "flowDate",
               "litres per day (daily record) / litres per day (added up from readings; last " + DAYS
               + " days only; monthly figures use the daily record)", Monthly.TOTAL,
               "MAX(" + num("flowDailyL") + ")")
          .withDailyExtra("flow_history", "deviceStatusDate", "SUM(" + num("flowLPerScan") + ")")
          .withHourly("flow_history", "deviceStatusDate", "litres in the hour / average flow rate L/min",
                      "COALESCE(SUM(" + num("flowLPerScan") + "), 0)", "AVG(" + num("flowRate") + ")"),
      // Bores: everything from the raw readings in bore_history (about one every 20 s).
      new Spec("Bore", "Bore", "bore_history", "deviceStatusDate",
               "% of readings running / average current while running", Monthly.AVERAGE,
               "100 * AVG(" + BORE_RUNNING + ")",
               "AVG(CASE WHEN " + BORE_RUNNING + " THEN " + num("boreCurrent") + " END)")
          .withHourly("bore_history", "deviceStatusDate", "% of readings running / average current while running",
                      "100 * AVG(" + BORE_RUNNING + ")",
                      "AVG(CASE WHEN " + BORE_RUNNING + " THEN " + num("boreCurrent") + " END)")
          .withRuns(),
      // Weather stations: worked out from the raw readings in weather_history.
      new Spec("WSTN", "Weather station", "weather_history", "deviceStatusDate",
               "min °C / max °C / average °C / min humidity % / max humidity % / average humidity %"
               + " / average pressure hPa (monthly figures are averages of the daily values)", Monthly.AVERAGE,
               "MIN(temperature)", "MAX(temperature)", "AVG(temperature)",
               "MIN(humidity)", "MAX(humidity)", "AVG(humidity)",
               "AVG(pressure)")
          .withHourly("weather_history", "deviceStatusDate", "average temperature °C / humidity % / pressure hPa",
                      "AVG(temperature)", "AVG(humidity)", "AVG(pressure)"),
      // windGust isn't used: it only ever rises (a record high), so it isn't the gust for a period.
      new Spec("WindSensor", "Wind sensor", "wind_history", "deviceStatusDate",
               "average / highest wind speed, knots (monthly figures are averages of the daily values)",
               Monthly.AVERAGE, "AVG(windSpeed)", "MAX(windSpeed)")
          .withHourly("wind_history", "deviceStatusDate", "average / highest wind speed, knots",
                      "AVG(windSpeed)", "MAX(windSpeed)"));

  private static String cached;
  private static long cachedUntil;

  private DeviceHistory() { }

  /** The <device_history> block, or "" if there is no history or the database fails. */
  public static synchronized String historyBlock()
  {
    long now = System.currentTimeMillis();
    if (cached != null && now < cachedUntil) return cached;
    try {
      cached = build(LocalDateTime.now());
    } catch (Exception e) {
      System.out.println("DeviceHistory: " + e);
      if (cached == null) cached = "";
    }
    cachedUntil = now + CACHE_MS;
    return cached;
  }

  private static String build(LocalDateTime now) throws Exception
  {
    Map<String, Spec> byType = new HashMap<>();
    for (Spec s : SPECS) byType.put(s.type, s);

    LocalDate today = now.toLocalDate();
    LocalDateTime hourlyFrom = now.truncatedTo(ChronoUnit.HOURS).minusHours(HOURS - 1);
    LocalDate dailyFrom = today.minusDays(DAYS - 1);
    YearMonth firstMonth = YearMonth.from(today).minusMonths(MONTHS - 1);
    LocalDate monthlyFrom = firstMonth.atDay(1);
    LocalDateTime runsFrom = now.minusDays(RUN_DAYS);

    StringBuilder body = new StringBuilder();
    int left = 0;
    try (Connection con = Db.connect()) {
      List<String[]> devices = new ArrayList<>();   // {id, name, type}
      try (Statement st = con.createStatement();
           ResultSet rs = st.executeQuery(
               "SELECT deviceID, deviceName, deviceType FROM device ORDER BY deviceType, deviceName")) {
        while (rs.next()) {
          String type = rs.getString(3);
          if (type != null && byType.containsKey(type)) {
            devices.add(new String[] { rs.getString(1), rs.getString(2), type });
          }
        }
      }

      for (String[] d : devices) {
        if (body.length() > MAX_CHARS) { left++; continue; }
        Spec s = byType.get(d[2]);
        StringBuilder dev = new StringBuilder();

        // Each part is read separately, so one bad table doesn't hide the others.
        try {
          TreeMap<LocalDateTime, Double[]> hours = s.hourlyTable == null ? new TreeMap<>()
              : hourly(con, s, d[0], hourlyFrom);
          appendHourly(dev, s, hours);
        } catch (Exception e) {
          log(s.hourlyTable, d[0], e);
        }

        try {
          int n = s.valueCount();
          TreeMap<LocalDate, Double[]> rows = new TreeMap<>();
          merge(rows, daily(con, s.table, s.dateCol, s.exprs, d[0],
                            s.monthly == Monthly.NONE ? dailyFrom : monthlyFrom), 0, n);
          if (s.extraTable != null) {
            try {
              merge(rows, daily(con, s.extraTable, s.extraDateCol, new String[] { s.extraExpr }, d[0], dailyFrom),
                    s.exprs.length, n);
            } catch (Exception e) {
              log(s.extraTable, d[0], e);
            }
          }
          appendDaily(dev, s, rows, dailyFrom, firstMonth, today);
        } catch (Exception e) {
          log(s.table, d[0], e);
        }

        if (s.runs) {
          // bore_run_log first; if it has no runs in the period, work them out from bore_history.
          List<String> runList = new ArrayList<>();
          try {
            runList = runs(con, d[0], runsFrom);
          } catch (Exception e) {
            log("bore_run_log", d[0], e);
          }
          if (runList.isEmpty()) {
            try {
              runList = runsFromHistory(con, d[0], runsFrom);
            } catch (Exception e) {
              log("bore_history", d[0], e);
            }
          }
          appendRuns(dev, runList);
        }

        if (dev.length() == 0) continue;
        String name = d[1] == null || d[1].isBlank() ? "unnamed" : d[1].trim();
        body.append(s.title).append(" \"").append(name).append("\" (deviceID ").append(d[0]).append(")\n")
            .append(dev).append("\n");
      }
    }
    if (body.length() == 0) return "";
    if (left > 0) body.append("(History for ").append(left).append(" more devices was left out to keep this short.)\n");

    return "<device_history>\n"
        + "History up to now (" + now.truncatedTo(ChronoUnit.MINUTES).toString().replace('T', ' ')
        + ", server time), from the devices' history tables.\n"
        + "Hourly values are HH=value for the last " + HOURS + " hours, oldest first; the date is shown "
        + "where a new day starts. Daily values are MM-DD=value, oldest first. The current hour and "
        + "today cover only part of the period. Where a device has several values they are separated "
        + "by \"/\" in the order given; \"-\" means no value. An hour, day or month that isn't listed "
        + "has no record (the device may have been offline), which is not the same as zero.\n\n"
        + body
        + "</device_history>";
  }

  private static void log(String table, String deviceID, Exception e)
  {
    System.out.println("DeviceHistory: " + table + " for device " + deviceID + ": " + e.getMessage());
  }

  // ---------------------------------------------------------------- queries

  private static TreeMap<LocalDateTime, Double[]> hourly(Connection con, Spec s, String deviceID,
                                                          LocalDateTime from) throws Exception
  {
    String sql = "SELECT DATE_FORMAT(" + s.hourlyDateCol + ", '%Y-%m-%d %H:00:00') AS h, "
        + String.join(", ", s.hourlyExprs)
        + " FROM " + s.hourlyTable + " WHERE deviceID = ? AND " + s.hourlyDateCol + " >= ?"
        + " GROUP BY h ORDER BY h";
    TreeMap<LocalDateTime, Double[]> rows = new TreeMap<>();
    try (PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, deviceID);
      ps.setString(2, from.format(SQL_TIME));
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          String h = rs.getString(1);
          if (h == null) continue;
          Double[] values = values(rs, s.hourlyExprs.length);
          if (values != null) rows.put(LocalDateTime.parse(h, SQL_TIME), values);
        }
      }
    }
    return rows;
  }

  private static TreeMap<LocalDate, Double[]> daily(Connection con, String table, String dateCol, String[] exprs,
                                                     String deviceID, LocalDate from) throws Exception
  {
    String sql = "SELECT DATE(" + dateCol + ") AS d, " + String.join(", ", exprs)
        + " FROM " + table + " WHERE deviceID = ? AND " + dateCol + " >= ?"
        + " GROUP BY d ORDER BY d";
    TreeMap<LocalDate, Double[]> rows = new TreeMap<>();
    try (PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, deviceID);
      ps.setString(2, from.toString());           // works for DATE, DATETIME and 'YYYY-MM-DD' text
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          Date day = rs.getDate(1);
          if (day == null) continue;
          Double[] values = values(rs, exprs.length);
          if (values != null) rows.put(day.toLocalDate(), values);
        }
      }
    }
    return rows;
  }

  /** Columns 2..n+1 as numbers; null if none has a value. */
  private static Double[] values(ResultSet rs, int n) throws Exception
  {
    Double[] values = new Double[n];
    boolean any = false;
    for (int i = 0; i < n; i++) {
      double v = rs.getDouble(i + 2);
      if (!rs.wasNull()) { values[i] = v; any = true; }
    }
    return any ? values : null;
  }

  /** Copies each day's values into rows at position offset, making arrays of length n. */
  private static void merge(TreeMap<LocalDate, Double[]> rows, TreeMap<LocalDate, Double[]> part, int offset, int n)
  {
    for (Map.Entry<LocalDate, Double[]> e : part.entrySet()) {
      Double[] target = rows.computeIfAbsent(e.getKey(), k -> new Double[n]);
      System.arraycopy(e.getValue(), 0, target, offset, e.getValue().length);
    }
  }

  /** Finished bore runs: a STOPPED row is one run, lastRecordDate = start, recordDate = stop. */
  private static List<String> runs(Connection con, String deviceID, LocalDateTime from) throws Exception
  {
    String sql = "SELECT lastRecordDate, recordDate, duration FROM bore_run_log"
        + " WHERE deviceID = ? AND boreState = 'STOPPED' AND recordDate >= ? ORDER BY recordDate";
    List<String> runs = new ArrayList<>();
    try (PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, deviceID);
      ps.setString(2, from.format(SQL_TIME));
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          Timestamp start = rs.getTimestamp(1), stop = rs.getTimestamp(2);
          if (stop == null) continue;
          String minutes = rs.getString(3);
          if (minutes != null && !minutes.isBlank()) {
            try { minutes = String.valueOf(Math.round(Double.parseDouble(minutes.trim()))); }
            catch (NumberFormatException ignored) { minutes = minutes.trim(); }
          } else {
            minutes = null;
          }
          runs.add(formatRun(start == null ? null : start.toLocalDateTime(), stop.toLocalDateTime(), minutes));
        }
      }
    }
    return runs;
  }

  /** A gap longer than this between RUNNING readings ends the run at the last RUNNING reading. */
  private static final long MAX_READING_GAP_MINUTES = 10;

  /**
   * Bore runs worked out from the bore_history readings: a run starts at the first
   * RUNNING reading and stops at the next reading that isn't RUNNING.
   */
  private static List<String> runsFromHistory(Connection con, String deviceID, LocalDateTime from) throws Exception
  {
    String sql = "SELECT deviceStatusDate, " + BORE_RUNNING + " FROM bore_history"
        + " WHERE deviceID = ? AND deviceStatusDate >= ? ORDER BY deviceStatusDate";
    List<String> runs = new ArrayList<>();
    LocalDateTime runStart = null, lastRunning = null;
    try (PreparedStatement ps = con.prepareStatement(sql)) {
      ps.setString(1, deviceID);
      ps.setString(2, from.format(SQL_TIME));
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          Timestamp ts = rs.getTimestamp(1);
          if (ts == null) continue;
          LocalDateTime t = ts.toLocalDateTime();
          boolean running = rs.getBoolean(2);
          if (runStart != null && ChronoUnit.MINUTES.between(lastRunning, t) > MAX_READING_GAP_MINUTES) {
            // Readings stopped for a while: end the run at the last time it was seen running.
            runs.add(formatRun(runStart, lastRunning, minutes(runStart, lastRunning)) + " readings stopped");
            runStart = null;
          }
          if (running) {
            if (runStart == null) runStart = t;
            lastRunning = t;
          } else if (runStart != null) {
            runs.add(formatRun(runStart, t, minutes(runStart, t)));
            runStart = null;
          }
        }
      }
    }
    if (runStart != null) {
      runs.add(runStart.format(MONTH_DAY_TIME) + "–still running at " + lastRunning.format(MONTH_DAY_TIME)
          + " (" + minutes(runStart, lastRunning) + " min so far)");
    }
    return runs;
  }

  private static String minutes(LocalDateTime start, LocalDateTime stop)
  {
    return String.valueOf(Math.round(ChronoUnit.SECONDS.between(start, stop) / 60.0));
  }

  /** "MM-dd HH:mm–HH:mm (N min)"; the stop shows its date when it's on a later day. */
  private static String formatRun(LocalDateTime start, LocalDateTime stop, String minutes)
  {
    StringBuilder r = new StringBuilder();
    if (start != null) {
      r.append(start.format(MONTH_DAY_TIME)).append("–")
       .append(stop.toLocalDate().equals(start.toLocalDate()) ? stop.format(TIME) : stop.format(MONTH_DAY_TIME));
    } else {
      r.append("stopped ").append(stop.format(MONTH_DAY_TIME));
    }
    if (minutes != null) r.append(" (").append(minutes).append(" min)");
    return r.toString();
  }

  // ---------------------------------------------------------------- formatting

  private static void appendHourly(StringBuilder sb, Spec s, TreeMap<LocalDateTime, Double[]> hours)
  {
    if (hours.isEmpty()) return;
    sb.append("  Last ").append(HOURS).append(" hours, ").append(s.hourlyLegend).append(": ");
    LocalDate day = null;
    boolean first = true;
    for (Map.Entry<LocalDateTime, Double[]> e : hours.entrySet()) {
      if (!first) sb.append(", ");
      LocalDate d = e.getKey().toLocalDate();
      if (!d.equals(day)) { sb.append("[").append(d.format(MONTH_DAY)).append("] "); day = d; }
      sb.append(String.format("%02d", e.getKey().getHour())).append("=").append(format(e.getValue()));
      first = false;
    }
    sb.append("\n");
  }

  private static void appendDaily(StringBuilder sb, Spec s, TreeMap<LocalDate, Double[]> rows,
                                  LocalDate dailyFrom, YearMonth firstMonth, LocalDate today)
  {
    if (rows.isEmpty()) return;

    sb.append("  Last ").append(DAYS).append(" days, daily ").append(s.legend).append(": ");
    boolean first = true;
    for (Map.Entry<LocalDate, Double[]> e : rows.tailMap(dailyFrom, true).entrySet()) {
      if (!first) sb.append(", ");
      sb.append(e.getKey().format(MONTH_DAY)).append("=").append(format(e.getValue()));
      first = false;
    }
    if (first) sb.append("no records");
    sb.append("\n");

    if (s.monthly == Monthly.NONE) return;
    sb.append("  Monthly ").append(s.monthly == Monthly.TOTAL ? "total" : "average")
      .append(" (days with a record): ");
    first = true;
    for (YearMonth m = firstMonth; !m.isAfter(YearMonth.from(today)); m = m.plusMonths(1)) {
      // Monthly figures use only the main values (not the extra daily-only value).
      List<Double[]> days = new ArrayList<>();
      for (Double[] v : rows.subMap(m.atDay(1), true, m.atEndOfMonth(), true).values()) {
        for (int i = 0; i < s.exprs.length; i++) {
          if (v[i] != null) { days.add(v); break; }
        }
      }
      if (days.isEmpty()) continue;
      Double[] agg = aggregate(days, s.exprs.length, s.monthly);
      if (!first) sb.append(", ");
      sb.append(m).append("=").append(format(agg)).append(" (").append(days.size()).append(")");
      first = false;
    }
    if (first) sb.append("no records");
    sb.append("\n");
  }

  private static void appendRuns(StringBuilder sb, List<String> runs)
  {
    sb.append("  Bore runs in the last ").append(RUN_DAYS).append(" days (start–stop, minutes): ");
    if (runs.isEmpty()) {
      sb.append("none recorded\n");
      return;
    }
    int skip = Math.max(0, runs.size() - MAX_RUNS);
    if (skip > 0) sb.append("(").append(skip).append(" earlier runs left out) ");
    sb.append(String.join(", ", runs.subList(skip, runs.size()))).append("\n");
  }

  private static Double[] aggregate(Collection<Double[]> days, int n, Monthly how)
  {
    Double[] out = new Double[n];
    for (int i = 0; i < n; i++) {
      double sum = 0;
      int count = 0;
      for (Double[] v : days) {
        if (v[i] != null) { sum += v[i]; count++; }
      }
      if (count > 0) out[i] = how == Monthly.TOTAL ? sum : sum / count;
    }
    return out;
  }

  private static String format(Double[] values)
  {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < values.length; i++) {
      if (i > 0) sb.append("/");
      if (values[i] == null) { sb.append("-"); continue; }
      double r = Math.round(values[i] * 10) / 10.0;
      sb.append(r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r));
    }
    return sb.toString();
  }

  /** Command-line test (needs the database): java -cp "classes:lib/*" xcispkg.DeviceHistory */
  public static void main(String[] args)
  {
    String block = historyBlock();
    System.out.println(block.isEmpty() ? "No device history found." : block);
    System.out.println("(" + block.length() + " characters)");
  }
}
