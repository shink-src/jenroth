package org.jenroth.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.logger.LogLevel.LOG_ERROR;
import static org.jenroth.library.logger.LogLevel.LOG_TRACE;
import static org.jenroth.library.logger.LogLevel.LOG_WARNING;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

class JenrothOptionsTest {
    private static JenrothOptions parse(String... args) {
        return JenrothOptions.parse(args);
    }

    @Test
    void theGameRunsByDefault(@TempDir Path dir) {
        JenrothOptions options = parse("--data-path", dir.toString(), "--log-level", "warning");

        assertEquals(JenrothOptions.Subcommand.SUBCOMMAND_GAME, options.subcommand);
        assertEquals(OePath.of(dir.toString()), options.dataPath);
        assertEquals(LOG_WARNING, options.logLevel);
        assertFalse(options.ramFsUserData);
        assertFalse(options.quickStart);
        assertNull(parse().logLevel);
        assertEquals(LOG_TRACE, parse("-v").logLevel);
    }

    @Test
    void retraceDoesNotTouchUserData() {
        JenrothOptions options = parse("retrace", "--headless", "a.json", "b.json");

        assertEquals(JenrothOptions.Subcommand.SUBCOMMAND_RETRACE, options.subcommand);
        assertEquals(List.of(OePath.of("a.json"), OePath.of("b.json")), options.retrace.traces);
        assertTrue(options.headless);
        assertTrue(options.ramFsUserData);
        assertTrue(options.quickStart);
        assertEquals(LOG_ERROR, options.logLevel);
    }

    @Test
    void playTakesASpeed() {
        JenrothOptions options = parse("play", "--speed", "2", "a.json");

        assertEquals(JenrothOptions.Subcommand.SUBCOMMAND_PLAY, options.subcommand);
        assertEquals(2.0f, options.play.speed);
        assertEquals(List.of(OePath.of("a.json")), options.play.traces);
        assertTrue(options.ramFsUserData);
    }

    @Test
    void portableModeKeepsEverythingInTheCurrentFolder() {
        JenrothOptions options = parse("--portable");

        assertEquals(Fs.cwd(), options.dataPath);
        assertEquals(Fs.cwd(), options.userPath);
    }

    @Test
    void invalidCommandLinesThrow(@TempDir Path dir) {
        assertThrows(OeException.class, () -> parse("retrace"));
        assertThrows(OeException.class, () -> parse("play"));
        assertThrows(OeException.class, () -> parse("--exit-after-start", "retrace", "a.json"));
        assertThrows(OeException.class, () -> parse("--data-path", dir.resolve("missing").toString()));
    }

    @Test
    void helpStopsTheGameFromStarting() {
        assertTrue(parse("--help").helpPrinted);
        assertEquals(1, Jenroth.jenrothMain(new String[] {"play", "--help"}));
    }
}
