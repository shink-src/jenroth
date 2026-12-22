package org.jenroth.retracetest;

import org.jenroth.application.startup.GameStarterOptions;
import org.jenroth.application.startup.PathResolver;
import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.OePath;

public final class RetraceTestOptions extends GameStarterOptions {
    public OePath testPath = OePath.EMPTY;
    public String filter = null; // Regex to select traces by name, null to retrace all of them.
    public boolean listRequested = false;
    public boolean helpPrinted = false;

    public static RetraceTestOptions parse(String[] args) {
        RetraceTestOptions result = new RetraceTestOptions();
        result.ramFsUserData = true; // Tests always use ramfs user data.
        result.quickStart = true;

        CliApp app = new CliApp();
        app.add_option("--data-path", OePath.class, path -> result.dataPath = path, Format.format(
                "Path to game data dir, can also be set through '{}'.", PathResolver.mm7PathOverrideKey))
                .check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--test-path", OePath.class, path -> result.testPath = path, "Path to test data dir.")
                .required().check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--filter", String.class, filter -> result.filter = filter,
                "Only retrace the traces whose names match the regex.").option_text("REGEX");
        app.add_flag("--list-tests", value -> result.listRequested = value, "List the traces and exit.");
        app.add_flag("--headless", value -> result.headless = value, "Run in headless mode.");
        app.set_help_flag("-h,--help", "Print help and exit.");

        result.helpPrinted = app.parse(args);

        return result;
    }
}
