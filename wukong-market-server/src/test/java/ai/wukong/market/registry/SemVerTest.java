package ai.wukong.market.registry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemVerTest {

    @Test
    void ordersBySemVerNotLexicographically() {
        List<String> sorted = new java.util.ArrayList<>(List.of("1.10.0", "1.2.0", "1.1.0", "2.0.0"));
        sorted.sort(SemVer.ASCENDING);
        assertEquals(List.of("1.1.0", "1.2.0", "1.10.0", "2.0.0"), sorted);
    }

    @Test
    void prereleaseSortsBelowRelease() {
        assertTrue(SemVer.compare("1.0.0-rc1", "1.0.0") < 0);
        assertTrue(SemVer.isPrerelease("1.0.0-rc1"));
        assertTrue(!SemVer.isPrerelease("1.0.0"));
    }
}
