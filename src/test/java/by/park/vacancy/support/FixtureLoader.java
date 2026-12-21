package by.park.vacancy.support;

import by.park.vacancy.config.SearchFilters;
import by.park.vacancy.config.SearchFiltersLoader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Test factory that loads expected cases from classpath fixtures.
 */
public final class FixtureLoader {

    private FixtureLoader() {
    }

    public static InputStream resource(String path) {
        InputStream in = FixtureLoader.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("Missing test fixture: " + path);
        }
        return in;
    }

    public static String resourceText(String path) throws IOException {
        try (InputStream in = resource(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static List<CSVRecord> csv(String path) throws IOException {
        try (Reader reader = new InputStreamReader(resource(path), StandardCharsets.UTF_8)) {
            CSVParser parser = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreEmptyLines(true)
                    .build()
                    .parse(reader);
            List<CSVRecord> records = new ArrayList<>();
            parser.forEach(records::add);
            return records;
        }
    }

    public static SearchFilters filters(String path) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource(path), StandardCharsets.UTF_8))) {
            return SearchFiltersLoader.parse(reader, path);
        }
    }
}
