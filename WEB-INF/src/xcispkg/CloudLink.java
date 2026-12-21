package xcispkg;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Properties;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * This gateway's link to xcis.com.au (the xcis-cloud app on 246), for off-farm access.
 *
 * A gateway admin gets a 6-digit code on gauge.xcis.com.au/cloud/link and enters it in the app
 * (Settings > Off-farm Access). link() sends it to the cloud over the VPN; the first time, the cloud
 * answers with this gateway's generated ID and a secret, which are kept in
 * /opt/tomcat/conf/xcis-cloud-link.properties (readable by tomcat only). After that CloudScheduler
 * checks in every few minutes, so the cloud knows the gateway is up and at which VPN address.
 *
 * Settings in XCIS_CONFIG.txt (all optional):
 *   CLOUD_URL              default http://172.27.224.1:8080/xcis-cloud  (246 over the VPN)
 *   CLOUD_CHECKIN_SECONDS  default 300 (minimum 60)
 *
 * The secret is never logged or sent to the app.
 */
public final class CloudLink
{
	static final String DEFAULT_URL = "http://172.27.224.1:8080/xcis-cloud";
	private static final Path FILE = Paths.get(System.getProperty("xcis.cloud.link", "/opt/tomcat/conf/xcis-cloud-link.properties"));
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	// What the last check-in found, for the status page. Kept in memory only.
	private static volatile String lastCheckinAt;
	private static volatile String lastError;
	private static volatile String gatewayName;
	private static volatile JSONArray access;
	private static String signingKeyText;
	private static PublicKey signingKeyParsed;

	/** An error to show in the app, with the HTTP status to answer with. */
	static final class CloudException extends Exception
	{
		private static final long serialVersionUID = 1L;
		final int status;

		CloudException(int status, String message)
		{
			super(message);
			this.status = status;
		}
	}

	private CloudLink() { }

	/** Linked or not, and what the cloud said last. withAccess adds who has access (for admins). */
	public static JSONObject status(boolean withAccess)
	{
		Properties id = identity();
		JSONObject out = new JSONObject().put("linked", id != null);
		if (id != null)
		{
			out.put("gatewayID", id.getProperty("gatewayID"))
				.put("linkedAt", id.getProperty("linkedAt", ""))
				.put("name", gatewayName == null ? JSONObject.NULL : gatewayName)
				.put("lastCheckinAt", lastCheckinAt == null ? JSONObject.NULL : lastCheckinAt)
				.put("lastError", lastError == null ? JSONObject.NULL : lastError);
			if (withAccess) out.put("access", access == null ? new JSONArray() : access);
		}
		return out;
	}

	/**
	 * Links an xcis.com.au account to this gateway with the code the account holder got on the site.
	 * gatewayUserID is the user on this gateway the account will act as; name is used if the gateway is new.
	 */
	public static synchronized JSONObject link(String code, String gatewayUserID, String name) throws CloudException
	{
		JSONObject body = new JSONObject()
			.put("code", code == null ? "" : code)
			.put("gatewayUserID", gatewayUserID)
			.put("version", version());
		if (name != null && !name.isBlank()) body.put("name", name.trim());
		Properties id = identity();
		if (id != null)
		{
			body.put("gatewayID", id.getProperty("gatewayID")).put("secret", id.getProperty("secret"));
		}
		JSONObject res = call("/gw-api/link", body);
		String secret = res.optString("secret", "");
		if (!secret.isEmpty())
		{
			Properties p = new Properties();
			p.setProperty("gatewayID", res.getString("gatewayID"));
			p.setProperty("secret", secret);
			p.setProperty("linkedAt", LocalDateTime.now().format(TIME));
			save(p);
			System.out.println("CloudLink: this gateway is now " + res.getString("gatewayID") + " on xcis.com.au");
		}
		res.remove("secret");
		remember(res);
		JSONObject linked = res.optJSONObject("linked");
		System.out.println("CloudLink: linked " + (linked == null ? "an account" : linked.optString("email"))
			+ " as gateway user " + gatewayUserID);
		return res;
	}

	/** Tells the cloud this gateway is up. Does nothing if the gateway isn't linked. */
	public static JSONObject checkin() throws CloudException
	{
		Properties id = identity();
		if (id == null) throw new CloudException(409, "This gateway isn't linked to xcis.com.au yet");
		try
		{
			JSONObject res = call("/gw-api/checkin", credentials(id).put("version", version()));
			remember(res);
			return res;
		}
		catch (CloudException e)
		{
			lastError = e.getMessage();
			throw e;
		}
	}

	/** Removes an account's off-farm access to this gateway. */
	public static JSONObject unlink(String email) throws CloudException
	{
		Properties id = identity();
		if (id == null) throw new CloudException(409, "This gateway isn't linked to xcis.com.au yet");
		JSONObject res = call("/gw-api/unlink", credentials(id).put("email", email == null ? "" : email));
		access = res.optJSONArray("access");
		System.out.println("CloudLink: removed off-farm access for " + email);
		return res;
	}

	public static boolean linked()
	{
		return identity() != null;
	}

	// ---------------------------------------------------------------- helpers

	/** This gateway's ID on xcis.com.au, or null if not linked. */
	public static String gatewayID()
	{
		Properties id = identity();
		return id == null ? null : id.getProperty("gatewayID");
	}

	/** The cloud's public key for off-farm requests (see CloudAssertion), or null if not known yet. */
	public static synchronized PublicKey signingKey()
	{
		Properties id = identity();
		String b64 = id == null ? "" : id.getProperty("signingKey", "");
		if (b64.isEmpty()) return null;
		if (!b64.equals(signingKeyText))
		{
			try
			{
				signingKeyParsed = KeyFactory.getInstance("Ed25519")
					.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(b64)));
				signingKeyText = b64;
			}
			catch (GeneralSecurityException | IllegalArgumentException e)
			{
				System.out.println("CloudLink: the stored cloud signing key is not valid: " + e.getMessage());
				return null;
			}
		}
		return signingKeyParsed;
	}

	private static void remember(JSONObject res) throws CloudException
	{
		String key = res.optString("signingKey", "");
		if (!key.isEmpty())
		{
			synchronized (CloudLink.class)
			{
				Properties id = identity();
				if (id != null && !key.equals(id.getProperty("signingKey")))
				{
					id.setProperty("signingKey", key);
					save(id);
					System.out.println("CloudLink: stored the cloud's signing key for off-farm access");
				}
			}
		}
		res.remove("signingKey");
		lastCheckinAt = LocalDateTime.now().format(TIME);
		lastError = null;
		if (res.has("name")) gatewayName = res.optString("name", null);
		if (res.has("access")) access = res.optJSONArray("access");
	}

	private static JSONObject credentials(Properties id)
	{
		return new JSONObject().put("gatewayID", id.getProperty("gatewayID")).put("secret", id.getProperty("secret"));
	}

	private static JSONObject call(String path, JSONObject body) throws CloudException
	{
		String url = cloudUrl() + path;
		HttpResponse<String> res;
		try
		{
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(20))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
				.build();
			res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		}
		catch (IOException e)
		{
			throw new CloudException(502, "Can't reach xcis.com.au (" + e.getClass().getSimpleName()
				+ "). Check the gateway's internet and VPN connection.");
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
			throw new CloudException(502, "Interrupted while calling xcis.com.au");
		}
		catch (IllegalArgumentException e)
		{
			throw new CloudException(500, "CLOUD_URL in XCIS_CONFIG.txt is not a valid address");
		}
		JSONObject json;
		try
		{
			json = new JSONObject(res.body());
		}
		catch (JSONException e)
		{
			throw new CloudException(502, "xcis.com.au gave an unexpected answer (HTTP " + res.statusCode() + ")");
		}
		if (res.statusCode() != 200)
		{
			String msg = json.optString("error", "xcis.com.au refused the request (HTTP " + res.statusCode() + ")");
			int status = res.statusCode() == 429 ? 429 : res.statusCode() >= 500 ? 502 : 400;
			throw new CloudException(status, msg);
		}
		return json;
	}

	static String cloudUrl()
	{
		String url = DEFAULT_URL;
		try
		{
			url = Db.config().getOrDefault("CLOUD_URL", DEFAULT_URL).trim();
		}
		catch (IOException e)
		{
			// Use the default.
		}
		while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
		return url;
	}

	static int checkinSeconds()
	{
		try
		{
			return Math.max(60, Integer.parseInt(Db.config().getOrDefault("CLOUD_CHECKIN_SECONDS", "300").trim()));
		}
		catch (IOException | NumberFormatException e)
		{
			return 300;
		}
	}

	/** The xcis-api commit deploy-pi.sh recorded, e.g. "xcis-api 85472fa". */
	static String version()
	{
		Path p = Paths.get("/opt/tomcat/deploy-state/xcis-api/last-deploy");
		try
		{
			String first = Files.readAllLines(p, StandardCharsets.UTF_8).stream().findFirst().orElse("");
			return "xcis-api " + first.replaceFirst("^commit\\s+", "").trim();
		}
		catch (IOException e)
		{
			return "xcis-api";
		}
	}

	private static synchronized Properties identity()
	{
		if (!Files.isRegularFile(FILE)) return null;
		Properties p = new Properties();
		try (InputStream in = Files.newInputStream(FILE))
		{
			p.load(in);
		}
		catch (IOException e)
		{
			System.out.println("CloudLink: can't read " + FILE + ": " + e.getMessage());
			return null;
		}
		String id = p.getProperty("gatewayID", "");
		String secret = p.getProperty("secret", "");
		return id.isEmpty() || secret.isEmpty() ? null : p;
	}

	/** Writes the identity file readable by tomcat only, replacing it in one step. */
	private static synchronized void save(Properties p) throws CloudException
	{
		Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
		try
		{
			Files.deleteIfExists(tmp);
			Files.createFile(tmp, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
			try (OutputStream out = Files.newOutputStream(tmp))
			{
				p.store(out, "This gateway's identity on xcis.com.au. Keep private: the secret logs in as this gateway.");
			}
			try
			{
				Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			}
			catch (AtomicMoveNotSupportedException e)
			{
				Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
			}
		}
		catch (IOException e)
		{
			throw new CloudException(500, "Linked, but couldn't save the gateway's identity to " + FILE
				+ " (" + e.getMessage() + "). Link again once that's fixed.");
		}
	}
}
