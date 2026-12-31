package by.park.vacancy;

import by.park.vacancy.config.AppConfig;
import by.park.vacancy.export.CsvExporter;
import by.park.vacancy.history.HistoryRepository;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.notify.TelegramNotifier;
import by.park.vacancy.park.PvtCompanyCache;
import by.park.vacancy.source.VacancySource;
import by.park.vacancy.vacancy.ItQaFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class VacancyRunService {

    private static final Logger log = LoggerFactory.getLogger(VacancyRunService.class);

    private final AppConfig appConfig;
    private final PvtCompanyCache pvtCache;
    private final List<VacancySource> sources;
    private final HistoryRepository history;
    private final CsvExporter csvExporter;
    private final TelegramNotifier telegramNotifier;
    private final Path outputPath;

    public VacancyRunService(
            AppConfig appConfig,
            PvtCompanyCache pvtCache,
            List<VacancySource> sources,
            HistoryRepository history,
            CsvExporter csvExporter,
            TelegramNotifier telegramNotifier,
            Path outputPath) {
        this.appConfig = appConfig;
        this.pvtCache = pvtCache;
        this.sources = sources;
        this.history = history;
        this.csvExporter = csvExporter;
        this.telegramNotifier = telegramNotifier;
        this.outputPath = outputPath;
    }

    public void runOnce() throws Exception {
        long runStarted = System.nanoTime();
        log.info("Starting QA vacancy scan across {} sources (PVT cache size={})",
                sources.size(), pvtCache.size());

        long collectStarted = System.nanoTime();
        Map<String, List<VacancyResult>> readyBySource = pollSourcesInParallel();
        printStep("collect", collectStarted);

        long filterStarted = System.nanoTime();
        List<VacancyResult> collected = new ArrayList<>();
        int pvtCount = 0;
        int droppedNonIt = 0;
        for (VacancySource source : sources) {
            List<VacancyResult> ready = readyBySource.getOrDefault(source.sourceName(), List.of());
            for (VacancyResult vacancy : ready) {
                if (!ItQaFilter.accept(vacancy)) {
                    droppedNonIt++;
                    continue;
                }
                if (history.isDuplicate(vacancy, collected)) {
                    continue;
                }
                boolean pvt = pvtCache.isResident(vacancy.getCompanyName(), vacancy.getWebsite());
                if (pvt) {
                    pvtCount++;
                }
                collected.add(vacancy.withPvtResident(pvt).withNew(true));
            }
        }
        printStep("filter-and-dedup", filterStarted);
        log.info("Kept {} IT vacancies, {} of them PVT residents, dropped {} non-IT",
                collected.size(), pvtCount, droppedNonIt);

        long publishStarted = System.nanoTime();
        boolean notified = telegramNotifier.notifyNewVacancies(collected);
        if (!notified && appConfig.isTelegramConfigured()) {
            throw new IllegalStateException(
                    "Telegram delivery failed; history was not updated so vacancies stay unmarked");
        }
        if (notified) {
            for (VacancyResult vacancy : collected) {
                history.record(vacancy);
            }
        }
        printStep("publish", publishStarted);

        csvExporter.write(outputPath, collected);
        printStep("total", runStarted);
        log.info("Done. New vacancies this run: {}", collected.size());
    }

    private Map<String, List<VacancyResult>> pollSourcesInParallel() {
        Map<String, List<VacancyResult>> readyBySource = new LinkedHashMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, sources.size()));
        try {
            Map<String, Future<TimedVacancies>> futures = new LinkedHashMap<>();
            for (VacancySource source : sources) {
                futures.put(source.sourceName(), pool.submit(() -> collectReady(source)));
            }
            for (VacancySource source : sources) {
                try {
                    TimedVacancies timed = futures.get(source.sourceName()).get();
                    readyBySource.put(source.sourceName(), timed.vacancies);
                    printSeconds(source.sourceName(), timed.seconds);
                } catch (Exception e) {
                    log.error("Source {} failed: {}", source.sourceName(), e.getMessage(), e);
                    readyBySource.put(source.sourceName(), List.of());
                    printSeconds(source.sourceName(), 0);
                }
            }
        } finally {
            pool.shutdownNow();
        }
        return readyBySource;
    }

    private TimedVacancies collectReady(VacancySource source) {
        long started = System.nanoTime();
        List<VacancyResult> previews = source.fetchLatestVacancies(history::alreadyProcessed);
        List<VacancyResult> ready = new ArrayList<>();
        int skipped = 0;
        for (VacancyResult preview : previews) {
            if (preview == null) {
                continue;
            }
            if (history.alreadyProcessed(preview) || history.isRecentCompanyTitleDuplicate(preview)) {
                skipped++;
                continue;
            }
            ready.add(preview);
        }
        log.info("Source {}: previews={}, skippedEarly={}, ready={}",
                source.sourceName(), previews.size(), skipped, ready.size());
        return new TimedVacancies(ready, secondsSince(started));
    }

    private static void printStep(String step, long startedNanos) {
        printSeconds(step, secondsSince(startedNanos));
    }

    private static void printSeconds(String step, double seconds) {
        String line = String.format(Locale.ROOT, "STEP %s: %.2f s", step, seconds);
        System.out.println(line);
        log.info(line);
    }

    private static double secondsSince(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000_000.0;
    }

    private record TimedVacancies(List<VacancyResult> vacancies, double seconds) {
    }
}
