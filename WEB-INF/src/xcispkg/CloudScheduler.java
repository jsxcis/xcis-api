package xcispkg;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Checks in with xcis.com.au every CLOUD_CHECKIN_SECONDS (default 300) while the gateway is linked
 * (see CloudLink). Registered in web.xml as a listener. Only failures are logged, and a repeat of the
 * same failure only once, so a long internet outage doesn't fill the log.
 */
public class CloudScheduler implements ServletContextListener
{
	private ScheduledExecutorService executor;
	private String lastLogged;

	@Override
	public void contextInitialized(ServletContextEvent sce)
	{
		int interval = CloudLink.checkinSeconds();
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "xcis-cloud-checkin");
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(() -> {
			if (!CloudLink.linked()) return;
			try
			{
				CloudLink.checkin();
				if (lastLogged != null) System.out.println("CloudScheduler: check-in with xcis.com.au working again");
				lastLogged = null;
			}
			catch (CloudLink.CloudException e)
			{
				if (!e.getMessage().equals(lastLogged)) System.out.println("CloudScheduler: check-in failed: " + e.getMessage());
				lastLogged = e.getMessage();
			}
			catch (Throwable t)
			{
				// Never let an exception stop future check-ins.
				System.out.println("CloudScheduler: check-in problem: " + t);
			}
		}, 20, interval, TimeUnit.SECONDS);
		System.out.println("CloudScheduler: checking in with " + CloudLink.cloudUrl() + " every " + interval + "s when linked");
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
