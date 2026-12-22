package org.jenroth.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;
import org.jenroth.application.startup.PathResolver;
import org.jenroth.gametest.GameTestMain;
import org.jenroth.integrationtest.IntegrationTestMain;
import org.jenroth.retracetest.RetraceTestMain;
import org.jenroth.utility.system.OePath;

/**
 * Runs the test binaries from the Maven build.
 */
final class TestBinariesTest {
    private static final String testDataPath =
            OePath.of("../test/Data").normalized().str(); // Surefire runs in the module folder.

    @Test
    void gameTests() {
        assumeGameData();
        assertEquals(0, GameTestMain.run(new String[] {"--test-path", testDataPath, "--headless"}));
    }

    @Test
    void retraceTests() {
        assumeGameData();
        assertEquals(0, RetraceTestMain.run(new String[] {"--test-path", testDataPath, "--headless"}));
    }

    @Test
    void integrationTests() {
        assumeGameData();
        assertEquals(0, IntegrationTestMain.run(new String[] {}));
    }

    private static void assumeGameData() {
        assumeTrue(System.getenv(PathResolver.mm7PathOverrideKey) != null,
                "Set " + PathResolver.mm7PathOverrideKey + " to run the game tests");
    }
}
