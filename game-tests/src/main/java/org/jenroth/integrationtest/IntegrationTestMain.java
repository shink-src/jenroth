package org.jenroth.integrationtest;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.List;

import org.jenroth.testing.TestLauncher;

public final class IntegrationTestMain {
    private IntegrationTestMain() {}

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /**
     * @param args                          Command line arguments, without the program name.
     * @return                              Process exit code.
     */
    public static int run(String[] args) {
        try {
            IntegrationTestOptions options = IntegrationTestOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            IntegrationTest.init(options);
            try {
                return TestLauncher.run(
                        TestLauncher.discoveryRequest(List.of(selectClass(IntegrationTests.class)), null));
            } finally {
                IntegrationTest.shutdown();
            }
        } catch (RuntimeException e) {
            System.err.println(e.getMessage() != null ? e.getMessage() : e);
            return 1;
        }
    }
}
