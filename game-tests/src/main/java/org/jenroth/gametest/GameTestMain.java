package org.jenroth.gametest;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

import java.util.List;

import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.jenroth.application.startup.GameStarter;
import org.jenroth.library.filesystem.nativefs.NativeFileSystem;
import org.jenroth.testing.TestLauncher;
import org.jenroth.testing.game.GameTest;
import org.jenroth.testing.game.TestController;

public final class GameTestMain {
    private GameTestMain() {}

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /**
     * @param args                          Command line arguments, without the program name.
     * @return                              Process exit code.
     */
    public static int run(String[] args) {
        try {
            GameTestOptions options = GameTestOptions.parse(args);
            if (options.helpPrinted)
                return 1;

            LauncherDiscoveryRequest request =
                    TestLauncher.discoveryRequest(List.of(selectPackage("org.jenroth.gametest")), options.filter);
            if (options.listRequested) {
                TestLauncher.list(request);
                return 0;
            }

            return runGameTests(options, request);
        } catch (RuntimeException e) {
            System.err.println(e.getMessage() != null ? e.getMessage() : e);
            return 1;
        }
    }

    private static int runGameTests(GameTestOptions options, LauncherDiscoveryRequest request) {
        int[] exitCode = {1};

        try (GameStarter starter = new GameStarter(options)) {
            starter.runInstrumented(game -> {
                NativeFileSystem tfs = new NativeFileSystem(options.testPath);
                try (TestController test = new TestController(game, tfs, options.speed)) {
                    GameTest.init(game, test);
                    try {
                        exitCode[0] = TestLauncher.run(request);
                    } finally {
                        GameTest.shutdown();
                    }
                }
            });
        }

        return exitCode[0];
    }
}
