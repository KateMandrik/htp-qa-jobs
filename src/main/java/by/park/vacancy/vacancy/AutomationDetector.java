package by.park.vacancy.vacancy;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.model.VacancyResult;

import java.util.Locale;

/**
 * Strategy that marks automation / AQA vacancies for Telegram highlighting.
 */
public final class AutomationDetector {

    private final SearchFilters filters;

    public AutomationDetector(SearchFilters filters) {
        this.filters = filters;
    }

    public boolean isAutomation(VacancyResult vacancy) {
        if (vacancy == null) {
            return false;
        }
        String haystack = (vacancy.getJobTitle() + " " + vacancy.getMatchedKeywords())
                .toLowerCase(Locale.ROOT);
        for (String marker : filters.getAutomationMarkers()) {
            if (marker != null && !marker.isBlank() && haystack.contains(marker.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
