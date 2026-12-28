package by.park.vacancy.config;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Central configuration for CSS selectors, URLs, and HTTP defaults.
 * Search keywords live in {@code search-filters.txt}.
 */
public final class ScraperConfig {

    private ScraperConfig() {
    }

    public static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    public static final String HH_API_USER_AGENT = "PVTQAFinder/1.0 (htp-qa-jobs@users.noreply.github.com)";
    public static final int CONNECT_TIMEOUT_MS = 3_000;
    public static final int READ_TIMEOUT_MS = 4_000;
    public static final int AGGREGATOR_TIMEOUT_MS = 8_000;
    public static final int CATALOG_TIMEOUT_MS = 10_000;
    public static final int THREAD_POOL_SIZE = 35;
    public static final int HTTP_RETRY_ATTEMPTS = 1;
    public static final int VACANCY_PERIOD_DAYS = 3;

    public static final String PARK_RESIDENTS_URL = "https://park.by/residents/";
    public static final String PARK_BASE_URL = "https://park.by";

    public static final String PARK_RESIDENT_CARD = ".news-list .news-item";
    public static final String PARK_COMPANY_NAME = ".news-title";
    public static final String PARK_PROFILE_LINK = "a[href*='/residents/']";
    public static final String PARK_NEXT_PAGE = "#ajax_next_page";
    public static final String PARK_PAGEN_PARAM = "PAGEN_1";

    public static final String PARK_INFO_ITEM = ".info-list .info-item";
    public static final String PARK_INFO_TITLE = ".info-title";
    public static final String PARK_INFO_VALUE_LINK = ".info-value a[href]";

    public static final String OUTPUT_CSV = "found_vacancies.csv";

    private static final List<Pattern> SOCIAL_HOST_PATTERNS = List.of(
            Pattern.compile("(^|\\.)vk\\.com", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(^|\\.)instagram\\.com", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(^|\\.)linkedin\\.com", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(^|\\.)facebook\\.com", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(^|\\.)t\\.me", Pattern.CASE_INSENSITIVE)
    );

    public static boolean isSocialUrl(String url) {
        if (url == null || url.isBlank()) {
            return true;
        }
        String lower = url.toLowerCase();
        for (Pattern p : SOCIAL_HOST_PATTERNS) {
            if (p.matcher(lower).find()) {
                return true;
            }
        }
        return lower.contains("vk.com") || lower.contains("instagram.com")
                || lower.contains("linkedin.com") || lower.contains("facebook.com")
                || lower.contains("t.me/");
    }
}
