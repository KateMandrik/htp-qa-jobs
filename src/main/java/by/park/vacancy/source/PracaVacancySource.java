package by.park.vacancy.source;

import by.park.vacancy.http.PageFetcher;
import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;
import by.park.vacancy.vacancy.TitleMatchStrategy;
import by.park.vacancy.vacancy.VacancyMatcher;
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

public final class PracaVacancySource implements VacancySource {

    private static final Logger log = LoggerFactory.getLogger(PracaVacancySource.class);
    private static final Pattern VACANCY_ID = Pattern.compile("/vacancy/(\\d+)/?");
    private static final Pattern DAYS_AGO = Pattern.compile("(\\d+)\\s*(?:дн|день|дня)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final int MAX_PAGES = 2;
    private static final List<String> QUERIES = List.of("QA", "тестировщик", "SDET");

    private final PageFetcher pages;
    private final TitleMatchStrategy titleMatchStrategy;

    public PracaVacancySource(PageFetcher pages, TitleMatchStrategy titleMatchStrategy) {
        this.pages = pages;
        this.titleMatchStrategy = titleMatchStrategy;
    }

    @Override
    public String sourceName() {
        return "praca.by";
    }

    @Override
    public List<VacancyResult> fetchLatestVacancies(Predicate<VacancyResult> alreadyProcessed) {
        Map<String, VacancyResult> unique = new LinkedHashMap<>();
        Predicate<VacancyResult> processed = alreadyProcessed == null ? vacancy -> false : alreadyProcessed;
        for (String query : QUERIES) {
            for (int page = 1; page <= MAX_PAGES; page++) {
                String url = "https://praca.by/search/vacancies/?search%5Bquery%5D="
                        + URLEncoder.encode(query, StandardCharsets.UTF_8)
                        + "&sort-by=date";
                if (page > 1) {
                    url += "&page=" + page;
                }
                try {
                    Document doc = pages.get(url);
                    int added = 0;
                    for (Element card : doc.select(".vac-small")) {
                        VacancyResult preview = fromCard(card);
                        if (preview == null || processed.test(preview) || olderThanPeriod(card)) {
                            continue;
                        }
                        if (unique.putIfAbsent(preview.linkKey(), preview) == null) {
                            added++;
                        }
                    }
                    log.info("praca.by '{}' page {} added {}", query, page, added);
                    if (added == 0) {
                        break;
                    }
                } catch (Exception e) {
                    log.warn("praca.by query '{}' page {} failed: {}", query, page, e.getMessage());
                    break;
                }
            }
        }
        log.info("praca.by collected {} QA previews", unique.size());
        return new ArrayList<>(unique.values());
    }

    @Override
    public VacancyResult fetchDetails(VacancyResult preview) {
        return preview;
    }

    static boolean olderThanPeriod(Element card) {
        if (card == null) {
            return false;
        }
        String text = card.text().toLowerCase();
        if (text.contains("сегодня") || text.contains("вчера") || text.contains("час")) {
            return false;
        }
        Matcher matcher = DAYS_AGO.matcher(text);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1)) > 3;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    VacancyResult fromCard(Element card) {
        Element titleLink = card.selectFirst("a.vac-small__title-link");
        if (titleLink == null) {
            return null;
        }
        String href = titleLink.absUrl("href");
        Matcher matcher = VACANCY_ID.matcher(href);
        if (!matcher.find()) {
            return null;
        }
        String id = matcher.group(1);
        String title = titleLink.text();
        String url = "https://praca.by/vacancy/" + id + "/";
        Optional<VacancyMatcher.MatchResult> match = titleMatchStrategy.match(title, url);
        if (match.isEmpty()) {
            return null;
        }
        Element org = card.selectFirst("a.vac-small__organization");
        String company = org == null ? "Компания не указана" : org.text().trim();
        if (company.isBlank()) {
            company = "Компания не указана";
        }
        String salary = text(card, ".vac-small__salary");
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

    private static String text(Element root, String css) {
        Element el = root.selectFirst(css);
        return el == null ? "" : el.text().trim();
    }

    private static String text(Document doc, String css) {
        Element el = doc.selectFirst(css);
        return el == null ? "" : el.text().trim();
    }

    private static String labeledItem(Document doc, String label) {
        for (Element item : doc.select(".vacancy__details-item, .vacancy__info-item, li")) {
            String text = item.text();
            if (text.toLowerCase().contains(label.toLowerCase())) {
                return text.replace(label, "").replace(":", "").trim();
            }
        }
        return "";
    }
}
