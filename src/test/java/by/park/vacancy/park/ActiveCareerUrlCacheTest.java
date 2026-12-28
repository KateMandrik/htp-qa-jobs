package by.park.vacancy.park;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActiveCareerUrlCacheTest {

    @TempDir
    Path tempDir;

    @Test
    void fullCrawlOnlyOnSunday() {
        ActiveCareerUrlCache cache = new ActiveCareerUrlCache(tempDir.resolve("active.json"));
        assertTrue(cache.shouldRunFullCrawl(LocalDate.of(2026, 12, 27)));
        assertFalse(cache.shouldRunFullCrawl(LocalDate.of(2026, 12, 26)));
    }

    @Test
    void remembersActiveCareerUrls() {
        ActiveCareerUrlCache cache = new ActiveCareerUrlCache(tempDir.resolve("active.json"));
        cache.replaceAll(List.of(new ActiveCareerUrlCache.Entry(
                "EPAM", "https://epam.com", "https://epam.com/careers")));
        cache.remember(List.of(new ActiveCareerUrlCache.Entry(
                "ISsoft", "https://issoft.by", "https://issoft.by/jobs")));

        ActiveCareerUrlCache reloaded = new ActiveCareerUrlCache(tempDir.resolve("active.json"));
        assertEquals(2, reloaded.size());
    }
}
