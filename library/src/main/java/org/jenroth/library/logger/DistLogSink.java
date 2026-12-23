package org.jenroth.library.logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Log sink that distributes what's written into it into other log sinks.
 */
public final class DistLogSink implements LogSink {
    private final List<LogSink> logSinks = new ArrayList<>();

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        for (LogSink logSink : logSinks)
            logSink.write(category, level, message);
    }

    public void addLogSink(LogSink logSink) {
        logSinks.add(logSink);
    }

    public void removeLogSink(LogSink logSink) {
        logSinks.removeIf(sink -> sink == logSink);
    }
}
