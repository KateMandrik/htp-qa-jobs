package by.park.vacancy;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.schedule.JobScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("PVT QA vacancy finder started");
        AppConfig appConfig = AppConfig.load();
        boolean runOnce = Arrays.asList(args).contains("--once");

        try {
            if (appConfig.isSchedulerEnabled() && !runOnce) {
                new JobScheduler(appConfig).start();
            } else {
                new VacancyRunService(appConfig).runOnce();
            }
        } catch (Exception e) {
            log.error("Fatal error: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}