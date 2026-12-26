package by.park.vacancy.model;

import by.park.vacancy.util.Texts;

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
    private final String salaryText;
    private final String workFormat;
    private final boolean pvtResident;
    private final String source;
    private final String sourceId;
    private final String description;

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
        this(companyName, website, careerPageUrl, jobTitle, vacancyUrl, priority, matchedKeywords,
                isNew, "", "", false, "", "", "");
    }

    public VacancyResult(
            String companyName,
            String website,
            String careerPageUrl,
            String jobTitle,
            String vacancyUrl,
            String priority,
            Set<String> matchedKeywords,
            boolean isNew,
            String salaryText,
            String workFormat,
            boolean pvtResident,
            String source,
            String sourceId,
            String description) {
        this.companyName = Objects.requireNonNull(companyName);
        this.website = website != null ? website : "";
        this.careerPageUrl = careerPageUrl != null && !careerPageUrl.isBlank()
                ? careerPageUrl
                : (vacancyUrl != null ? vacancyUrl : "");
        this.jobTitle = jobTitle != null ? jobTitle : "";
        this.vacancyUrl = vacancyUrl != null && !vacancyUrl.isBlank() ? vacancyUrl : this.careerPageUrl;
        this.priority = priority != null ? priority : "";
        this.matchedKeywords = matchedKeywords == null ? Set.of() : new LinkedHashSet<>(matchedKeywords);
        this.isNew = isNew;
        this.salaryText = salaryText != null ? salaryText : "";
        this.workFormat = workFormat != null ? workFormat : "";
        this.pvtResident = pvtResident;
        this.source = source != null ? source : "";
        this.sourceId = sourceId != null ? sourceId : "";
        this.description = description != null ? description : "";
    }

    public VacancyResult withNew(boolean newFlag) {
        return copy(newFlag, salaryText, workFormat, pvtResident, source, sourceId, description);
    }

    public VacancyResult withPvtResident(boolean flag) {
        return copy(isNew, salaryText, workFormat, flag, source, sourceId, description);
    }

    public VacancyResult withDetails(String salary, String format, String details) {
        return copy(
                isNew,
                salary != null ? salary : salaryText,
                format != null ? format : workFormat,
                pvtResident,
                source,
                sourceId,
                details != null ? details : description
        );
    }

    public VacancyResult withSource(String sourceName, String id) {
        return copy(isNew, salaryText, workFormat, pvtResident, sourceName, id, description);
    }

    private VacancyResult copy(
            boolean newFlag,
            String salary,
            String format,
            boolean pvt,
            String sourceName,
            String id,
            String details) {
        return new VacancyResult(
                companyName, website, careerPageUrl, jobTitle, vacancyUrl, priority, matchedKeywords,
                newFlag, salary, format, pvt, sourceName, id, details);
    }

    public String identityKey() {
        return companyName + "|" + vacancyUrl + "|" + jobTitle.toLowerCase();
    }

    public String linkKey() {
        if (!Texts.isBlank(source) && !Texts.isBlank(sourceId)) {
            return source + ":" + sourceId;
        }
        return Texts.normalizeKey(vacancyUrl);
    }

    public String duplicateKey() {
        String company = Texts.normalizeKey(companyName);
        String title = Texts.normalizeKey(jobTitle);
        if (company.isBlank() || title.isBlank()) {
            return "";
        }
        return company + " | " + title;
    }

    public boolean isNew() {
        return isNew;
    }

    public boolean isPvtResident() {
        return pvtResident;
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

    public String getSalaryText() {
        return salaryText;
    }

    public String getWorkFormat() {
        return workFormat;
    }

    public String getSource() {
        return source;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getDescription() {
        return description;
    }
}
