package org.jenroth.library.logger;

import static org.jenroth.library.logger.LogLevel.LOG_CRITICAL;
import static org.jenroth.library.logger.LogLevel.LOG_DEBUG;
import static org.jenroth.library.logger.LogLevel.LOG_ERROR;
import static org.jenroth.library.logger.LogLevel.LOG_INFO;
import static org.jenroth.library.logger.LogLevel.LOG_TRACE;
import static org.jenroth.library.logger.LogLevel.LOG_WARNING;

import java.util.Optional;

import org.jenroth.utility.string.Format;

/**
 * Main logging class.
 *
 * <p>{@code Logger} is a singleton, but the user is supposed to create a {@code Logger} instance himself before using
 * it. This would usually be done in the first few lines of {@code main}. Logging before that point still works and
 * goes to stderr, so early messages, messages from the code that runs after the user-created logger is closed, and
 * messages from the command line tools that never create a logger are not lost.
 *
 * <p>Some notes on design decisions:
 * <ol>
 * <li>{@code Logger} supports hooking into other logging frameworks, translating the log levels appropriately. Thus,
 * it's possible to create separate {@link LogCategory} instances for SDL and FFmpeg logs, and manage log levels
 * through the {@code Logger} interface. Setting global log level to {@code LOG_CRITICAL} will then prevent both SDL
 * and FFmpeg from emitting any non-critical log messages - the important point being that they will be filtered out at
 * SDL/FFmpeg level, and not in the {@code Logger} code.</li>
 * <li>Point (1) above led to settling on making {@code Logger} a singleton. This is what pretty much all other logging
 * libraries do, and thus supporting both multiple {@code Logger} instances AND being able to hook into external
 * logging frameworks made very little sense.</li>
 * <li>This also made it possible to implement log categories efficiently by storing per-category log levels inside the
 * {@code LogCategory} objects.</li>
 * <li>Different logging targets are implemented with the {@link LogSink} interface. {@code LogSink} also makes it
 * possible to implement complex logging logic, i.e. writing all logs starting with {@code LOG_DEBUG} into a file, but
 * printing only errors to the console. It's up to the user to properly implement the log level handling in this
 * case.</li>
 * </ol>
 *
 * <p>The static {@code MM_*} methods are how you log. Format strings are {@code fmt} ones, see {@link Format}.
 * Formatting only happens when the message passes the log level check, but Java evaluates the arguments either way, so
 * check {@link #shouldLog(LogLevel)} first when computing them is expensive.
 */
public final class Logger implements AutoCloseable {
    /** Writes everything to stderr, and is what {@link #logger()} returns while there is no user-created logger. */
    private static final Logger fallbackLogger = new Logger(LOG_TRACE, new FallbackLogSink(), Detached.DETACHED);

    private static volatile Logger logger = fallbackLogger;

    private enum Detached { DETACHED }

    private final Object mutex = new Object();
    private final LogCategory defaultCategory = new LogCategory();
    private LogSink sink;

    /**
     * Creates a logger and installs it as the global one.
     *
     * @param level                         Log level of the default category.
     * @param sink                          Sink to write into.
     */
    public Logger(LogLevel level, LogSink sink) {
        this(level, sink, Detached.DETACHED);

        synchronized (Logger.class) {
            assert logger == fallbackLogger;
            logger = this;
        }
    }

    private Logger(LogLevel level, LogSink sink, Detached detached) {
        assert sink != null;
        defaultCategory._level = level;
        defaultCategory._adjustedLevel = LogCategory.adjustLevel(level);
        this.sink = sink;
    }

    /**
     * Restores the fallback logger as the global one.
     */
    @Override
    public void close() {
        if (this == fallbackLogger)
            return;

        synchronized (Logger.class) {
            assert logger == this;
            logger = fallbackLogger;
        }
    }

    /**
     * @return                              Global logger instance, never {@code null}.
     */
    public static Logger logger() {
        return logger;
    }

    public static Logger fallbackLogger() {
        return fallbackLogger;
    }

    // LogCategory API.

    public boolean shouldLog(LogCategory category, LogLevel level) {
        int categoryLevel = category._adjustedLevel;
        return level.value() >= (categoryLevel != LogCategory.UNSET ? categoryLevel : defaultCategory._adjustedLevel);
    }

    public void log(LogCategory category, LogLevel level, String fmt, Object... args) {
        if (shouldLog(category, level))
            logV(category, level, fmt, args);
    }

    public void trace(LogCategory category, String fmt, Object... args) {
        log(category, LOG_TRACE, fmt, args);
    }

    public void debug(LogCategory category, String fmt, Object... args) {
        log(category, LOG_DEBUG, fmt, args);
    }

    public void info(LogCategory category, String fmt, Object... args) {
        log(category, LOG_INFO, fmt, args);
    }

    public void warning(LogCategory category, String fmt, Object... args) {
        log(category, LOG_WARNING, fmt, args);
    }

    public void error(LogCategory category, String fmt, Object... args) {
        log(category, LOG_ERROR, fmt, args);
    }

    public void critical(LogCategory category, String fmt, Object... args) {
        log(category, LOG_CRITICAL, fmt, args);
    }

    // Default category API.

    public boolean shouldLog(LogLevel level) {
        return level.value() >= defaultCategory._adjustedLevel;
    }

    public void log(LogLevel level, String fmt, Object... args) {
        log(defaultCategory, level, fmt, args);
    }

    public void trace(String fmt, Object... args) {
        trace(defaultCategory, fmt, args);
    }

    public void debug(String fmt, Object... args) {
        debug(defaultCategory, fmt, args);
    }

    public void info(String fmt, Object... args) {
        info(defaultCategory, fmt, args);
    }

    public void warning(String fmt, Object... args) {
        warning(defaultCategory, fmt, args);
    }

    public void error(String fmt, Object... args) {
        error(defaultCategory, fmt, args);
    }

    public void critical(String fmt, Object... args) {
        critical(defaultCategory, fmt, args);
    }

    // Log level handling. NOT thread-safe.

    public LogLevel level() {
        return defaultCategory._level;
    }

    public void setLevel(LogLevel level) {
        if (defaultCategory._level == level)
            return;

        defaultCategory._level = level;
        defaultCategory._adjustedLevel = LogCategory.adjustLevel(level);

        for (LogCategory category : LogCategory.instances())
            if (category.source() != null && category._level == null)
                category.source().setLevel(level);
    }

    public Optional<LogLevel> level(LogCategory category) {
        return Optional.ofNullable(category._level);
    }

    /**
     * @param category                      Category to set the level for.
     * @param level                         New level, or {@code null} to follow the default level.
     */
    public void setLevel(LogCategory category, LogLevel level) {
        if (category._level == level)
            return;

        category._level = level;
        category._adjustedLevel = level == null ? LogCategory.UNSET : LogCategory.adjustLevel(level);

        if (category.source() != null)
            category.source().setLevel(level != null ? level : defaultCategory._level);
    }

    // Sink handling. NOT thread-safe.

    public LogSink sink() {
        return sink;
    }

    public void setSink(LogSink sink) {
        assert sink != null;
        this.sink = sink;
    }

    private void logV(LogCategory category, LogLevel level, String fmt, Object[] args) {
        String message = Format.format(fmt, args);

        synchronized (mutex) {
            sink.write(category, level, message);
        }
    }

    // Logging into the global logger.

    public static void mmLog(LogLevel level, String fmt, Object... args) {
        Logger logger = Logger.logger;
        if (logger.shouldLog(level))
            logger.log(level, fmt, args);
    }

    /**
     * Same as {@link #mmLog}, but logs into the provided category.
     *
     * @param category                      Category to log into.
     * @param level                         Level to log at.
     * @param fmt                           {@code fmt} format string.
     * @param args                          Format arguments.
     */
    public static void mmLogIn(LogCategory category, LogLevel level, String fmt, Object... args) {
        Logger logger = Logger.logger;
        if (logger.shouldLog(category, level))
            logger.log(category, level, fmt, args);
    }

    public static void mmTrace(String fmt, Object... args) {
        mmLog(LOG_TRACE, fmt, args);
    }

    public static void mmDebug(String fmt, Object... args) {
        mmLog(LOG_DEBUG, fmt, args);
    }

    public static void mmInfo(String fmt, Object... args) {
        mmLog(LOG_INFO, fmt, args);
    }

    public static void mmWarning(String fmt, Object... args) {
        mmLog(LOG_WARNING, fmt, args);
    }

    public static void mmError(String fmt, Object... args) {
        mmLog(LOG_ERROR, fmt, args);
    }

    public static void mmCritical(String fmt, Object... args) {
        mmLog(LOG_CRITICAL, fmt, args);
    }

    public static void mmTraceIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_TRACE, fmt, args);
    }

    public static void mmDebugIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_DEBUG, fmt, args);
    }

    public static void mmInfoIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_INFO, fmt, args);
    }

    public static void mmWarningIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_WARNING, fmt, args);
    }

    public static void mmErrorIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_ERROR, fmt, args);
    }

    public static void mmCriticalIn(LogCategory category, String fmt, Object... args) {
        mmLogIn(category, LOG_CRITICAL, fmt, args);
    }
}
