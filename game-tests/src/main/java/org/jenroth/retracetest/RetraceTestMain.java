package org.jenroth.retracetest;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.List;

import org.jenroth.application.startup.GameStarter;
import org.jenroth.testing.TestLauncher;
import org.jenroth.utility.system.OePath;

public final class RetraceTestMain {
    private RetraceTestMain() {}

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /**
     * @param args                          Command line arguments, without the program name.
     * @return                              Process exit code.
     */
    public static int run(String[] args) {
        try {
            RetraceTestOptions options = RetraceTestOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            List<OePath> tracePaths = RetraceTest.findTraces(options.testPath, options.filter);
            if (options.listRequested) {
                tracePaths.forEach(path -> System.out.println(path.stem()));
                return 0;
            }

            return runRetraceTests(options, tracePaths);
        } catch (RuntimeException e) {
            System.err.println(e.getMessage() != null ? e.getMessage() : e);
            return 1;
        }
    }

    private static int runRetraceTests(RetraceTestOptions options, List<OePath> tracePaths) {
        int[] exitCode = {1};

        try (GameStarter starter = new GameStarter(options)) {
            starter.runInstrumented(game -> {
                RetraceTest.init(game, starter.application(), tracePaths);
                try {
                    exitCode[0] = TestLauncher.run(
                            TestLauncher.discoveryRequest(List.of(selectClass(RetraceTest.class)), null));
                } finally {
                    RetraceTest.shutdown();
                }
            });
        }

        return exitCode[0];
    }
}
