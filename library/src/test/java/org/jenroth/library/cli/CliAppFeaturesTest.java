package org.jenroth.library.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;

class CliAppFeaturesTest {
    // The CLI11 features that the game doesn't use itself.
    private static final class Options {
        private int level = 0;
        private int depth = 0;
        private float speed = 1.0f;
        private boolean loud = false;
        private boolean played = false;
        private final List<String> traces = new ArrayList<>();

        private final CliApp app = new CliApp("Tool.");

        private Options() {
            app.name("tool");
            app.add_option("--level", int.class, v -> level = v, "Level.").envname("OE_LEVEL");
            app.add_flag("--loud", v -> loud = v, "Be loud.").group("Sound");
            app.set_help_all_flag("--help-all", "Print all help.");

            CliApp play = app.add_subcommand("play", "Play.").callback(() -> played = true);
            play.add_option("--speed", float.class, v -> speed = v, "Speed.");
            play.add_option("-d,--depth", int.class, v -> depth = v, "Depth.");
            play.add_option("--trace", String.class, traces, "Traces.");

            CliApp extra = app.add_option_group("Extra", "Rarely needed.");
            extra.add_option("--seed", v -> {}, "Seed.");
        }

        private Options environment(Map<String, String> variables) {
            app._environment = variables::get;
            return this;
        }

        private Options parse(String... args) {
            app.parse(args);
            return this;
        }
    }

    private static String help(String... args) {
        PrintStream out = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            assertTrue(new Options().app.parse(args));
        } finally {
            System.setOut(out);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void DottedSubcommandOptions() {
        Options options = new Options().parse("--play.speed", "2", "--play.d=3", "--play.trace", "a", "b");
        assertEquals(2.0f, options.speed);
        assertEquals(3, options.depth);
        assertEquals(List.of("a", "b"), options.traces);
        assertTrue(options.played);

        assertThrows(OeException.class, () -> new Options().parse("--play.speed"));
        assertThrows(OeException.class, () -> new Options().parse("--play.level", "1"));
    }

    @Test
    void EnvironmentVariables() {
        Map<String, String> environment = Map.of("OE_LEVEL", "5");

        assertEquals(5, new Options().environment(environment).parse().level);
        assertEquals(2, new Options().environment(environment).parse("--level", "2").level);
    }

    @Test
    void ConfigFile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("tool.toml");
        Files.writeString(file, """
                # A comment.
                level = 7
                loud
                unknown = 1
                [play]
                speed = 2.5 # Trailing comment.
                trace = ["a b", 'c']
                """);

        Options options = new Options();
        options.app.set_config("--config", "", "Read a config file.", false);
        options.environment(Map.of("OE_LEVEL", "5")).parse("--config", file.toString());
        assertEquals(7, options.level); // The file takes precedence over the environment.
        assertTrue(options.loud);
        assertEquals(2.5f, options.speed);
        assertEquals(List.of("a b", "c"), options.traces);
        assertFalse(options.played);

        Options overridden = new Options();
        overridden.app.set_config("--config", file.toString(), "Read a config file.", false);
        assertEquals(1, overridden.parse("--level=1").level);
        assertEquals(2.5f, overridden.speed);
    }

    @Test
    void MissingConfigFile(@TempDir Path dir) {
        String missing = dir.resolve("missing.ini").toString();

        Options optional = new Options();
        optional.app.set_config("--config", missing, "Read a config file.", false);
        assertEquals(0, optional.parse().level);
        assertThrows(OeException.class, () -> optional.parse("--config", missing));

        Options required = new Options();
        required.app.set_config("--config", missing, "Read a config file.", true);
        assertThrows(OeException.class, () -> required.parse());
    }

    @Test
    void HelpSections() {
        String output = help("--help");

        assertEquals("""
                Tool.
                Usage: tool [OPTIONS] [SUBCOMMAND]

                Options:
                  -h,--help                   Print this help message and exit
                  --level INT (Env:OE_LEVEL)  Level.
                  --help-all                  Print all help.


                Sound:
                  --loud                      Be loud.
                [Option Group: Extra]
                  Rarely needed.
                  Options:
                    --seed TEXT                 Seed.

                Subcommands:
                  play                        Play.
                """, output.replace("\r\n", "\n"));
    }

    @Test
    void HelpAll() {
        String output = help("--help-all");

        assertTrue(output.contains("play"), output);
        assertTrue(output.contains("--speed FLOAT"), output);
        assertFalse(help("--help").contains("--speed"), output);
        assertTrue(help("play", "--help-all").contains("Usage: tool play [OPTIONS]"));
    }
}
