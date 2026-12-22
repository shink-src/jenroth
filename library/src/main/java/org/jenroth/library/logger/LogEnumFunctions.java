package org.jenroth.library.logger;

public final class LogEnumFunctions {
    private LogEnumFunctions() {}

    /**
     * @param level                         Log level.
     * @return                              Name of the matching {@code spdlog} level, as printed in log lines.
     */
    public static String translateLogLevel(LogLevel level) {
        return level == LogLevel.LOG_NONE ? "off" : LogLevel.logLevelName(level);
    }
}
