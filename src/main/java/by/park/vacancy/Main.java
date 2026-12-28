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
        enableWindowsTrustStore();
        try {
            AppConfig appConfig = AppConfig.load();
            boolean runOnce = Arrays.asList(args).contains("--once");
            VacancyRunService runService = AppComponents.createRunService(appConfig);

            if (appConfig.isSchedulerEnabled() && !runOnce) {
                new JobScheduler(runService, appConfig.getSchedulerIntervalDays()).start();
            } else {
                runService.runOnce();
            }
        } catch (Exception e) {
            log.error("Fatal error: {}", e.getMessage(), e);
            System.exit(1);
        }
    }

    private static void enableWindowsTrustStore() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win") && System.getProperty("javax.net.ssl.trustStoreType") == null) {
            System.setProperty("javax.net.ssl.trustStoreType", "Windows-ROOT");
        }
    }
}
