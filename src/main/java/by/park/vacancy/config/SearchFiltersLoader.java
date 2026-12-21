package by.park.vacancy.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Factory for {@link SearchFilters}. Prefers an external file, then classpath.
 */
public final class SearchFiltersLoader {

    private static final Logger log = LoggerFactory.getLogger(SearchFiltersLoader.class);
    public static final String CLASSPATH_RESOURCE = "search-filters.txt";

    private SearchFiltersLoader() {
    }

    public static SearchFilters load(String configuredPath) {
        String envPath = System.getenv("FILTERS_FILE");
        Path external = firstExisting(envPath, configuredPath, CLASSPATH_RESOURCE);
        if (external != null) {
            try {
                log.info("Loading search filters from {}", external.toAbsolutePath());
                return parse(Files.newBufferedReader(external, StandardCharsets.UTF_8), external.toString());
            } catch (IOException e) {
                throw new IllegalStateException("Could not read search filters from " + external, e);
            }
        }
        try (InputStream in = SearchFiltersLoader.class.getClassLoader().getResourceAsStream(CLASSPATH_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource " + CLASSPATH_RESOURCE);
            }
            log.info("Loading search filters from classpath:{}", CLASSPATH_RESOURCE);
            return parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)), CLASSPATH_RESOURCE);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load classpath search filters", e);
        }
    }

    public static SearchFilters parse(BufferedReader reader, String sourceName) throws IOException {
        Map<String, List<String>> sections = new LinkedHashMap<>();
        String current = null;
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() > 2) {
                current = trimmed.substring(1, trimmed.length() - 1).trim().toLowerCase(Locale.ROOT);
                sections.putIfAbsent(current, new ArrayList<>());
                continue;
            }
            if (current == null) {
                throw new IllegalStateException(sourceName + ":" + lineNo + " value outside of a section");
            }
            sections.get(current).add(trimmed);
        }

        List<Pattern> patterns = compilePatterns(sections.getOrDefault("job.title.patterns", List.of()), sourceName);
        if (patterns.isEmpty()) {
            throw new IllegalStateException(sourceName + " has no job.title.patterns");
        }

        Map<String, String> labels = parseLabels(sections.getOrDefault("priority.labels", List.of()));
        return new SearchFilters(
                patterns,
                sections.getOrDefault("stack.keywords", List.of()),
                sections.getOrDefault("career.link.hints", List.of()),
                sections.getOrDefault("standard.career.paths", List.of()),
                sections.getOrDefault("vacancy.url.hints", List.of()),
                sections.getOrDefault("excluded.path.segments", List.of()),
                sections.getOrDefault("automation.markers", List.of()),
                sections.getOrDefault("allowed.career.hosts", List.of()),
                labels.getOrDefault("high", "HIGH_PRIORITY (Java)"),
                labels.getOrDefault("general", "GENERAL_QA")
        );
    }

    private static List<Pattern> compilePatterns(List<String> raw, String sourceName) {
        List<Pattern> patterns = new ArrayList<>();
        for (String value : raw) {
            try {
                patterns.add(Pattern.compile(value));
            } catch (PatternSyntaxException e) {
                throw new IllegalStateException(sourceName + " invalid regex: " + value, e);
            }
        }
        return patterns;
    }

    private static Map<String, String> parseLabels(List<String> lines) {
        Map<String, String> labels = new LinkedHashMap<>();
        for (String line : lines) {
            int idx = line.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            labels.put(line.substring(0, idx).trim().toLowerCase(Locale.ROOT), line.substring(idx + 1).trim());
        }
        return labels;
    }

    private static Path firstExisting(String... candidates) {
        for (String candidate : candidates) {
            if (candidate == null || candidate.isBlank()) {
                continue;
            }
            Path path = Path.of(candidate.trim());
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        return null;
    }
}
