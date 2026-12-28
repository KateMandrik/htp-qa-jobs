package by.park.vacancy.source;

import by.park.vacancy.http.PageFetcher;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.vacancy.TitleMatchStrategy;
import by.park.vacancy.vacancy.VacancyMatcher;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JobsDevByVacancySource implements VacancySource {

    private static final Logger log = LoggerFactory.getLogger(JobsDevByVacancySource.class);
    private static final Pattern VACANCY_ID = Pattern.compile("/vacancies/(\\d+)");
    private static final String BASE = "https://jobs.dev.by";
    private static final List<String> URLS = List.of(
            BASE + "/vacancies",
            searchUrl("QA"),
            searchUrl("тестировщик"),
            searchUrl("SDET")
    );

    private final PageFetcher pages;
    private final TitleMatchStrategy titleMatchStrategy;

    public JobsDevByVacancySource(PageFetcher pages, TitleMatchStrategy titleMatchStrategy) {
        this.pages = pages;
        this.titleMatchStrategy = titleMatchStrategy;
    }

    @Override
    public String sourceName() {
        return "jobs.dev.by";
    }

    @Override
    public List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed) {
        Map<String, VacancyResult> unique = new LinkedHashMap<>();
        Predicate<VacancyResult> processed = alreadyProcessed == null ? vacancy -> false : alreadyProcessed;
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(URLS.size());
        try {
            List<java.util.concurrent.Future<Document>> futures = new ArrayList<>();
            for (String url : URLS) {
                futures.add(pool.submit(() -> load(url)));
            }
            for (int i = 0; i < futures.size(); i++) {
                String url = URLS.get(i);
                try {
                    Document doc = futures.get(i).get(10, java.util.concurrent.TimeUnit.SECONDS);
                    for (Element card : doc.select(".vacancies-list-item")) {
                        VacancyResult preview = fromCard(card);
                        if (preview == null || processed.test(preview)) {
                            continue;
                        }
                        unique.putIfAbsent(preview.linkKey(), preview);
                    }
                } catch (Exception e) {
                    futures.get(i).cancel(true);
                    log.warn("jobs.dev.by {} failed: {}", url, e.getMessage());
                }
            }
        } finally {
            pool.shutdownNow();
        }
        log.info("jobs.dev.by collected {} QA previews", unique.size());
        return new ArrayList<>(unique.values());
    }

    private Document load(String url) throws Exception {
        try {
            return pages.get(url);
        } catch (Exception primary) {
            if (!isWindows() || !looksLikeTlsFailure(primary)) {
                throw primary;
            }
            log.warn("jobs.dev.by TLS failed for {}, retrying via Windows HTTP stack", url);
            return Jsoup.parse(fetchWithPowerShell(url), url);
        }
    }

    private static boolean looksLikeTlsFailure(Exception error) {
        String message = error.getMessage() == null ? "" : error.getMessage().toLowerCase();
        return message.contains("ssl") || message.contains("pkix") || message.contains("subject alternative");
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    static String fetchWithPowerShell(String url) throws Exception {
        Process process = new ProcessBuilder(
                "powershell",
                "-NoProfile",
                "-Command",
                "[Console]::OutputEncoding = [Text.Encoding]::UTF8; "
                        + "(Invoke-WebRequest -Uri '" + url.replace("'", "") + "' -UseBasicParsing -TimeoutSec 8).Content"
        ).redirectErrorStream(true).start();
        String body = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        int code = process.waitFor();
        if (code != 0 || body.isBlank()) {
            throw new IllegalStateException("PowerShell fetch failed for " + url + ": " + body);
        }
        return body;
    }

    VacancyResult fromCard(Element card) {
        Element titleLink = card.selectFirst("a.vacancies-list-item__link_block");
        if (titleLink == null) {
            return null;
        }
        String href = titleLink.absUrl("href");
        if (href.isBlank()) {
            href = titleLink.attr("href");
            if (href.startsWith("/")) {
                href = BASE + href;
            }
        }
        Matcher matcher = VACANCY_ID.matcher(href);
        if (!matcher.find()) {
            return null;
        }
        String id = matcher.group(1);
        String title = titleLink.text().trim();
        String url = BASE + "/vacancies/" + id;
        Optional<VacancyMatcher.MatchResult> match = titleMatchStrategy.match(title, url);
        if (match.isEmpty()) {
            return null;
        }
        Element companyEl = card.selectFirst(".vacancies-list-item__company");
        String company = companyEl == null ? "Компания не указана" : companyEl.text().trim();
        if (company.isBlank()) {
            company = "Компания не указана";
        }
        Element salaryEl = card.selectFirst(".vacancies-list-item__salary");
        String salary = salaryEl == null ? "" : salaryEl.text().trim();
        VacancyMatcher.MatchResult matched = match.get();
        return new VacancyResult(
                company,
                "",
                url,
                matched.jobTitle(),
                url,
                matched.priority(),
                matched.matchedKeywords(),
                false,
                salary,
                "",
                false,
                sourceName(),
                id,
                ""
        );
    }

    private static String searchUrl(String query) {
        return BASE + "/vacancies?filter%5Bsearch%5D="
                + URLEncoder.encode(query, StandardCharsets.UTF_8);
    }
}
