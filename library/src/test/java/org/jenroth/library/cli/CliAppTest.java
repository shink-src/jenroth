package org.jenroth.library.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.utility.OeException;
import org.jenroth.utility.system.OePath;

class CliAppTest {
    private enum Subcommand {
        SUBCOMMAND_GAME, SUBCOMMAND_PLAY, SUBCOMMAND_RETRACE
    }

    // The shape of JenrothOptions::parse.
    private static final class Options {
        private Subcommand subcommand = Subcommand.SUBCOMMAND_GAME;
        private OePath dataPath = OePath.EMPTY;
        private Boolean portable = null;
        private boolean headless = false;
        private LogLevel logLevel = null;
        private float speed = 1.0f;
        private final List<OePath> traces = new ArrayList<>();
        private boolean helpPrinted = false;
        private String output = "";

        private static Options parse(String... args) {
            Options result = new Options();
            CliApp app = new CliApp();

            app.add_option("--data-path", OePath.class, v -> result.dataPath = v, "Path to MM7 data, 100%.")
                    .check(CliValidator.ExistingDirectory).option_text("PATH");
            app.add_flag("--portable", v -> result.portable = v, "Run in portable mode.");
            app.add_option("--log-level", LogLevel.class, v -> result.logLevel = v, "Log level.")
                    .option_text("LOG_LEVEL");
            app.add_flag_callback("-v,--verbose", () -> result.logLevel = LogLevel.LOG_TRACE,
                    "Set log level to 'trace'.");
            app.set_help_flag("-h,--help", "Print help and exit.");

            CliApp play = app.add_subcommand("play", "Play provided traces.", v -> result.subcommand = v,
                    Subcommand.SUBCOMMAND_PLAY).fallthrough();
            play.add_option("--speed", float.class, v -> result.speed = v, "Playback speed.").option_text("SPEED");
            play.add_option("TRACE", OePath.class, result.traces, "Path to trace file(s) to play.")
                    .required().option_text("...");
            play.set_help_flag("-h,--help", "Print help and exit.");

            CliApp retrace = app.add_subcommand("retrace", "Retrace traces and exit.", v -> result.subcommand = v,
                    Subcommand.SUBCOMMAND_RETRACE).fallthrough();
            app.add_flag("--headless", v -> result.headless = v, "Run in headless mode.");
            retrace.add_option("TRACE", OePath.class, result.traces, "Path to trace file(s) to retrace.")
                    .option_text("...");

            app.add_flag("--exit-after-start", v -> {}, "Hidden option.").group("");

            result.helpPrinted = app.parse(args);
            return result;
        }
    }

    private static String captureOutput(Runnable runnable) {
        PrintStream out = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            runnable.run();
        } finally {
            System.setOut(out);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void Defaults() {
        Options options = Options.parse();

        assertEquals(Subcommand.SUBCOMMAND_GAME, options.subcommand);
        assertNull(options.portable);
        assertNull(options.logLevel);
        assertFalse(options.helpPrinted);
    }

    @Test
    void Options_() {
        Options options = Options.parse("--data-path", ".", "--portable", "--log-level=info", "--headless");

        assertEquals(OePath.of("."), options.dataPath);
        assertEquals(true, options.portable);
        assertEquals(LogLevel.LOG_INFO, options.logLevel);
        assertTrue(options.headless);
    }

    @Test
    void CallbacksRunInDefinitionOrder() {
        assertEquals(LogLevel.LOG_TRACE, Options.parse("-v", "--log-level", "info").logLevel);
        assertEquals(LogLevel.LOG_TRACE, Options.parse("--log-level", "info", "-v", "-v").logLevel);
        assertEquals(false, Options.parse("--portable=false").portable);
        assertEquals(true, Options.parse("--portable=false", "--portable").portable);
        assertEquals(LogLevel.LOG_TRACE, Options.parse("--verbose", "--headless").logLevel);
    }

    @Test
    void Subcommands() {
        Options play = Options.parse("play", "--speed", "2.5", "a.json", "--headless", "b.json");
        assertEquals(Subcommand.SUBCOMMAND_PLAY, play.subcommand);
        assertEquals(2.5f, play.speed);
        assertEquals(List.of(OePath.of("a.json"), OePath.of("b.json")), play.traces);
        assertTrue(play.headless);

        Options retrace = Options.parse("--headless", "retrace", "--log-level", "error");
        assertEquals(Subcommand.SUBCOMMAND_RETRACE, retrace.subcommand);
        assertEquals(List.of(), retrace.traces);
        assertEquals(LogLevel.LOG_ERROR, retrace.logLevel);
    }

    @Test
    void Errors() {
        assertThrows(OeException.class, () -> Options.parse("play"));
        assertThrows(OeException.class, () -> Options.parse("--unknown"));
        assertThrows(OeException.class, () -> Options.parse("stray"));
        assertThrows(OeException.class, () -> Options.parse("--log-level"));
        assertThrows(OeException.class, () -> Options.parse("--log-level", "loud"));
        assertThrows(OeException.class, () -> Options.parse("--log-level", "info", "--log-level", "info"));
        assertThrows(OeException.class, () -> Options.parse("play", "--speed", "fast", "a.json"));
        assertThrows(OeException.class, () -> Options.parse("--portable=maybe"));
        assertThrows(OeException.class, () -> Options.parse("--portable", "false"));

        OeException e = assertThrows(OeException.class, () -> Options.parse("--data-path", "no-such-directory"));
        assertEquals("--data-path: Directory does not exist: no-such-directory", e.getMessage());
    }

    @Test
    void Help() {
        Options[] options = new Options[1];
        String output = captureOutput(() -> options[0] = Options.parse("--help", "--log-level", "loud"));

        assertTrue(options[0].helpPrinted);
        assertTrue(output.contains("--data-path"), output);
        assertTrue(output.contains("100%."), output);
        assertTrue(output.contains("retrace"), output);
        assertFalse(output.contains("--exit-after-start"), output);
    }

    @Test
    void SubcommandHelp() {
        Options[] options = new Options[1];
        String output = captureOutput(() -> options[0] = Options.parse("play", "-h"));

        assertTrue(options[0].helpPrinted);
        assertEquals(Subcommand.SUBCOMMAND_GAME, options[0].subcommand); // Callbacks don't run.
        assertTrue(output.contains("--speed"), output);
        assertTrue(output.contains("TRACE ..."), output);
        assertFalse(output.contains("--data-path"), output);
    }

    @Test
    void RequiredSubcommandAndPositionals() {
        String[] result = new String[2];
        CliApp app = new CliApp("Archive tool.");
        app.require_subcommand();
        CliApp extract = app.add_subcommand("extract", "Extract.").fallthrough();
        extract.add_option("ARCHIVE", v -> result[0] = v, "Archive.").required().option_text(" ");
        extract.add_option("OUTPUT", v -> result[1] = v, "Output.").required().option_text(" ");

        assertThrows(OeException.class, () -> app.parse(new String[] {}));
        assertThrows(OeException.class, () -> app.parse(new String[] {"extract", "a.lod"}));
        assertThrows(OeException.class, () -> app.parse(new String[] {"extract", "a.lod", "out", "extra"}));
        assertFalse(app.parse(new String[] {"extract", "a.lod", "@out"}));
        assertEquals("a.lod", result[0]);
        assertEquals("@out", result[1]);
    }

    @Test
    void WindowsStyleOptions() {
        assumeTrue(OePath.IS_WINDOWS);

        Options options = Options.parse("/log-level:info", "/headless", "/data-path", ".", "play", "/speed", "2", "a");

        assertEquals(LogLevel.LOG_INFO, options.logLevel);
        assertTrue(options.headless);
        assertEquals(OePath.of("."), options.dataPath);
        assertEquals(2.0f, options.speed);
    }

    @Test
    void VersionFlag() {
        CliApp app = new CliApp();
        app.set_version_flag("--version", "1.2.3");

        String output = captureOutput(() -> assertTrue(app.parse(new String[] {"--version"})));

        assertEquals("1.2.3", output.strip());
    }
}
