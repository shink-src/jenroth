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
    private static final Logger _fallbackLogger = new Logger(LOG_TRACE, new FallbackLogSink(), Detached.DETACHED);

    private static volatile Logger _logger = _fallbackLogger;

    private enum Detached { DETACHED }

    private final Object _mutex = new Object();
    private final LogCategory _defaultCategory = new LogCategory();
    private LogSink _sink;

    /**
     * Creates a logger and installs it as the global one.
     *
     * @param level                         Log level of the default category.
     * @param sink                          Sink to write into.
     */
    public Logger(LogLevel level, LogSink sink) {
        this(level, sink, Detached.DETACHED);

        synchronized (Logger.class) {
            assert _logger == _fallbackLogger;
            _logger = this;
        }
    }

    private Logger(LogLevel level, LogSink sink, Detached detached) {
        assert sink != null;
        _defaultCategory._level = level;
        _defaultCategory._adjustedLevel = LogCategory.adjustLevel(level);
        _sink = sink;
    }

    /**
     * Restores the fallback logger as the global one.
     */
    @Override
    public void close() {
        if (this == _fallbackLogger)
            return;

        synchronized (Logger.class) {
            assert _logger == this;
            _logger = _fallbackLogger;
        }
    }

    /**
     * @return                              Global logger instance, never {@code null}.
     */
    public static Logger logger() {
        return _logger;
    }

    public static Logger fallbackLogger() {
        return _fallbackLogger;
    }

    // LogCategory API.

    public boolean shouldLog(LogCategory category, LogLevel level) {
        int categoryLevel = category._adjustedLevel;
        return level.value() >= (categoryLevel != LogCategory.UNSET ? categoryLevel : _defaultCategory._adjustedLevel);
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
        return level.value() >= _defaultCategory._adjustedLevel;
    }

    public void log(LogLevel level, String fmt, Object... args) {
        log(_defaultCategory, level, fmt, args);
    }

    public void trace(String fmt, Object... args) {
        trace(_defaultCategory, fmt, args);
    }

    public void debug(String fmt, Object... args) {
        debug(_defaultCategory, fmt, args);
    }

    public void info(String fmt, Object... args) {
        info(_defaultCategory, fmt, args);
    }

    public void warning(String fmt, Object... args) {
        warning(_defaultCategory, fmt, args);
    }

    public void error(String fmt, Object... args) {
        error(_defaultCategory, fmt, args);
    }

    public void critical(String fmt, Object... args) {
        critical(_defaultCategory, fmt, args);
    }

    // Log level handling. NOT thread-safe.

    public LogLevel level() {
        return _defaultCategory._level;
    }

    public void setLevel(LogLevel level) {
        if (_defaultCategory._level == level)
            return;

        _defaultCategory._level = level;
        _defaultCategory._adjustedLevel = LogCategory.adjustLevel(level);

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
            category.source().setLevel(level != null ? level : _defaultCategory._level);
    }

    // Sink handling. NOT thread-safe.

    public LogSink sink() {
        return _sink;
    }

    public void setSink(LogSink sink) {
        assert sink != null;
        _sink = sink;
    }

    private void logV(LogCategory category, LogLevel level, String fmt, Object[] args) {
        String message = Format.format(fmt, args);

        synchronized (_mutex) {
            _sink.write(category, level, message);
        }
    }

    // Logging into the global logger.

    public static void MM_LOG(LogLevel level, String fmt, Object... args) {
        Logger logger = _logger;
        if (logger.shouldLog(level))
            logger.log(level, fmt, args);
    }

    /**
     * Same as {@link #MM_LOG}, but logs into the provided category.
     *
     * @param category                      Category to log into.
     * @param level                         Level to log at.
     * @param fmt                           {@code fmt} format string.
     * @param args                          Format arguments.
     */
    public static void MM_LOG_IN(LogCategory category, LogLevel level, String fmt, Object... args) {
        Logger logger = _logger;
        if (logger.shouldLog(category, level))
            logger.log(category, level, fmt, args);
    }

    public static void MM_TRACE(String fmt, Object... args) {
        MM_LOG(LOG_TRACE, fmt, args);
    }

    public static void MM_DEBUG(String fmt, Object... args) {
        MM_LOG(LOG_DEBUG, fmt, args);
    }

    public static void MM_INFO(String fmt, Object... args) {
        MM_LOG(LOG_INFO, fmt, args);
    }

    public static void MM_WARNING(String fmt, Object... args) {
        MM_LOG(LOG_WARNING, fmt, args);
    }

    public static void MM_ERROR(String fmt, Object... args) {
        MM_LOG(LOG_ERROR, fmt, args);
    }

    public static void MM_CRITICAL(String fmt, Object... args) {
        MM_LOG(LOG_CRITICAL, fmt, args);
    }

    public static void MM_TRACE_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_TRACE, fmt, args);
    }

    public static void MM_DEBUG_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_DEBUG, fmt, args);
    }

    public static void MM_INFO_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_INFO, fmt, args);
    }

    public static void MM_WARNING_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_WARNING, fmt, args);
    }

    public static void MM_ERROR_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_ERROR, fmt, args);
    }

    public static void MM_CRITICAL_IN(LogCategory category, String fmt, Object... args) {
        MM_LOG_IN(category, LOG_CRITICAL, fmt, args);
    }
}
