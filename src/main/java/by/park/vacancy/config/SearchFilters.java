package by.park.vacancy.config;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable snapshot of vacancy search filters loaded from an external file.
 */
public final class SearchFilters {

    private final List<Pattern> jobTitlePatterns;
    private final List<String> stackKeywords;
    private final List<String> careerLinkHints;
    private final List<String> standardCareerPaths;
    private final List<String> vacancyUrlHints;
    private final List<String> excludedPathSegments;
    private final List<String> automationMarkers;
    private final List<String> allowedCareerHosts;
    private final String highPriorityLabel;
    private final String generalPriorityLabel;

    public SearchFilters(
            List<Pattern> jobTitlePatterns,
            List<String> stackKeywords,
            List<String> careerLinkHints,
            List<String> standardCareerPaths,
            List<String> vacancyUrlHints,
            List<String> excludedPathSegments,
            List<String> automationMarkers,
            List<String> allowedCareerHosts,
            String highPriorityLabel,
            String generalPriorityLabel) {
        this.jobTitlePatterns = List.copyOf(jobTitlePatterns);
        this.stackKeywords = List.copyOf(stackKeywords);
        this.careerLinkHints = List.copyOf(careerLinkHints);
        this.standardCareerPaths = List.copyOf(standardCareerPaths);
        this.vacancyUrlHints = List.copyOf(vacancyUrlHints);
        this.excludedPathSegments = List.copyOf(excludedPathSegments);
        this.automationMarkers = List.copyOf(automationMarkers);
        this.allowedCareerHosts = List.copyOf(allowedCareerHosts);
        this.highPriorityLabel = Objects.requireNonNull(highPriorityLabel);
        this.generalPriorityLabel = Objects.requireNonNull(generalPriorityLabel);
    }

    public List<Pattern> getJobTitlePatterns() {
        return jobTitlePatterns;
    }

    public List<String> getStackKeywords() {
        return stackKeywords;
    }

    public List<String> getCareerLinkHints() {
        return careerLinkHints;
    }

    public List<String> getStandardCareerPaths() {
        return standardCareerPaths;
    }

    public List<String> getVacancyUrlHints() {
        return vacancyUrlHints;
    }

    public List<String> getExcludedPathSegments() {
        return excludedPathSegments;
    }

    public List<String> getAutomationMarkers() {
        return automationMarkers;
    }

    public List<String> getAllowedCareerHosts() {
        return allowedCareerHosts;
    }

    public String getHighPriorityLabel() {
        return highPriorityLabel;
    }

    public String getGeneralPriorityLabel() {
        return generalPriorityLabel;
    }
}
