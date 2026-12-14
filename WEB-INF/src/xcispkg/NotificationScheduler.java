package xcispkg;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Runs NotificationService.checkAll() in the background while xcis-api is
 * deployed. Registered in web.xml as a listener.
 *
 * Optional settings in XCIS_CONFIG.txt (read at Tomcat start):
 *   NOTIFY_ENABLED           false to turn off notification emails (default true)
 *   NOTIFY_INTERVAL_SECONDS  how often to check readings (default 60, minimum 15)
 */
public class NotificationScheduler implements ServletContextListener
{
	private ScheduledExecutorService executor;

	@Override
	public void contextInitialized(ServletContextEvent sce)
	{
		String enabled = "true";
		try
		{
			enabled = Db.config().getOrDefault("NOTIFY_ENABLED", "true").trim();
		}
		catch (Exception e)
		{
			System.out.println("NotificationScheduler: could not read " + Db.configPath() + ": " + e.getMessage());
		}
		if ("false".equalsIgnoreCase(enabled))
		{
			System.out.println("NotificationScheduler: NOTIFY_ENABLED=false, notifications are off");
			return;
		}
		int interval = Math.max(15, NotificationService.configInt("NOTIFY_INTERVAL_SECONDS", 60));

		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "xcis-notifications");
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(() -> {
			try
			{
				int sent = NotificationService.checkAll();
				if (sent > 0) System.out.println("Notifications: sent " + sent + " email(s)");
			}
			catch (Throwable t)
			{
				// Never let an exception stop future checks.
				System.out.println("Notifications: check failed: " + t);
			}
		}, 30, interval, TimeUnit.SECONDS);
		System.out.println("NotificationScheduler: checking every " + interval + "s");
	}

	@Override
	public void contextDestroyed(ServletContextEvent sce)
	{
		if (executor == null) return;
		executor.shutdownNow();
		try
		{
			executor.awaitTermination(10, TimeUnit.SECONDS);
		}
		catch (InterruptedException e)
		{
			Thread.currentThread().interrupt();
		}
	}
}
