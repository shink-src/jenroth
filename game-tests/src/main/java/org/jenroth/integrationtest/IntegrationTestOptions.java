package org.jenroth.integrationtest;

import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.utility.system.OePath;

public final class IntegrationTestOptions {
    public OePath dataPath = OePath.EMPTY;
    public OePath binaryPath = OePath.EMPTY; // Jar of the game, empty to run it from the class path of the tests.
    public boolean helpPrinted = false;

    public static IntegrationTestOptions parse(String[] args) {
        IntegrationTestOptions result = new IntegrationTestOptions();

        CliApp app = new CliApp();
        app.add_option("--data-path", OePath.class, path -> result.dataPath = path,
                "Path to game data dir, passed on to the game.")
                .check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--binary-path", OePath.class, path -> result.binaryPath = path,
                "Jar of the game to run instead of the one on the class path.").option_text("PATH");
        app.set_help_flag("-h,--help", "Print help and exit.");

        result.helpPrinted = app.parse(args);

        return result;
    }
}
