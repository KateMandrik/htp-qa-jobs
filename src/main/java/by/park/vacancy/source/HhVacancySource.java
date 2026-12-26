package by.park.vacancy.source;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.http.RawHttpClient;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;
import by.park.vacancy.vacancy.TitleMatchStrategy;
import by.park.vacancy.vacancy.VacancyMatcher;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

public final class HhVacancySource implements VacancySource {

    private static final Logger log = LoggerFactory.getLogger(HhVacancySource.class);
    private static final int BELARUS_AREA = 16;
    private static final int PER_PAGE = 100;
    private static final int MAX_PAGES = 3;
    private static final String SEARCH_TEXT = "QA OR Тестировщик OR SDET";
    private static final Pattern INITIAL_STATE = Pattern.compile(
            "<template[^>]*id=[\"']HH-Lux-InitialState[\"'][^>]*>(.*?)</template>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private final RawHttpClient http;
    private final TitleMatchStrategy titleMatchStrategy;
    private final ObjectMapper mapper = new ObjectMapper();

    public HhVacancySource(RawHttpClient http, TitleMatchStrategy titleMatchStrategy) {
        this.http = http;
        this.titleMatchStrategy = titleMatchStrategy;
    }

    @Override
    public String sourceName() {
        return "rabota.by";
    }

    @Override
    public List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed) {
        Map<String, VacancyResult> unique = new LinkedHashMap<>();
        Predicate<VacancyResult> processed = alreadyProcessed == null ? vacancy -> false : alreadyProcessed;
        boolean apiAvailable = true;
        for (int page = 0; page < MAX_PAGES; page++) {
            try {
                PageBatch batch;
                if (apiAvailable) {
                    try {
                        batch = fetchApiPage(page);
                    } catch (Exception apiError) {
                        log.warn("HH API unavailable ({}), switching to rabota.by HTML", apiError.getMessage());
                        apiAvailable = false;
                        batch = fetchHtmlPage(page);
                    }
                } else {
                    batch = fetchHtmlPage(page);
                }
                if (batch.rawCount == 0) {
                    break;
                }
                for (VacancyResult preview : batch.vacancies) {
                    if (preview == null || processed.test(preview)) {
                        continue;
                    }
                    unique.putIfAbsent(preview.linkKey(), preview);
                }
                if (batch.rawCount < PER_PAGE) {
                    break;
                }
            } catch (Exception e) {
                log.warn("rabota.by page {} failed: {}", page, e.getMessage());
                break;
            }
        }
        log.info("rabota.by collected {} QA previews", unique.size());
        return new ArrayList<>(unique.values());
    }

    private PageBatch fetchApiPage(int page) throws Exception {
        String url = "https://api.hh.ru/vacancies?area=" + BELARUS_AREA
                + "&text=" + URLEncoder.encode(SEARCH_TEXT, StandardCharsets.UTF_8)
                + "&per_page=" + PER_PAGE
                + "&period=" + ScraperConfig.VACANCY_PERIOD_DAYS
                + "&page=" + page;
        JsonNode root = mapper.readTree(http.get(url, Map.of(
                "User-Agent", ScraperConfig.HH_API_USER_AGENT,
                "HH-User-Agent", ScraperConfig.HH_API_USER_AGENT
        )));
        JsonNode items = root.path("items");
        List<VacancyResult> result = new ArrayList<>();
        if (!items.isArray()) {
            return new PageBatch(0, result);
        }
        for (JsonNode item : items) {
            VacancyResult preview = fromListItem(item);
            if (preview != null) {
                result.add(preview);
            }
        }
        return new PageBatch(items.size(), result);
    }

    private PageBatch fetchHtmlPage(int page) throws Exception {
        String url = "https://rabota.by/search/vacancy?area=" + BELARUS_AREA
                + "&items_on_page=" + PER_PAGE
                + "&page=" + page
                + "&period=" + ScraperConfig.VACANCY_PERIOD_DAYS
                + "&order_by=publication_time"
                + "&text=" + URLEncoder.encode(SEARCH_TEXT, StandardCharsets.UTF_8);
        String html = fetchHtml(url);
        JsonNode state = readInitialState(html);
        List<VacancyResult> result = new ArrayList<>();
        if (state == null) {
            return new PageBatch(0, result);
        }
        JsonNode vacancies = state.path("vacancySearchResult").path("vacancies");
        if (!vacancies.isArray()) {
            return new PageBatch(0, result);
        }
        for (JsonNode item : vacancies) {
            VacancyResult preview = fromSearchJson(item);
            if (preview != null) {
                result.add(preview);
            }
        }
        log.info("rabota.by HTML page {} parsed {}", page, result.size());
        return new PageBatch(vacancies.size(), result);
    }

    private record PageBatch(int rawCount, List<VacancyResult> vacancies) {
    }

    private static String fetchHtml(String url) throws Exception {
        return org.jsoup.Jsoup.connect(url)
                .userAgent(ScraperConfig.USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
                .timeout(ScraperConfig.AGGREGATOR_TIMEOUT_MS)
                .followRedirects(true)
                .maxBodySize(0)
                .execute()
                .body();
    }

    private JsonNode readInitialState(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }
        Matcher matcher = INITIAL_STATE.matcher(html);
        if (!matcher.find()) {
            Document doc = Jsoup.parse(html);
            Element template = doc.selectFirst("template#HH-Lux-InitialState");
            if (template == null) {
                return null;
            }
            try {
                return mapper.readTree(template.html());
            } catch (Exception e) {
                return null;
            }
        }
        try {
            String json = matcher.group(1)
                    .replace("&#34;", "\"")
                    .replace("&quot;", "\"");
            return mapper.readTree(org.jsoup.parser.Parser.unescapeEntities(json, false));
        } catch (Exception e) {
            log.warn("Cannot parse rabota.by initial state: {}", e.getMessage());
            return null;
        }
    }

    VacancyResult fromSearchJson(JsonNode item) {
        String id = item.path("vacancyId").asText("");
        String title = item.path("name").asText("");
        String url = item.path("links").path("desktop").asText("https://rabota.by/vacancy/" + id);
        Optional<VacancyMatcher.MatchResult> match = titleMatchStrategy.match(title, url);
        if (id.isBlank() || match.isEmpty()) {
            return null;
        }
        String company = firstNonBlank(
                item.path("company").path("visibleName").asText(""),
                item.path("company").path("name").asText(""),
                "Компания не указана"
        );
        String salary = compensationText(item.path("compensation"));
        String format = workFormat(item);
        VacancyMatcher.MatchResult matched = match.get();
        return new VacancyResult(
                company,
                item.path("company").path("companySiteUrl").asText(""),
                url,
                matched.jobTitle(),
                url,
                matched.priority(),
                matched.matchedKeywords(),
                false,
                salary,
                format,
                false,
                sourceName(),
                id,
                ""
        );
    }

    private static String compensationText(JsonNode compensation) {
        if (compensation == null || compensation.isMissingNode() || compensation.has("noCompensation")) {
            return "";
        }
        return salaryText(compensation);
    }

    private static String workFormat(JsonNode item) {
        JsonNode formats = item.path("workFormats");
        if (formats.isArray() && formats.size() > 0) {
            JsonNode first = formats.get(0).path("workFormatsElement");
            if (first.isArray() && first.size() > 0) {
                return first.get(0).asText("");
            }
            if (first.isTextual()) {
                return first.asText("");
            }
        }
        return item.path("@workSchedule").asText("");
    }

    @Override
    public VacancyResult fetchDetails(VacancyResult preview) {
        return preview;
    }

    VacancyResult fromListItem(JsonNode item) {
        String id = item.path("id").asText("");
        String title = item.path("name").asText("");
        Optional<VacancyMatcher.MatchResult> match = titleMatchStrategy.match(title, item.path("alternate_url").asText(""));
        if (id.isBlank() || match.isEmpty()) {
            return null;
        }
        String company = item.path("employer").path("name").asText("").trim();
        if (company.isBlank()) {
            company = "Компания не указана";
        }
        String url = item.path("alternate_url").asText("https://rabota.by/vacancy/" + id);
        String salary = salaryText(item.path("salary"));
        String format = item.path("schedule").path("name").asText("");
        VacancyMatcher.MatchResult matched = match.get();
        return new VacancyResult(
                company,
                item.path("employer").path("alternate_url").asText(""),
                url,
                matched.jobTitle(),
                url,
                matched.priority(),
                matched.matchedKeywords(),
                false,
                salary,
                format,
                false,
                sourceName(),
                id,
                ""
        );
    }

    static String salaryText(JsonNode salary) {
        if (salary == null || salary.isMissingNode() || salary.isNull()) {
            return "";
        }
        Integer from = salary.path("from").isNumber() ? salary.path("from").asInt() : null;
        Integer to = salary.path("to").isNumber() ? salary.path("to").asInt() : null;
        String currency = salary.path("currency").asText("");
        if (from == null && to == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (from != null && to != null) {
            sb.append(from).append("–").append(to);
        } else if (from != null) {
            sb.append("от ").append(from);
        } else {
            sb.append("до ").append(to);
        }
        if (!currency.isBlank()) {
            sb.append(' ').append(currency);
        }
        return sb.toString();
    }

    private static String stripHtml(String html) {
        if (html == null) {
            return "";
        }
        return html.replaceAll("(?is)<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
