package org.jenroth.library.logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Log sink that stores messages until they're flushed into a {@link Logger}.
 */
public final class BufferLogSink implements LogSink {
    private record LogMessage(LogCategory category, LogLevel level, String message) {}

    private final List<LogMessage> _buffer = new ArrayList<>();

    @Override
    public void write(LogCategory category, LogLevel level, String message) {
        _buffer.add(new LogMessage(category, level, message));
    }

    public void flush(Logger target) {
        for (LogMessage message : _buffer)
            target.log(message.category(), message.level(), "{}", message.message());
        _buffer.clear();
    }
}
