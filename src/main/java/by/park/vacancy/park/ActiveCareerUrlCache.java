package by.park.vacancy.park;

import by.park.vacancy.util.Texts;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Career URLs that previously exposed vacancies or a /careers section.
 * Full PVT domain crawl runs on Sundays; other days reuse this cache.
 */
public final class ActiveCareerUrlCache {

    private static final Logger log = LoggerFactory.getLogger(ActiveCareerUrlCache.class);
    private static final ZoneId MINSK = ZoneId.of("Europe/Minsk");

    private final Path file;
    private final ObjectMapper mapper;
    private CacheFile data = new CacheFile();

    public ActiveCareerUrlCache(Path file) {
        this.file = file;
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        load();
    }

    public static Path defaultPath() {
        return Path.of("active_pvt_career_urls.json");
    }

    public boolean shouldRunFullCrawl() {
        return shouldRunFullCrawl(LocalDate.now(MINSK));
    }

    boolean shouldRunFullCrawl(LocalDate today) {
        return today.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    public List<Entry> activeEntries() {
        return List.copyOf(data.entries);
    }

    public int size() {
        return data.entries.size();
    }

    public void replaceAll(List<Entry> entries) {
        Map<String, Entry> unique = new LinkedHashMap<>();
        if (entries != null) {
            for (Entry entry : entries) {
                if (entry == null || Texts.isBlank(entry.careerUrl)) {
                    continue;
                }
                unique.put(entry.careerUrl, entry);
            }
        }
        data.entries = new ArrayList<>(unique.values());
        data.updatedAt = Instant.now().toString();
        data.fullCrawlAt = data.updatedAt;
        save();
    }

    public void remember(List<Entry> found) {
        if (found == null || found.isEmpty()) {
            return;
        }
        Map<String, Entry> unique = new LinkedHashMap<>();
        for (Entry entry : data.entries) {
            if (entry != null && !Texts.isBlank(entry.careerUrl)) {
                unique.put(entry.careerUrl, entry);
            }
        }
        for (Entry entry : found) {
            if (entry != null && !Texts.isBlank(entry.careerUrl)) {
                unique.put(entry.careerUrl, entry);
            }
        }
        data.entries = new ArrayList<>(unique.values());
        data.updatedAt = Instant.now().toString();
        save();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            data = new CacheFile();
            return;
        }
        try {
            CacheFile loaded = mapper.readValue(file.toFile(), CacheFile.class);
            if (loaded.entries == null) {
                loaded.entries = new ArrayList<>();
            }
            data = loaded;
            log.info("Loaded {} active PVT career URLs from {}", data.entries.size(), file.toAbsolutePath());
        } catch (Exception e) {
            log.warn("Cannot read active career cache {}: {}", file, e.getMessage());
            data = new CacheFile();
        }
    }

    private void save() {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            mapper.writeValue(file.toFile(), data);
        } catch (Exception e) {
            log.warn("Cannot write active career cache {}: {}", file, e.getMessage());
        }
    }

    public static final class CacheFile {
        public String updatedAt;
        public String fullCrawlAt;
        public List<Entry> entries = new ArrayList<>();
    }

    public static final class Entry {
        public String company;
        public String website;
        public String careerUrl;

        public Entry() {
        }

        public Entry(String company, String website, String careerUrl) {
            this.company = company;
            this.website = website;
            this.careerUrl = careerUrl;
        }
    }
}
