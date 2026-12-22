package org.jenroth.library.logger;

/**
 * Log sink interface.
 *
 * <p>Log level handling and log formatting are done in {@link Logger}. {@code LogSink} implementations are expected to
 * just dump the log message and do nothing else.
 *
 * @see Logger#setSink
 */
public interface LogSink extends AutoCloseable {
    /**
     * Writes out the log message.
     *
     * <p>Calls into {@code write} from the {@link Logger} instance are guaranteed to be serialized with a lock, so you
     * don't need to do any locking in your implementation.
     *
     * @param category                      Log category.
     * @param level                         Log level.
     * @param message                       Log message.
     */
    void write(LogCategory category, LogLevel level, String message);

    /**
     * Releases the resources owned by this sink, if any.
     */
    @Override
    default void close() {}

    /**
     * @return                              Default sink, writes colored lines to stderr. On Windows it also writes to
     *                                      an attached native debugger.
     */
    static LogSink createDefaultSink() {
        if (!System.getProperty("os.name").startsWith("Windows"))
            return new StderrColorLogSink();

        DistLogSink result = new DistLogSink();
        result.addLogSink(new MsvcDebuggerLogSink());
        result.addLogSink(new StderrColorLogSink());
        return result;
    }
}
