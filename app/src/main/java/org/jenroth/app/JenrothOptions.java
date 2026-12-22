package org.jenroth.app;

import static org.jenroth.library.logger.LogLevel.LOG_ERROR;
import static org.jenroth.library.logger.LogLevel.LOG_TRACE;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.jenroth.application.startup.GameStarterOptions;
import org.jenroth.application.startup.PathResolver;
import org.jenroth.library.cli.CliApp;
import org.jenroth.library.cli.CliValidator;
import org.jenroth.library.environment.Environment;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.utility.OeException;
import org.jenroth.utility.string.Format;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

public final class JenrothOptions extends GameStarterOptions {
    public enum Subcommand {
        SUBCOMMAND_GAME,
        SUBCOMMAND_PLAY,
        SUBCOMMAND_RETRACE
    }

    public static final class RetraceOptions {
        public final List<OePath> traces = new ArrayList<>();
    }

    public static final class PlayOptions {
        public final List<OePath> traces = new ArrayList<>();
        public float speed = 1.0f;
    }

    public Subcommand subcommand = Subcommand.SUBCOMMAND_GAME;
    public boolean helpPrinted = false; // True means that help message was already printed.
    public final RetraceOptions retrace = new RetraceOptions();
    public final PlayOptions play = new PlayOptions();

    /**
     * Parses Jenroth command line options.
     *
     * @param args                          Command line arguments, without the program name.
     * @return                              Parsed options.
     * @throws OeException                  If the command line is invalid.
     */
    public static JenrothOptions parse(String[] args) {
        // Note that it's OK to create a temporary `Environment` here.
        Environment environment = Environment.createStandardEnvironment();

        JenrothOptions result = new JenrothOptions();
        CliApp app = new CliApp().name("Jenroth");

        AtomicReference<Boolean> portable = new AtomicReference<>();
        app.add_option("--data-path", OePath.class, path -> result.dataPath = path, Format.format(
                "Path to MM7 data folder, default is taken from '{}' environment variable. "
                        + "If neither this argument is supplied nor the environment variable is set, "
                        + "then Jenroth will try to look for game data in the current folder, "
                        + "then on Windows it will also try to read the path from registry, "
                        + "and on MacOS it will also try to look in '~/Library/Application Support/Jenroth'.",
                PathResolver.mm7PathOverrideKey)).check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_option("--user-path", OePath.class, path -> result.userPath = path, Format.format(
                "Path to Jenroth user data folder. Default is '{}'.",
                PathResolver.resolveMm7UserPath(environment).displayString()))
                .check(CliValidator.ExistingDirectory).option_text("PATH");
        app.add_flag("--portable", portable::set,
                "Run in portable mode, game & user data paths will default to current folder. "
                        + "If '.portable' file exists in the current folder, then this parameter defaults to 'true'.");
        app.add_flag("--tracing-rng", value -> result.tracingRng = value,
                "Use random number generators that print stack trace on each call.");
        app.add_option("--log-level", LogLevel.class, level -> result.logLevel = level,
                "Log level, one of 'none', 'trace', 'debug', 'info', 'warning', 'error', 'critical'.")
                .option_text("LOG_LEVEL");
        app.add_flag_callback("-v,--verbose", () -> result.logLevel = LOG_TRACE, "Set log level to 'trace'.");
        app.set_help_flag("-h,--help", "Print help and exit.");

        CliApp play = app.add_subcommand("play", "Play provided traces.",
                (Subcommand value) -> result.subcommand = value, Subcommand.SUBCOMMAND_PLAY).fallthrough();
        play.add_option("--speed", Float.class, speed -> result.play.speed = speed,
                "Playback speed, default is '1.0'.").option_text("SPEED");
        play.add_option("TRACE", OePath.class, result.play.traces, "Path to trace file(s) to play.")
                .required().option_text("...");
        play.set_help_flag("-h,--help", "Print help and exit."); // This places --help last in the command list.

        CliApp retrace = app.add_subcommand("retrace", "Retrace traces and exit.",
                (Subcommand value) -> result.subcommand = value, Subcommand.SUBCOMMAND_RETRACE).fallthrough();
        app.add_flag("--headless", value -> result.headless = value, "Run in headless mode.");
        retrace.add_option("TRACE", OePath.class, result.retrace.traces, "Path to trace file(s) to retrace.")
                .option_text("...");
        retrace.set_help_flag("-h,--help", "Print help and exit."); // This places --help last in the command list.

        app.add_flag("--exit-after-start", value -> result.exitAfterStart = value,
                "Start the game, then exit through the main menu right away.")
                .group(""); // group("") hides the option. It's there for the integration tests.

        result.helpPrinted = app.parse(args);

        if (portable.get() == null && Fs.exists(OePath.of(".portable")))
            portable.set(true);
        if (Boolean.TRUE.equals(portable.get())) {
            if (result.userPath.isEmpty())
                result.userPath = Fs.cwd();
            if (result.dataPath.isEmpty())
                result.dataPath = Fs.cwd();
        }

        if (result.exitAfterStart && result.subcommand != Subcommand.SUBCOMMAND_GAME)
            throw new OeException("--exit-after-start can't be used with a subcommand.");

        if (result.subcommand == Subcommand.SUBCOMMAND_RETRACE) {
            result.ramFsUserData = true; // No config & no user data if retracing.
            result.quickStart = true;

            if (result.retrace.traces.isEmpty())
                throw new OeException("No trace files to retrace.");

            if (result.logLevel == null)
                result.logLevel = LOG_ERROR; // Default log level for retracing is LOG_ERROR.
        }

        if (result.subcommand == Subcommand.SUBCOMMAND_PLAY) {
            result.ramFsUserData = true; // No config & no user data if playing a trace.
            result.quickStart = true;
        }

        return result;
    }
}
