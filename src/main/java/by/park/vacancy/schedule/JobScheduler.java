package by.park.vacancy.schedule;

import by.park.vacancy.VacancyRunService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class JobScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobScheduler.class);

    private final VacancyRunService runService;
    private final int intervalDays;

    public JobScheduler(VacancyRunService runService, int intervalDays) {
        this.runService = runService;
        this.intervalDays = intervalDays;
    }

    public void start() {
        long intervalMs = TimeUnit.DAYS.toMillis(intervalDays);
        log.info("Scheduler enabled: full catalog every {} day(s)", intervalDays);

        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "vacancy-scheduler");
            t.setDaemon(false);
            return t;
        });

        executor.scheduleWithFixedDelay(this::safeRun, 0, intervalMs, TimeUnit.MILLISECONDS);
    }

    private void safeRun() {
        try {
            runService.runOnce();
        } catch (Exception e) {
            log.error("Scheduled run failed: {}", e.getMessage(), e);
        }
    }
}
