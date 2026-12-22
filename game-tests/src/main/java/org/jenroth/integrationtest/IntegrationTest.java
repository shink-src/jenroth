package org.jenroth.integrationtest;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.jenroth.testing.extensions.ScopedTestFolder;
import org.jenroth.utility.system.OePath;
import org.jenroth.utility.system.ProcessResult;
import org.jenroth.utility.system.Processes;

/**
 * Base for tests that run the game as a separate process. Every test gets an empty folder of its own to use as the user
 * path.
 */
public abstract class IntegrationTest {
    private static IntegrationTestOptions globalOptions = null;

    private OePath _userPath;
    private ScopedTestFolder _userFolder;

    static void init(IntegrationTestOptions options) {
        assert globalOptions == null && options != null;
        globalOptions = options;
    }

    static void shutdown() {
        globalOptions = null;
    }

    @BeforeEach
    void setUpIntegrationTest(TestInfo info) {
        assumeTrue(globalOptions != null, "Integration tests are run by IntegrationTestMain");

        String name = info.getTestMethod().orElseThrow().getName();
        _userPath = OePath.of(getClass().getSimpleName() + "." + name);
        _userFolder = new ScopedTestFolder(_userPath);
    }

    @AfterEach
    void tearDownIntegrationTest() {
        if (_userFolder != null)
            _userFolder.close();
    }

    protected OePath userPath() {
        return _userPath;
    }

    protected ProcessResult runJenroth(String... args) {
        List<String> command = new ArrayList<>();
        command.add("--enable-native-access=ALL-UNNAMED");
        if (globalOptions.binaryPath.isEmpty()) {
            command.add("-cp");
            command.add(System.getProperty("java.class.path"));
            command.add("org.jenroth.app.Jenroth");
        } else {
            command.add("-jar");
            command.add(globalOptions.binaryPath.str());
        }
        command.addAll(List.of(args));
        if (!globalOptions.dataPath.isEmpty()) {
            command.add("--data-path");
            command.add(globalOptions.dataPath.str());
        }

        String java = ProcessHandle.current().info().command().orElse("java");
        ProcessResult result = Processes.runProcess(OePath.of(java), command, Duration.ofMinutes(2));
        assert !result.timedOut() : "Jenroth didn't exit in time";
        return result;
    }
}
