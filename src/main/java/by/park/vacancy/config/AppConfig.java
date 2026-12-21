package by.park.vacancy.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private final int parkMaxCatalogPages;
    private final boolean telegramEnabled;
    private final String telegramBotToken;
    private final String telegramChatId;
    private final boolean schedulerEnabled;
    private final int schedulerIntervalDays;
    private final String searchFiltersFile;

    public AppConfig(
            int parkMaxCatalogPages,
            boolean telegramEnabled,
            String telegramBotToken,
            String telegramChatId,
            boolean schedulerEnabled,
            int schedulerIntervalDays,
            String searchFiltersFile) {
        this.parkMaxCatalogPages = parkMaxCatalogPages;
        this.telegramEnabled = telegramEnabled;
        this.telegramBotToken = telegramBotToken != null ? telegramBotToken.trim() : "";
        this.telegramChatId = telegramChatId != null ? telegramChatId.trim() : "";
        this.schedulerEnabled = schedulerEnabled;
        this.schedulerIntervalDays = schedulerIntervalDays;
        this.searchFiltersFile = searchFiltersFile != null ? searchFiltersFile.trim() : "";
    }

    public static AppConfig load() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            log.warn("Could not load application.properties: {}", e.getMessage());
        }
        return fromProperties(props);
    }

    static AppConfig fromProperties(Properties props) {
        int maxPages = parseNonNegativeInt(props.getProperty("park.max.catalog.pages", "0"), "park.max.catalog.pages");
        boolean enabled = Boolean.parseBoolean(props.getProperty("telegram.enabled", "false"));
        String token = envOrProperty("TELEGRAM_BOT_TOKEN", props.getProperty("telegram.bot.token"));
        String chatId = envOrProperty("TELEGRAM_CHAT_ID", props.getProperty("telegram.chat.id"));
        boolean schedulerEnabled = Boolean.parseBoolean(props.getProperty("scheduler.enabled", "false"));
        int intervalDays = parsePositiveInt(
                props.getProperty("scheduler.interval.days", "3"),
                "scheduler.interval.days",
                3);
        String filtersFile = firstNonBlank(
                System.getenv("FILTERS_FILE"),
                props.getProperty("search.filters.file"));
        return new AppConfig(maxPages, enabled, token, chatId, schedulerEnabled, intervalDays, filtersFile);
    }

    /** Environment variables override application.properties (recommended for secrets). */
    static String envOrProperty(String envKey, String propertyValue) {
        String fromEnv = System.getenv(envKey);
        if (fromEnv != null && !fromEnv.trim().isEmpty()) {
            return fromEnv.trim();
        }
        return firstNonBlank(propertyValue);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static int parseNonNegativeInt(String raw, String key) {
        try {
            int value = Integer.parseInt(raw != null ? raw.trim() : "0");
            if (value < 0) {
                log.warn("{} must be >= 0, using 0", key);
                return 0;
            }
            return value;
        } catch (NumberFormatException e) {
            log.warn("Invalid {} value '{}', using 0", key, raw);
            return 0;
        }
    }

    private static int parsePositiveInt(String raw, String key, int defaultValue) {
        try {
            int value = Integer.parseInt(raw != null ? raw.trim() : String.valueOf(defaultValue));
            if (value < 1) {
                log.warn("{} must be >= 1, using {}", key, defaultValue);
                return defaultValue;
            }
            return value;
        } catch (NumberFormatException e) {
            log.warn("Invalid {} value '{}', using {}", key, raw, defaultValue);
            return defaultValue;
        }
    }

    public int getParkMaxCatalogPages() {
        return parkMaxCatalogPages;
    }

    public boolean isTelegramEnabled() {
        return telegramEnabled;
    }

    public String getTelegramBotToken() {
        return telegramBotToken;
    }

    public String getTelegramChatId() {
        return telegramChatId;
    }

    public boolean isTelegramConfigured() {
        return telegramEnabled && !telegramBotToken.isEmpty() && !telegramChatId.isEmpty();
    }

    public boolean isSchedulerEnabled() {
        return schedulerEnabled;
    }

    public int getSchedulerIntervalDays() {
        return schedulerIntervalDays;
    }

    public String getSearchFiltersFile() {
        return searchFiltersFile;
    }
}
