package xcispkg;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Single place that opens database connections for xcis-api.
 *
 * Credentials are read from the same file xcismeshserver uses
 * (default /home/xcisadmin/XCIS_CONFIG.txt), so the database password lives
 * in one place instead of being compiled into the Java classes.
 *
 * The file location can be overridden with the system property
 * "xcis.config" or the environment variable XCIS_CONFIG.
 * The file is re-read when it changes, so a password change needs no rebuild.
 */
public final class Db
{
	private static final String DEFAULT_CONFIG = "/home/xcisadmin/XCIS_CONFIG.txt";

	private static Map<String, String> cached = null;
	private static long cachedModified = -1;

	static
	{
		try
		{
			Class.forName("com.mysql.cj.jdbc.Driver");
		}
		catch (ClassNotFoundException e)
		{
			try
			{
				Class.forName("com.mysql.jdbc.Driver");
			}
			catch (ClassNotFoundException e2)
			{
				System.out.println("Db: MySQL JDBC driver not found in WEB-INF/lib");
			}
		}
	}

	private Db() { }

	public static Path configPath()
	{
		String p = System.getProperty("xcis.config");
		if (p == null || p.isBlank()) p = System.getenv("XCIS_CONFIG");
		if (p == null || p.isBlank())
		{
			// Linux is case-sensitive: accept either XCIS_CONFIG.txt or XCIS_CONFIG.TXT.
			Path lower = Paths.get(DEFAULT_CONFIG);
			Path upper = Paths.get(DEFAULT_CONFIG.replace(".txt", ".TXT"));
			return (!Files.exists(lower) && Files.exists(upper)) ? upper : lower;
		}
		return Paths.get(p);
	}

	/** Parsed KEY=VALUE pairs from XCIS_CONFIG.txt (re-read if the file changed). */
	public static synchronized Map<String, String> config() throws IOException
	{
		Path path = configPath();
		long modified = Files.getLastModifiedTime(path).toMillis();
		if (cached == null || modified != cachedModified)
		{
			Map<String, String> values = new HashMap<>();
			try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8))
			{
				String line;
				while ((line = reader.readLine()) != null)
				{
					line = line.trim();
					if (line.isEmpty() || line.startsWith("#")) continue;
					int eq = line.indexOf('=');
					if (eq <= 0) continue;
					values.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
				}
			}
			cached = values;
			cachedModified = modified;
		}
		return cached;
	}

	/** Opens a new connection to the XCIS database. Caller must close it. */
	public static Connection connect() throws SQLException
	{
		Map<String, String> cfg;
		try
		{
			cfg = config();
		}
		catch (IOException e)
		{
			throw new SQLException("Cannot read database settings from " + configPath() + ": " + e.getMessage(), e);
		}
		String user = cfg.get("DB_USER");
		String pass = cfg.get("DB_PASS");
		String name = cfg.getOrDefault("DB_NAME", "XCIS_CENTRAL");
		if (user == null || pass == null)
		{
			throw new SQLException("DB_USER / DB_PASS missing from " + configPath());
		}
		if (!name.matches("[A-Za-z0-9_]+"))
		{
			throw new SQLException("DB_NAME in " + configPath() + " is not a valid database name");
		}
		String url = "jdbc:mysql://localhost:3306/" + name + "?useSSL=false";
		return DriverManager.getConnection(url, user, pass);
	}
}
