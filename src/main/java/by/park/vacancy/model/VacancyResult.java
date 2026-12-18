package by.park.vacancy.model;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class VacancyResult {

    private final String companyName;
    private final String website;
    private final String careerPageUrl;
    private final String jobTitle;
    private final String vacancyUrl;
    private final String priority;
    private final Set<String> matchedKeywords;
    private final boolean isNew;

    public VacancyResult(
            String companyName,
            String website,
            String careerPageUrl,
            String jobTitle,
            String vacancyUrl,
            String priority,
            Set<String> matchedKeywords) {
        this(companyName, website, careerPageUrl, jobTitle, vacancyUrl, priority, matchedKeywords, false);
    }

    public VacancyResult(
            String companyName,
            String website,
            String careerPageUrl,
            String jobTitle,
            String vacancyUrl,
            String priority,
            Set<String> matchedKeywords,
            boolean isNew) {
        this.companyName = Objects.requireNonNull(companyName);
        this.website = Objects.requireNonNull(website);
        this.careerPageUrl = Objects.requireNonNull(careerPageUrl);
        this.jobTitle = jobTitle != null ? jobTitle : "";
        this.vacancyUrl = vacancyUrl != null && !vacancyUrl.isBlank() ? vacancyUrl : careerPageUrl;
        this.priority = Objects.requireNonNull(priority);
        this.matchedKeywords = new LinkedHashSet<>(matchedKeywords);
        this.isNew = isNew;
    }

    public VacancyResult withNew(boolean newFlag) {
        return new VacancyResult(
                companyName, website, careerPageUrl, jobTitle, vacancyUrl, priority, matchedKeywords, newFlag);
    }

    public String identityKey() {
        return companyName + "|" + vacancyUrl + "|" + jobTitle.toLowerCase();
    }

    public boolean isNew() {
        return isNew;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getWebsite() {
        return website;
    }

    public String getCareerPageUrl() {
        return careerPageUrl;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getVacancyUrl() {
        return vacancyUrl;
    }

    public String getPriority() {
        return priority;
    }

    public String getMatchedKeywords() {
        return matchedKeywords.stream().collect(Collectors.joining("; "));
    }
}