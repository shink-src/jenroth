package org.jenroth.tools.codegen;

import org.jenroth.application.startup.GameStarterOptions;
import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.utility.system.OePath;

public final class CodeGenOptions extends GameStarterOptions {
    public enum Subcommand {
        SUBCOMMAND_NONE,
        SUBCOMMAND_ITEM_ID,
        SUBCOMMAND_MAP_ID,
        SUBCOMMAND_BEACON_MAPPING,
        SUBCOMMAND_HOUSE_ID,
        SUBCOMMAND_MONSTER_ID,
        SUBCOMMAND_MONSTER_TYPE,
        SUBCOMMAND_BOUNTY_HUNT,
        SUBCOMMAND_MUSIC,
        SUBCOMMAND_DECORATIONS,
        SUBCOMMAND_SPEECH_PORTRAITS,
        SUBCOMMAND_LSTR_ID,
    }

    public Subcommand subcommand = Subcommand.SUBCOMMAND_NONE;
    public boolean helpPrinted = false; // True means that help message was already printed.

    public static CodeGenOptions parse(String[] args) {
        CodeGenOptions result = new CodeGenOptions();
        result.ramFsUserData = true; // CodeGen doesn't need user data.
        result.quickStart = true;
        result.headless = true; // CodeGen doesn't need a window.
        result.logLevel = LogLevel.LOG_CRITICAL; // CodeGen doesn't need logging.

        CliApp app = new CliApp();

        app.add_option("--data-path", OePath.class, value -> result.dataPath = value, "Path to game data dir")
                .check(CliValidator.ExistingDirectory).option_text("PATH");
        app.set_help_flag("-h,--help", "Print help and exit.");
        app.require_subcommand();

        result.add(app, "items", "Generate item ids enum.", Subcommand.SUBCOMMAND_ITEM_ID);
        result.add(app, "maps", "Generate map ids enum.", Subcommand.SUBCOMMAND_MAP_ID);
        result.add(app, "beacons", "Generate beacons mapping.", Subcommand.SUBCOMMAND_BEACON_MAPPING);
        result.add(app, "houses", "Generate house ids enum.", Subcommand.SUBCOMMAND_HOUSE_ID);
        result.add(app, "monsters", "Generate monster ids enum.", Subcommand.SUBCOMMAND_MONSTER_ID);
        result.add(app, "monster_types", "Generate monster types enum.", Subcommand.SUBCOMMAND_MONSTER_TYPE);
        result.add(app, "bounty_hunt", "Generate monster type / town hall table for bounty hunts.",
                Subcommand.SUBCOMMAND_BOUNTY_HUNT);
        result.add(app, "music", "Generate music ids enum.", Subcommand.SUBCOMMAND_MUSIC);
        result.add(app, "decorations", "Generate decorations ids enum.", Subcommand.SUBCOMMAND_DECORATIONS);
        result.add(app, "speech_portraits", "Generate speech / portraits table.",
                Subcommand.SUBCOMMAND_SPEECH_PORTRAITS);
        result.add(app, "localization_strings", "Generate localization strings enum.", Subcommand.SUBCOMMAND_LSTR_ID);

        result.helpPrinted = app.parse(args);
        return result;
    }

    private void add(CliApp app, String name, String description, Subcommand value) {
        app.<Subcommand>add_subcommand(name, description, target -> subcommand = target, value).fallthrough();
    }
}
