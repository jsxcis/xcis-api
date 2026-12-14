package xcispkg;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLConnection;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * 7-day town forecasts from the Bureau of Meteorology's free anonymous FTP feed,
 * for the BoM forecast towns nearest to the devices' deviceLAT / deviceLONG.
 *
 * Files used (ftp://ftp.bom.gov.au/anon/...):
 *   home/adfd/spatial/IDM00013.dbf  every BoM forecast town with its lat/long (refreshed weekly)
 *   gen/fwo/IDQ11295.xml etc.       one town ("precis") forecast file per state, re-fetched
 *                                   after the next issue time given inside the file
 *
 * forecastBlock() never throws: if BoM can't be reached it returns the last good
 * forecast, or "" when there is none, so Gauge keeps working without weather.
 *
 * Test from the command line (no database needed), e.g. for Roma:
 *   java -cp "classes:lib/*" xcispkg.BomForecast -26.57 148.79
 */
public final class BomForecast
{
  private static final String FTP = "ftp://ftp.bom.gov.au/anon";
  private static final String LOCATIONS_URL = FTP + "/home/adfd/spatial/IDM00013.dbf";
  private static final Map<String, String> PRODUCT_BY_STATE = Map.of(
      "NSW", "IDN11060",   // NSW and ACT
      "VIC", "IDV10753",
      "QLD", "IDQ11295",
      "SA",  "IDS10044",
      "WA",  "IDW14199",
      "TAS", "IDT16710",
      "NT",  "IDD10207");

  private static final double MAX_DISTANCE_KM = 150;
  private static final int MAX_TOWNS = 3;
  private static final int MAX_NAMES_PER_TOWN = 5;
  private static final int TIMEOUT_MS = 20_000;
  private static final long MINUTE = 60_000L;
  private static final long LOCATIONS_TTL = 7 * 24 * 60 * MINUTE;
  private static final long DEVICES_TTL = 10 * MINUTE;
  private static final long RETRY_AFTER_FAILURE = 10 * MINUTE;

  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
  private static final DateTimeFormatter ISSUED = DateTimeFormatter.ofPattern("EEE d MMM h:mm a", Locale.ENGLISH);

  /** A BoM forecast town from IDM00013. */
  static final class Town
  {
    final String aac, name, state, productId;   // state is for display (ACT towns are in the NSW file)
    final double lat, lon;
    Town(String aac, String name, String state, String productId, double lat, double lon)
    { this.aac = aac; this.name = name; this.state = state; this.productId = productId; this.lat = lat; this.lon = lon; }
  }

  /** A device with a usable location. */
  static final class Device
  {
    final String name;
    final double lat, lon;
    Device(String name, double lat, double lon) { this.name = name; this.lat = lat; this.lon = lon; }
  }

  /** One state's forecast file, parsed: town AAC -> one line per day. */
  static final class Product
  {
    final String issued;
    final Map<String, List<String>> daysByAac;
    final long expiresAt;
    Product(String issued, Map<String, List<String>> daysByAac, long expiresAt)
    { this.issued = issued; this.daysByAac = daysByAac; this.expiresAt = expiresAt; }
  }

  private static List<Town> towns;
  private static long townsExpireAt;
  private static final Map<String, Product> products = new HashMap<>();
  private static final Map<String, Long> productRetryAt = new HashMap<>();
  private static List<Device> devices;
  private static long devicesExpireAt;

  private BomForecast() { }

  /** The <bom_forecast> block for the devices in the database, or "" if there is none. */
  public static synchronized String forecastBlock()
  {
    try {
      return forecastBlock(deviceLocations());
    } catch (Exception e) {
      System.out.println("BomForecast: " + e);
      return "";
    }
  }

  /** The <bom_forecast> block for the given devices, or "" if there is none. */
  static synchronized String forecastBlock(List<Device> devs) throws Exception
  {
    if (devs.isEmpty()) return "";
    List<Town> all = towns();
    if (all.isEmpty()) return "";

    // Nearest forecast town for each device; towns with the most devices first.
    Map<Town, List<Device>> byTown = new LinkedHashMap<>();
    Map<Town, Double> nearestKm = new HashMap<>();
    for (Device d : devs) {
      Town best = null;
      double bestKm = Double.MAX_VALUE;
      for (Town t : all) {
        double km = distanceKm(d.lat, d.lon, t.lat, t.lon);
        if (km < bestKm) { bestKm = km; best = t; }
      }
      if (best == null || bestKm > MAX_DISTANCE_KM) continue;
      byTown.computeIfAbsent(best, k -> new ArrayList<>()).add(d);
      nearestKm.merge(best, bestKm, Math::min);
    }
    List<Town> chosen = new ArrayList<>(byTown.keySet());
    chosen.sort((a, b) -> byTown.get(b).size() - byTown.get(a).size());
    if (chosen.size() > MAX_TOWNS) chosen = chosen.subList(0, MAX_TOWNS);

    StringBuilder sb = new StringBuilder();
    for (Town t : chosen) {
      Product p = product(t.productId);
      List<String> days = p == null ? null : p.daysByAac.get(t.aac);
      if (days == null || days.isEmpty()) continue;

      List<Device> ds = byTown.get(t);
      StringBuilder names = new StringBuilder();
      for (int i = 0; i < ds.size() && i < MAX_NAMES_PER_TOWN; i++) {
        if (i > 0) names.append(", ");
        names.append(ds.get(i).name);
      }
      if (ds.size() > MAX_NAMES_PER_TOWN) names.append(" and ").append(ds.size() - MAX_NAMES_PER_TOWN).append(" more");

      sb.append("\n").append(t.name).append(", ").append(t.state)
        .append(" (nearest BoM forecast town to ").append(names)
        .append("; about ").append(Math.round(nearestKm.get(t))).append(" km away). Issued ")
        .append(p.issued).append(".\n");
      for (String day : days) sb.append(day).append("\n");
    }
    if (sb.length() == 0) return "";
    return "<bom_forecast>\nSource: Australian Bureau of Meteorology town forecasts.\n" + sb + "</bom_forecast>";
  }

  // ---------------------------------------------------------------- devices

  private static List<Device> deviceLocations() throws Exception
  {
    long now = System.currentTimeMillis();
    if (devices != null && now < devicesExpireAt) return devices;
    List<Device> list = new ArrayList<>();
    try (Connection con = Db.connect();
         Statement st = con.createStatement();
         ResultSet rs = st.executeQuery("SELECT deviceName, deviceLAT, deviceLONG FROM device")) {
      while (rs.next()) {
        Double lat = parse(rs.getString(2)), lon = parse(rs.getString(3));
        if (lat == null || lon == null || !inAustralia(lat, lon)) continue;
        String name = rs.getString(1);
        list.add(new Device(name == null || name.isBlank() ? "unnamed device" : name.trim(), lat, lon));
      }
    }
    devices = list;
    devicesExpireAt = now + DEVICES_TTL;
    return list;
  }

  private static Double parse(String s)
  {
    if (s == null) return null;
    try { return Double.parseDouble(s.trim()); } catch (NumberFormatException e) { return null; }
  }

  private static boolean inAustralia(double lat, double lon)
  {
    return lat >= -45 && lat <= -9 && lon >= 112 && lon <= 155;
  }

  // ---------------------------------------------------------------- towns (IDM00013.dbf)

  private static List<Town> towns()
  {
    long now = System.currentTimeMillis();
    if (towns != null && now < townsExpireAt) return towns;
    try {
      towns = parseTowns(download(LOCATIONS_URL));
      townsExpireAt = now + LOCATIONS_TTL;
      System.out.println("BomForecast: loaded " + towns.size() + " forecast towns");
    } catch (Exception e) {
      System.out.println("BomForecast: could not load forecast towns: " + e);
      townsExpireAt = now + RETRY_AFTER_FAILURE;
      if (towns == null) towns = Collections.emptyList();
    }
    return towns;
  }

  /** Reads the dBase file: keeps towns that have a precis forecast in a state file we use. */
  static List<Town> parseTowns(byte[] dbf)
  {
    ByteBuffer b = ByteBuffer.wrap(dbf).order(ByteOrder.LITTLE_ENDIAN);
    int records = b.getInt(4);
    int headerLen = b.getShort(8) & 0xFFFF;
    int recordLen = b.getShort(10) & 0xFFFF;

    Map<String, int[]> fields = new HashMap<>();   // name -> {offset in record, length}
    int offset = 1;                                // byte 0 of a record is the deleted flag
    for (int p = 32; p < headerLen && dbf[p] != 0x0D; p += 32) {
      int end = p;
      while (end < p + 11 && dbf[end] != 0) end++;
      String name = new String(dbf, p, end - p, StandardCharsets.ISO_8859_1);
      int len = dbf[p + 16] & 0xFF;
      fields.put(name, new int[] { offset, len });
      offset += len;
    }

    List<Town> list = new ArrayList<>();
    for (int i = 0; i < records; i++) {
      int r = headerLen + i * recordLen;
      if (r + recordLen > dbf.length) break;
      if (dbf[r] == '*') continue;                 // deleted record
      String aac = field(dbf, r, fields.get("AAC"));
      String state = aac.contains("_") ? aac.substring(0, aac.indexOf('_')) : "";
      if (!"1".equals(field(dbf, r, fields.get("PRECIS_FLG"))) || !PRODUCT_BY_STATE.containsKey(state)) continue;
      Double lat = parse(field(dbf, r, fields.get("LAT")));
      Double lon = parse(field(dbf, r, fields.get("LON")));
      if (lat == null || lon == null) continue;
      String stateCode = field(dbf, r, fields.get("STATE_CODE"));
      list.add(new Town(aac, field(dbf, r, fields.get("PT_NAME")),
                        stateCode.isEmpty() ? state : stateCode, PRODUCT_BY_STATE.get(state), lat, lon));
    }
    return list;
  }

  private static String field(byte[] dbf, int record, int[] f)
  {
    if (f == null) return "";
    return new String(dbf, record + f[0], f[1], StandardCharsets.ISO_8859_1).trim();
  }

  // ---------------------------------------------------------------- forecasts (precis XML)

  private static Product product(String productId)
  {
    if (productId == null) return null;
    long now = System.currentTimeMillis();
    Product cached = products.get(productId);
    if (cached != null && now < cached.expiresAt) return cached;
    Long retryAt = productRetryAt.get(productId);
    if (retryAt != null && now < retryAt) return cached;   // last good copy (may be null)
    try {
      Product p = parseProduct(download(FTP + "/gen/fwo/" + productId + ".xml"), now);
      products.put(productId, p);
      productRetryAt.remove(productId);
      System.out.println("BomForecast: loaded " + productId + ", issued " + p.issued);
      return p;
    } catch (Exception e) {
      System.out.println("BomForecast: could not load " + productId + ": " + e);
      productRetryAt.put(productId, now + RETRY_AFTER_FAILURE);
      return cached;
    }
  }

  static Product parseProduct(byte[] xml, long now) throws Exception
  {
    DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
    f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    f.setExpandEntityReferences(false);
    DocumentBuilder db = f.newDocumentBuilder();
    Document doc;
    try (InputStream in = new ByteArrayInputStream(xml)) { doc = db.parse(in); }

    String issuedLocal = text(doc.getDocumentElement(), "issue-time-local");
    String issued = issuedLocal;
    try { issued = OffsetDateTime.parse(issuedLocal).format(ISSUED)
                   + " (UTC" + OffsetDateTime.parse(issuedLocal).getOffset() + ")"; }
    catch (Exception ignored) { }

    // Re-fetch shortly after the next routine issue; never more often than every 30 minutes.
    long expiresAt = now + 3 * 60 * MINUTE;
    try {
      long next = Instant.parse(text(doc.getDocumentElement(), "next-routine-issue-time-utc")).toEpochMilli();
      expiresAt = Math.max(next + 10 * MINUTE, now + 30 * MINUTE);
    } catch (Exception ignored) { }

    Map<String, List<String>> daysByAac = new HashMap<>();
    NodeList areas = doc.getElementsByTagName("area");
    for (int i = 0; i < areas.getLength(); i++) {
      Element area = (Element) areas.item(i);
      if (!"location".equals(area.getAttribute("type"))) continue;
      List<String> days = new ArrayList<>();
      NodeList periods = area.getElementsByTagName("forecast-period");
      for (int j = 0; j < periods.getLength(); j++) days.add(formatDay((Element) periods.item(j)));
      daysByAac.put(area.getAttribute("aac"), days);
    }
    return new Product(issued, daysByAac, expiresAt);
  }

  /** e.g. "Tue 2 Dec: Partly cloudy. Min 18°C, max 28°C. Chance of rain 5%. Rain 0 to 2 mm." */
  private static String formatDay(Element period)
  {
    String day = period.getAttribute("start-time-local");
    try { day = LocalDate.parse(day.substring(0, 10)).format(DAY); } catch (Exception ignored) { }

    String precis = null, chance = null, min = null, max = null, range = null;
    for (Node n = period.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (!(n instanceof Element)) continue;
      Element e = (Element) n;
      String type = e.getAttribute("type"), value = e.getTextContent().trim();
      switch (type) {
        case "precis": precis = value; break;
        case "probability_of_precipitation": chance = value; break;
        case "air_temperature_minimum": min = value; break;
        case "air_temperature_maximum": max = value; break;
        case "precipitation_range": range = value; break;
        default: break;
      }
    }

    StringBuilder sb = new StringBuilder(day).append(":");
    if (precis != null) sb.append(" ").append(precis);
    if (min != null && max != null) sb.append(" Min ").append(min).append("°C, max ").append(max).append("°C.");
    else if (min != null) sb.append(" Min ").append(min).append("°C.");
    else if (max != null) sb.append(" Max ").append(max).append("°C.");
    if (chance != null) sb.append(" Chance of rain ").append(chance).append(".");
    if (range != null) sb.append(" Rain ").append(range).append(".");
    return sb.toString();
  }

  private static String text(Element root, String tag)
  {
    NodeList nl = root.getElementsByTagName(tag);
    return nl.getLength() == 0 ? "" : nl.item(0).getTextContent().trim();
  }

  // ---------------------------------------------------------------- helpers

  private static byte[] download(String url) throws Exception
  {
    URLConnection c = URI.create(url).toURL().openConnection();
    c.setConnectTimeout(TIMEOUT_MS);
    c.setReadTimeout(TIMEOUT_MS);
    try (InputStream in = c.getInputStream()) { return in.readAllBytes(); }
  }

  private static double distanceKm(double lat1, double lon1, double lat2, double lon2)
  {
    double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
    double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
             + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
             * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }

  /** Command-line test: java -cp "classes:lib/*" xcispkg.BomForecast <lat> <lon> */
  public static void main(String[] args) throws Exception
  {
    if (args.length != 2) {
      System.out.println("Usage: java -cp \"classes:lib/*\" xcispkg.BomForecast <lat> <lon>");
      return;
    }
    String block = forecastBlock(List.of(
        new Device("test location", Double.parseDouble(args[0]), Double.parseDouble(args[1]))));
    System.out.println(block.isEmpty() ? "No BoM forecast town within " + (int) MAX_DISTANCE_KM + " km." : block);
  }
}
