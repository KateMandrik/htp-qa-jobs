package by.park.vacancy.vacancy;

import by.park.vacancy.config.SearchFilters;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RegexTitleMatchStrategy implements TitleMatchStrategy {

    private static final int MAX_TITLE_LENGTH = 280;

    private final SearchFilters filters;

    public RegexTitleMatchStrategy(SearchFilters filters) {
        this.filters = filters;
    }

    @Override
    public Optional<VacancyMatcher.MatchResult> match(String title, String vacancyUrl) {
        if (title == null || title.isBlank()) {
            return Optional.empty();
        }
        String normalized = normalizeTitle(title);
        if (normalized.length() > MAX_TITLE_LENGTH) {
            return Optional.empty();
        }

        Set<String> matchedRoles = new LinkedHashSet<>();
        for (Pattern pattern : filters.getJobTitlePatterns()) {
            Matcher matcher = pattern.matcher(normalized);
            if (matcher.find()) {
                matchedRoles.add(matcher.group().trim());
            }
        }
        if (matchedRoles.isEmpty()) {
            return Optional.empty();
        }

        Set<String> matched = new LinkedHashSet<>(matchedRoles);
        String lower = normalized.toLowerCase(Locale.ROOT);
        boolean stackFound = false;
        for (String stack : filters.getStackKeywords()) {
            if (containsToken(lower, stack)) {
                stackFound = true;
                matched.add(stack);
            }
        }

        String priority = stackFound ? filters.getHighPriorityLabel() : filters.getGeneralPriorityLabel();
        return Optional.of(new VacancyMatcher.MatchResult(priority, matched, normalized, vacancyUrl));
    }

    static String normalizeTitle(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace('\n', ' ').replaceAll("\\s{2,}", " ").trim();
    }

    private static boolean containsToken(String lowerText, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        String needle = keyword.toLowerCase(Locale.ROOT);
        int idx = lowerText.indexOf(needle);
        while (idx >= 0) {
            boolean startOk = idx == 0 || !Character.isLetterOrDigit(lowerText.charAt(idx - 1));
            int end = idx + needle.length();
            boolean endOk = end >= lowerText.length() || !Character.isLetterOrDigit(lowerText.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            idx = lowerText.indexOf(needle, idx + 1);
        }
        return false;
    }
}
