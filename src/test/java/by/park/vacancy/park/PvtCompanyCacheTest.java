package by.park.vacancy.park;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvtCompanyCacheTest {

    @TempDir
    Path tempDir;

    @Test
    void keepsOnlyExactNormalizedResidents() {
        PvtCompanyCache cache = new PvtCompanyCache(tempDir.resolve("pvt.json"), tempDir.resolve("legacy.json"));
        cache.index(List.of(new PvtCompanyCache.CacheCompany(
                "ООО \"EPAM Systems\"", "https://www.epam.com", "https://park.by/residents/epam")));

        assertTrue(cache.isResident("EPAM Systems", ""));
        assertTrue(cache.isResident("Unknown LLC", "https://epam.com/careers"));
        assertFalse(cache.isResident("EPAM", ""));
        assertFalse(cache.isResident("Local Soft", "https://localsoft.example"));
    }
}
