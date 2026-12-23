package org.jenroth.application.startup;

import static org.jenroth.library.logger.LogLevel.LOG_ERROR;
import static org.jenroth.library.logger.LogLevel.LOG_NONE;
import static org.jenroth.library.logger.LogLevel.LOG_TRACE;
import static org.jenroth.library.logger.Logger.mmError;

import java.lang.invoke.MethodHandles;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.logger.BufferLogSink;
import org.jenroth.library.logger.DistLogSink;
import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSink;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.logger.RotatingLogSink;
import org.jenroth.media.FFmpegLogProxy;

/**
 * Creates the global {@link Logger}, buffering everything that's logged until {@link #initialize} is called. Closing
 * flushes the buffer if {@code initialize} was never called, and then restores the fallback logger.
 */
public final class LogStarter implements AutoCloseable {
    private final DistLogSink rootLogSink = new DistLogSink();
    private final Logger logger;
    private BufferLogSink bufferLogSink = new BufferLogSink(); // Holds messages until the log level is known.
    private LogSink defaultLogSink;
    private LogSink userLogSink;
    private boolean initialized = false;

    public LogStarter() {
        ensureFFmpegLogCategory();

        logger = new Logger(LOG_TRACE, rootLogSink);
        rootLogSink.addLogSink(bufferLogSink);

        // Quiet down FFMPEG logs a little.
        logger.setLevel(LogCategory.instance("ffmpeg"), LOG_ERROR);
    }

    @Override
    public void close() {
        // We never got around to finding out the desired log level => flush everything at LOG_TRACE.
        if (!initialized) {
            try {
                initialize(null, LOG_TRACE);
            } catch (RuntimeException e) {
                // Nothing we can do here.
            }
        }

        if (userLogSink != null)
            userLogSink.close();
        if (defaultLogSink != null)
            defaultLogSink.close();
        logger.close();
    }

    /**
     * @param userFs                        File system to write the log files into, or {@code null} to not write any.
     * @param logLevel                      Log level to apply to the buffered and all following messages.
     */
    public void initialize(FileSystem userFs, LogLevel logLevel) {
        assert !initialized;
        initialized = true;

        defaultLogSink = LogSink.createDefaultSink();
        rootLogSink.addLogSink(defaultLogSink);

        // Set up filesystem logging. We skip this on LOG_NONE b/c we don't want any FS changes in this case.
        if (userFs != null && logLevel != LOG_NONE) {
            try {
                userLogSink = new RotatingLogSink("logs/jenroth.log", userFs, 16);
                rootLogSink.addLogSink(userLogSink);
            } catch (RuntimeException e) {
                mmError("Could not open log file for writing: {}", e.getMessage());
            }
        }

        rootLogSink.removeLogSink(bufferLogSink);
        logger.setLevel(logLevel);
        bufferLogSink.flush(logger);
        bufferLogSink = null;
    }

    public DistLogSink rootSink() {
        return rootLogSink;
    }

    private static void ensureFFmpegLogCategory() {
        try {
            MethodHandles.lookup().ensureInitialized(FFmpegLogProxy.class); // Registers the "ffmpeg" log category.
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }
}
