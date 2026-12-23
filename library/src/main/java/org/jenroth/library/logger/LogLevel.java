package org.jenroth.library.logger;

import org.jenroth.library.serialization.CaseSensitivity;
import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

/**
 * Log level as used by {@link Logger}.
 */
public enum LogLevel implements IntEnum {
    LOG_NONE(0), // Special log level essentially meaning "please don't log anything." Trying to log a message with this
                 // log level will always drop it.
    LOG_TRACE(1),
    LOG_DEBUG(2),
    LOG_INFO(3),
    LOG_WARNING(4),
    LOG_ERROR(5),
    LOG_CRITICAL(6);

    static final int LOG_NONE_BARRIER = 7; // One above LOG_CRITICAL.

    // Names come from `logLevelName` so that it stays in sync with what's serialized.
    public static final EnumSerializer<LogLevel> SERIALIZER =
            EnumSerializer.builder(LogLevel.class, CaseSensitivity.CASE_INSENSITIVE)
                    .add(LOG_NONE, logLevelName(LOG_NONE))
                    .add(LOG_TRACE, logLevelName(LOG_TRACE))
                    .add(LOG_DEBUG, logLevelName(LOG_DEBUG))
                    .add(LOG_INFO, logLevelName(LOG_INFO))
                    .add(LOG_WARNING, logLevelName(LOG_WARNING))
                    .add(LOG_ERROR, logLevelName(LOG_ERROR))
                    .add(LOG_CRITICAL, logLevelName(LOG_CRITICAL))
                    .add(LOG_TRACE, "verbose") // Compatibility.
                    .register();

    private final int value;

    LogLevel(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static LogLevel of(int value) {
        return IntEnum.of(LogLevel.class, value);
    }

    /**
     * @param level                         Log level.
     * @return                              Lowercase name of the level, as used in log lines and in serialization.
     */
    public static String logLevelName(LogLevel level) {
        return switch (level) {
            case LOG_NONE -> "none";
            case LOG_TRACE -> "trace";
            case LOG_DEBUG -> "debug";
            case LOG_INFO -> "info";
            case LOG_WARNING -> "warning";
            case LOG_ERROR -> "error";
            case LOG_CRITICAL -> "critical";
        };
    }
}
