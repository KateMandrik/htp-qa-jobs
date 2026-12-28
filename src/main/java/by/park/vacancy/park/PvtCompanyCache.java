package by.park.vacancy.park;

import by.park.vacancy.model.Company;
import by.park.vacancy.util.Texts;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Local cache of HTP residents. Vacancy publishing uses this registry as a hard filter.
 */
public final class PvtCompanyCache {

    private static final Logger log = LoggerFactory.getLogger(PvtCompanyCache.class);
    private static final Duration MAX_AGE = Duration.ofDays(14);

    private final Path file;
    private final Path legacyFile;
    private final ObjectMapper mapper;
    private final Set<String> nameKeys = new LinkedHashSet<>();
    private final Set<String> compactKeys = new LinkedHashSet<>();
    private final Set<String> hostKeys = new LinkedHashSet<>();
    private final List<CacheCompany> companies = new ArrayList<>();

    public PvtCompanyCache(Path file) {
        this(file, Path.of("pvt_companies_cache.json"));
    }

    public PvtCompanyCache(Path file, Path legacyFile) {
        this.file = file;
        this.legacyFile = legacyFile;
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public static Path defaultPath() {
        return Path.of("pvt_residents_cache.json");
    }

    public void loadOrRefresh(ParkByScraper scraper) {
        CacheFile cached = readFile(file);
        if (cached == null || cached.companies == null || cached.companies.isEmpty()) {
            cached = readFile(legacyFile);
        }
        boolean stale = cached == null
                || cached.companies == null
                || cached.companies.isEmpty()
                || isStale(cached.updatedAt);
        if (!stale) {
            index(cached.companies);
            if (!Files.isRegularFile(file)) {
                writeFile(cached.companies);
            }
            log.info("Loaded {} PVT residents from cache {}", nameKeys.size(), file.toAbsolutePath());
            return;
        }
        try {
            List<Company> residents = scraper.scrapeResidentDirectory();
            List<CacheCompany> refreshed = new ArrayList<>();
            for (Company company : residents) {
                refreshed.add(new CacheCompany(company.getName(), company.getWebsite(), company.getParkProfileUrl()));
            }
            writeFile(refreshed);
            index(refreshed);
            log.info("Refreshed PVT cache with {} residents", refreshed.size());
        } catch (Exception e) {
            if (cached != null && cached.companies != null && !cached.companies.isEmpty()) {
                index(cached.companies);
                log.warn("PVT refresh failed, using stale cache ({}): {}", nameKeys.size(), e.getMessage());
            } else {
                log.warn("PVT cache unavailable: {}", e.getMessage());
            }
        }
    }

    public boolean isResident(String companyName, String website) {
        String host = hostOf(website);
        if (!host.isBlank() && hostKeys.contains(host)) {
            return true;
        }
        String name = Texts.normalizeKey(companyName);
        if (name.isBlank()) {
            return false;
        }
        if (nameKeys.contains(name)) {
            return true;
        }
        String compact = compact(name);
        return compact.length() >= 5 && compactKeys.contains(compact);
    }

    public Set<String> residentNames() {
        return Set.copyOf(nameKeys);
    }

    public List<Company> residentCompanies() {
        List<Company> result = new ArrayList<>();
        for (CacheCompany company : companies) {
            result.add(new Company(company.name, company.website, company.profileUrl));
        }
        return result;
    }

    public int size() {
        return nameKeys.size();
    }

    void index(List<CacheCompany> indexed) {
        nameKeys.clear();
        compactKeys.clear();
        hostKeys.clear();
        companies.clear();
        if (indexed == null) {
            return;
        }
        for (CacheCompany company : indexed) {
            companies.add(company);
            String name = Texts.normalizeKey(company.name);
            if (!name.isBlank()) {
                nameKeys.add(name);
                String compact = compact(name);
                if (compact.length() >= 5) {
                    compactKeys.add(compact);
                }
            }
            String host = hostOf(company.website);
            if (!host.isBlank()) {
                hostKeys.add(host);
            }
        }
    }

    private CacheFile readFile(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return null;
        }
        try {
            return mapper.readValue(path.toFile(), CacheFile.class);
        } catch (Exception e) {
            log.warn("Cannot read PVT cache {}: {}", path, e.getMessage());
            return null;
        }
    }

    private void writeFile(List<CacheCompany> refreshed) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            CacheFile payload = new CacheFile();
            payload.updatedAt = Instant.now().toString();
            payload.companies = refreshed;
            mapper.writeValue(file.toFile(), payload);
        } catch (Exception e) {
            log.warn("Cannot write PVT cache {}: {}", file, e.getMessage());
        }
    }

    private static boolean isStale(String updatedAt) {
        if (Texts.isBlank(updatedAt)) {
            return true;
        }
        try {
            return Instant.parse(updatedAt).isBefore(Instant.now().minus(MAX_AGE));
        } catch (Exception e) {
            return true;
        }
    }

    static String compact(String normalized) {
        return normalized == null ? "" : normalized.replace(" ", "");
    }

    static String hostOf(String website) {
        if (Texts.isBlank(website)) {
            return "";
        }
        try {
            String host = URI.create(website.trim()).getHost();
            if (host == null) {
                return "";
            }
            host = host.toLowerCase(Locale.ROOT);
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return "";
        }
    }

    public static final class CacheFile {
        public String updatedAt;
        public List<CacheCompany> companies = new ArrayList<>();
    }

    public static final class CacheCompany {
        public String name;
        public String website;
        public String profileUrl;

        public CacheCompany() {
        }

        public CacheCompany(String name, String website, String profileUrl) {
            this.name = name;
            this.website = website;
            this.profileUrl = profileUrl;
        }
    }
}
