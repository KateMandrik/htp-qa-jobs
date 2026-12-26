package by.park.vacancy.history;

import by.park.vacancy.model.VacancyResult;
import by.park.vacancy.util.Texts;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Two-stage duplicate protection: vacancy link/id, then company + title within 14 days.
 */
public final class HistoryRepository {

    private static final Logger log = LoggerFactory.getLogger(HistoryRepository.class);
    public static final Duration DUPLICATE_WINDOW = Duration.ofDays(14);

    private final Path file;
    private final ObjectMapper mapper;
    private final HistoryFile data;
    private final Set<String> linkKeys = new HashSet<>();
    private final boolean persist;

    public HistoryRepository(Path file) {
        this(file, true);
    }

    public HistoryRepository(Path file, boolean persist) {
        this.file = file;
        this.persist = persist;
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        this.data = load(file);
        for (PostedVacancy posted : data.posted) {
            if (!Texts.isBlank(posted.linkKey)) {
                linkKeys.add(posted.linkKey);
            }
        }
        log.info("Loaded {} posted vacancies from {}", data.posted.size(), file.toAbsolutePath());
    }

    public static Path defaultPath() {
        return Path.of("posted_vacancies.json");
    }

    public boolean alreadyProcessed(VacancyResult vacancy) {
        if (vacancy == null) {
            return true;
        }
        return linkKeys.contains(vacancy.linkKey())
                || (!Texts.isBlank(vacancy.getVacancyUrl()) && linkKeys.contains(Texts.normalizeKey(vacancy.getVacancyUrl())));
    }

    public boolean isDuplicate(VacancyResult vacancy) {
        return isDuplicate(vacancy, List.of());
    }

    public boolean isDuplicate(VacancyResult vacancy, List<VacancyResult> selectedThisRun) {
        if (alreadyProcessed(vacancy)) {
            log.info("Skip vacancy {}: duplicate by link/id", vacancy.getVacancyUrl());
            return true;
        }
        if (isRecentCompanyTitleDuplicate(vacancy)) {
            return true;
        }
        return isDuplicateAmong(vacancy, selectedThisRun);
    }

    public boolean isRecentCompanyTitleDuplicate(VacancyResult vacancy) {
        String key = vacancy.duplicateKey();
        if (key.isBlank()) {
            return false;
        }
        Instant cutoff = Instant.now().minus(DUPLICATE_WINDOW);
        for (PostedVacancy posted : data.posted) {
            Instant postedAt = parseInstant(posted.postedAt);
            if (postedAt != null && postedAt.isBefore(cutoff)) {
                continue;
            }
            if (key.equals(posted.duplicateKey)) {
                log.info("Skip vacancy '{}' / {}: duplicate company+title within 14 days",
                        vacancy.getJobTitle(), vacancy.getCompanyName());
                return true;
            }
        }
        return false;
    }

    boolean isDuplicateAmong(VacancyResult vacancy, List<VacancyResult> selectedThisRun) {
        if (selectedThisRun == null || selectedThisRun.isEmpty()) {
            return false;
        }
        String link = vacancy.linkKey();
        String dup = vacancy.duplicateKey();
        for (VacancyResult chosen : selectedThisRun) {
            if (chosen == null) {
                continue;
            }
            if (link.equals(chosen.linkKey())
                    || Texts.normalizeKey(vacancy.getVacancyUrl()).equals(Texts.normalizeKey(chosen.getVacancyUrl()))) {
                log.info("Skip vacancy {}: already selected in this run", vacancy.getVacancyUrl());
                return true;
            }
            if (!dup.isBlank() && dup.equals(chosen.duplicateKey())) {
                log.info("Skip vacancy '{}' / {}: duplicate company+title in this run",
                        vacancy.getJobTitle(), vacancy.getCompanyName());
                return true;
            }
        }
        return false;
    }

    public void record(VacancyResult vacancy) {
        PostedVacancy posted = new PostedVacancy();
        posted.linkKey = vacancy.linkKey();
        posted.vacancyUrl = vacancy.getVacancyUrl();
        posted.companyName = vacancy.getCompanyName();
        posted.jobTitle = vacancy.getJobTitle();
        posted.duplicateKey = vacancy.duplicateKey();
        posted.postedAt = Instant.now().toString();
        data.posted.add(posted);
        linkKeys.add(posted.linkKey);
        if (!Texts.isBlank(vacancy.getVacancyUrl())) {
            linkKeys.add(Texts.normalizeKey(vacancy.getVacancyUrl()));
        }
        if (persist) {
            save();
        }
    }

    public void save() {
        if (!persist) {
            return;
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            mapper.writeValue(file.toFile(), data);
            log.info("Saved posting history to {} ({} records)", file.toAbsolutePath(), data.posted.size());
        } catch (Exception e) {
            throw new IllegalStateException("Cannot write history file: " + file, e);
        }
    }

    private HistoryFile load(Path path) {
        if (!Files.isRegularFile(path)) {
            log.warn("History file {} does not exist yet, starting empty", path.toAbsolutePath());
            return new HistoryFile();
        }
        try {
            HistoryFile loaded = mapper.readValue(path.toFile(), HistoryFile.class);
            if (loaded.posted == null) {
                loaded.posted = new ArrayList<>();
            }
            return loaded;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read history file: " + path, e);
        }
    }

    private static Instant parseInstant(String raw) {
        if (Texts.isBlank(raw)) {
            return null;
        }
        try {
            return Instant.parse(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public static final class HistoryFile {
        public List<PostedVacancy> posted = new ArrayList<>();
    }

    public static final class PostedVacancy {
        public String linkKey;
        public String vacancyUrl;
        public String companyName;
        public String jobTitle;
        public String duplicateKey;
        public String postedAt;
    }
}
