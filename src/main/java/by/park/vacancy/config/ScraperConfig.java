package by.park.vacancy.config;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Central configuration for CSS selectors, URLs, and keyword lists.
 * Adjust selectors here when park.by or target sites change layout.
 */
public final class ScraperConfig {

    private ScraperConfig() {
    }

  // --- HTTP ---
    public static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    public static final int CONNECT_TIMEOUT_MS = 7_000;
    public static final int READ_TIMEOUT_MS = 10_000;
    public static final int THREAD_POOL_SIZE = 12;

    // --- park.by residents catalog ---
    public static final String PARK_RESIDENTS_URL = "https://park.by/residents/";
    public static final String PARK_BASE_URL = "https://park.by";

    /** Resident cards on catalog / AJAX fragment. */
    public static final String PARK_RESIDENT_CARD = ".news-list .news-item";
    public static final String PARK_COMPANY_NAME = ".news-title";
    /** First link inside card leading to resident profile. */
    public static final String PARK_PROFILE_LINK = "a[href*='/residents/']";
    /** “Load more” pagination control (?PAGEN_1=…). */
    public static final String PARK_NEXT_PAGE = "#ajax_next_page";
    public static final String PARK_PAGEN_PARAM = "PAGEN_1";

    /** Resident profile: block with official site link. */
    public static final String PARK_INFO_ITEM = ".info-list .info-item";
    public static final String PARK_INFO_TITLE = ".info-title";
    public static final String PARK_INFO_VALUE_LINK = ".info-value a[href]";

    // --- Career discovery ---
    public static final List<String> CAREER_LINK_HINTS = List.of(
            "career", "careers", "job", "jobs", "vacanc", "vakans", "karer", "карьер", "ваканс", "работа"
    );

    public static final List<String> STANDARD_CAREER_PATHS = List.of(
            "/careers", "/career", "/jobs", "/vacancies", "/vakansii", "/karera"
    );

    /** Job titles (vacancy headings / link text only — not full page body). */
    public static final List<Pattern> QA_JOB_TITLE_PATTERNS = List.of(
            Pattern.compile("(?iu)\\bавтотестировщик\\w*\\b"),
            Pattern.compile("(?iu)\\bтестировщик(?!\\s+по\\s+1с)\\w*\\b"),
            Pattern.compile("(?iu)\\bинженер\\s+по\\s+(автоматизированному\\s+)?тестированию\\b"),
            Pattern.compile("(?iu)\\bспециалист\\s+по\\s+(автоматизированному\\s+)?тестированию\\b"),
            Pattern.compile("(?iu)\\bинженер[-\\s]?qa\\b"),
            Pattern.compile("(?iu)\\bqa\\s*/\\s*aqa\\b"),
            Pattern.compile("(?iu)\\bqa\\s+(automation\\s+)?engineer\\b"),
            Pattern.compile("(?iu)\\bqa\\s+specialist\\b"),
            Pattern.compile("(?iu)\\baqa\\s+engineer\\b"),
            Pattern.compile("(?iu)\\btest\\s+automation\\s+engineer\\b"),
            Pattern.compile("(?iu)\\bquality\\s+assurance\\s+engineer\\b"),
            Pattern.compile("(?iu)\\bsdet\\b")
    );

    public static final List<String> VACANCY_URL_HINTS = List.of(
            "vacanc", "vakans", "/job", "jobs", "karera", "career", "position", "opening"
    );

    public static final List<String> NON_VACANCY_PATH_SEGMENTS = List.of(
            "/services/", "/service/", "/consulting", "/product", "/solutions",
            "/about", "/news/", "/blog/", "/contact", "/portfolio"
    );

    public static final List<String> STACK_KEYWORDS = List.of(
            "Java", "JUnit", "TestNG", "Selenium", "Selenide", "Rest Assured", "Playwright"
    );

    public static final String PRIORITY_HIGH = "HIGH_PRIORITY (Java)";
    public static final String PRIORITY_GENERAL = "GENERAL_QA";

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