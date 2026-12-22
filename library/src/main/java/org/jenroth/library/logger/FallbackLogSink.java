package org.jenroth.library.logger;

/**
 * Bare-bones log sink that writes to stderr. This is what the fallback {@link Logger} writes into.
 */
public final class FallbackLogSink implements LogSink {
    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        String line = category.name().isEmpty()
                ? "[" + LogLevel.logLevelName(level) + "] " + message + "\n"
                : "[" + category.name() + "] [" + LogLevel.logLevelName(level) + "] " + message + "\n";

        System.err.print(line); // A single call keeps lines from interleaving.
        System.err.flush();
    }
}
