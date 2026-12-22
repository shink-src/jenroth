package org.jenroth.library.logger;

import java.io.Console;

/**
 * Writes log lines to stderr, colored when stderr is a terminal that understands ANSI escape sequences.
 */
final class StderrColorLogSink implements LogSink {
    private final boolean _color = isColorTerminal();

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        System.err.print(LogLineFormatter.format(category, level, message, _color));
        System.err.flush();
    }

    private static boolean isColorTerminal() {
        Console console = System.console();
        if (console == null || !console.isTerminal())
            return false;

        String term = System.getenv("TERM");
        if (System.getProperty("os.name").startsWith("Windows"))
            return term != null || System.getenv("WT_SESSION") != null; // Legacy conhost prints escapes verbatim.
        return System.getenv("COLORTERM") != null || (term != null && !term.equals("dumb"));
    }
}
