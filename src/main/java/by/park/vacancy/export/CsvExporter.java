package by.park.vacancy.export;

import by.park.vacancy.config.ScraperConfig;
import by.park.vacancy.model.VacancyResult;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class CsvExporter {

    private static final Logger log = LoggerFactory.getLogger(CsvExporter.class);
    private static final byte[] UTF8_BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private static final CSVFormat CSV_FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader(
                    "Company Name", "Website", "Career Page URL", "Job Title", "Vacancy URL",
                    "Priority", "Matched Keywords")
            .setSkipHeaderRecord(false)
            .build();

    public List<VacancyResult> markNewAgainstExisting(Path csvPath, List<VacancyResult> results) {
        Set<String> known = loadKnownKeys(csvPath);
        return results.stream()
                .map(r -> r.withNew(!known.contains(r.identityKey())))
                .collect(Collectors.toList());
    }

    public List<VacancyResult> mergeWithExisting(Path csvPath, List<VacancyResult> fresh) {
        List<VacancyResult> merged = new java.util.ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        if (csvPath != null && Files.isRegularFile(csvPath)) {
            try (Reader reader = openSkippingBom(csvPath)) {
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .build()
                        .parse(reader);
                for (CSVRecord record : parser) {
                    String company = value(record, "Company Name");
                    String vacancyUrl = value(record, "Vacancy URL");
                    if (vacancyUrl.isEmpty()) {
                        vacancyUrl = value(record, "Career Page URL");
                    }
                    String jobTitle = value(record, "Job Title");
                    if (company.isEmpty() || vacancyUrl.isEmpty()) {
                        continue;
                    }
                    VacancyResult row = new VacancyResult(
                            company,
                            value(record, "Website"),
                            value(record, "Career Page URL"),
                            jobTitle,
                            vacancyUrl,
                            value(record, "Priority"),
                            java.util.Set.of()
                    );
                    if (seen.add(row.identityKey())) {
                        merged.add(row);
                    }
                }
            } catch (Exception e) {
                log.warn("Could not merge existing CSV: {}", e.getMessage());
            }
        }
        if (fresh != null) {
            for (VacancyResult row : fresh) {
                if (row != null && seen.add(row.identityKey())) {
                    merged.add(row);
                }
            }
        }
        return merged;
    }

    public void write(Path csvPath, List<VacancyResult> results) throws IOException {
        Path parent = csvPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer writer = Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8)) {
            writer.write(new String(UTF8_BOM, StandardCharsets.UTF_8));
            try (CSVPrinter printer = new CSVPrinter(writer, CSV_FORMAT)) {
                for (VacancyResult row : results) {
                    printer.printRecord(
                            row.getCompanyName(),
                            row.getWebsite(),
                            row.getCareerPageUrl(),
                            row.getJobTitle(),
                            row.getVacancyUrl(),
                            row.getPriority(),
                            row.getMatchedKeywords()
                    );
                }
            }
        }
        log.info("Saved {} rows to {}", results.size(), csvPath.toAbsolutePath());
    }

    public Set<String> loadKnownKeys(Path csvPath) {
        Set<String> keys = new HashSet<>();
        if (csvPath == null || !Files.isRegularFile(csvPath)) {
            return keys;
        }
        try (Reader reader = openSkippingBom(csvPath)) {
            CSVParser parser = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .build()
                    .parse(reader);
            for (CSVRecord record : parser) {
                String company = value(record, "Company Name");
                String vacancyUrl = value(record, "Vacancy URL");
                if (vacancyUrl.isEmpty()) {
                    vacancyUrl = value(record, "Career Page URL");
                }
                String jobTitle = value(record, "Job Title");
                if (!company.isEmpty() && !vacancyUrl.isEmpty()) {
                    keys.add(company + "|" + vacancyUrl + "|" + jobTitle.toLowerCase());
                }
            }
        } catch (Exception e) {
            log.warn("Could not read existing CSV for deduplication: {}", e.getMessage());
        }
        return keys;
    }

    private static Reader openSkippingBom(Path csvPath) throws IOException {
        Reader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8);
        reader.mark(1);
        int first = reader.read();
        if (first != 0xFEFF) {
            reader.reset();
        }
        return reader;
    }

    private static String value(CSVRecord record, String column) {
        if (!record.isMapped(column)) {
            return "";
        }
        String v = record.get(column);
        return v != null ? v.trim() : "";
    }

    public static Path defaultOutputPath() {
        return Path.of(ScraperConfig.OUTPUT_CSV);
    }
}