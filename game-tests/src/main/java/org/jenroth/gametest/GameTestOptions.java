package org.jenroth.gametest;

import org.jenroth.application.startup.GameStarterOptions;
import org.jenroth.application.startup.PathResolver;
import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

public final class GameTestOptions extends GameStarterOptions {
    public OePath testPath = OePath.EMPTY;
    public float speed = Float.POSITIVE_INFINITY; // Playback speed, no limit by default.
    public String filter = null; // Regex to select tests by name, null to run all of them.
    public boolean listRequested = false;
    public boolean helpPrinted = false;

    public static GameTestOptions parse(String[] args) {
        GameTestOptions result = new GameTestOptions();
        result.ramFsUserData = true; // Tests always use ramfs user data.
        result.quickStart = true;

        CliApp app = new CliApp();
        app.add_option("--data-path", OePath.class, path -> result.dataPath = path, Format.format(
                "Path to game data dir, can also be set through '{}'.", PathResolver.mm7PathOverrideKey))
                .check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--test-path", OePath.class, path -> result.testPath = path, "Path to test data dir.")
                .required().check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--speed", Float.class, speed -> result.speed = speed, "Playback speed.")
                .option_text("SPEED");
        app.add_option("--filter", String.class, filter -> result.filter = filter,
                "Only run the tests whose names match the regex.").option_text("REGEX");
        app.add_flag("--list-tests", value -> result.listRequested = value, "List the tests and exit.");
        app.add_flag("--headless", value -> result.headless = value, "Run in headless mode.");
        app.add_flag("--tracing-rng", value -> result.tracingRng = value,
                "Use random number generators that print stack trace on each call.");
        app.set_help_flag("-h,--help", "Print help and exit.");

        result.helpPrinted = app.parse(args);

        return result;
    }
}
