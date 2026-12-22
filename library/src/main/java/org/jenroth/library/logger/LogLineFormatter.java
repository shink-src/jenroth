package org.jenroth.library.logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The default {@code spdlog} line format, {@code [2023-01-02 03:04:05.678] [category] [level] message}.
 */
final class LogLineFormatter {
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);

    private LogLineFormatter() {}

    /**
     * @param category                      Log category.
     * @param level                         Log level.
     * @param message                       Log message.
     * @param color                         Whether to color the level name with ANSI escape sequences.
     * @return                              Formatted line, including the end of line.
     */
    static String format(LogCategory category, LogLevel level, String message, boolean color) {
        StringBuilder result = new StringBuilder(message.length() + 64);
        result.append('[');
        TIMESTAMP.formatTo(LocalDateTime.now(), result);
        result.append("] ");
        if (!category.name().isEmpty())
            result.append('[').append(category.name()).append("] ");
        result.append('[');
        if (color)
            result.append(colorCode(level));
        result.append(LogEnumFunctions.translateLogLevel(level));
        if (color)
            result.append("\033[m");
        result.append("] ").append(message).append(System.lineSeparator());
        return result.toString();
    }

    private static String colorCode(LogLevel level) {
        return switch (level) {
            case LOG_TRACE -> "\033[37m";
            case LOG_DEBUG -> "\033[36m";
            case LOG_INFO -> "\033[32m";
            case LOG_WARNING -> "\033[33m\033[1m";
            case LOG_ERROR -> "\033[31m\033[1m";
            case LOG_CRITICAL -> "\033[1m\033[41m";
            case LOG_NONE -> "";
        };
    }
}
