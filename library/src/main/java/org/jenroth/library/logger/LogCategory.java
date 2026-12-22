package org.jenroth.library.logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Log category, usually used to differentiate logging calls from different subsystems.
 *
 * <p>Intended usage is to just create a {@code static final} instance in a class, and use it when logging. The
 * category is only registered once its class is initialized.
 *
 * <p>Log category can be associated with a {@link LogSource}, which will then be used when changing per-category log
 * levels.
 */
public final class LogCategory implements AutoCloseable {
    static final int UNSET = -1;

    private static final Map<String, LogCategory> _storage = new LinkedHashMap<>();

    private final String _name;
    private final LogSource _source;
    private final boolean _registered;

    // Storing log level here is an implementation detail - it makes it possible to check the log level inside a
    // logging call in just two memory reads.
    LogLevel _level; // Null if there's no per-category level.

    // Same as above, but we store LOG_NONE_BARRIER instead of LOG_NONE here so that when we don't read the docs and
    // try to log at LOG_NONE, the message is always ignored.
    int _adjustedLevel = UNSET;

    public LogCategory(String name) {
        this(name, null);
    }

    /**
     * Creates and registers a new log category instance.
     *
     * @param name                          Name of the log category. Different instances are expected to have
     *                                      different names, and the constructor will assert if this is not satisfied.
     * @param source                        Log source, if any.
     */
    public LogCategory(String name, LogSource source) {
        _name = name;
        _source = source;
        _registered = true;
        synchronized (_storage) {
            assert !_storage.containsKey(name);
            _storage.put(name, this);
        }
    }

    /**
     * Creates an unnamed category that's not registered in the global category list.
     */
    LogCategory() {
        _name = "";
        _source = null;
        _registered = false;
    }

    public String name() {
        return _name;
    }

    public LogSource source() {
        return _source;
    }

    public static List<LogCategory> instances() {
        synchronized (_storage) {
            return new ArrayList<>(_storage.values());
        }
    }

    /**
     * @param name                          Name of the log category.
     * @return                              Registered category with the given name, or {@code null}.
     */
    public static LogCategory instance(String name) {
        synchronized (_storage) {
            return _storage.get(name);
        }
    }

    /**
     * Unregisters this category.
     */
    @Override
    public void close() {
        if (!_registered)
            return;

        synchronized (_storage) {
            _storage.remove(_name, this);
        }
    }

    /**
     * @return                              Log level as stored in {@code _adjustedLevel}. {@code LOG_NONE} maps above
     *                                      every other level, so that messages logged at {@code LOG_NONE} are always
     *                                      dropped.
     */
    static int adjustLevel(LogLevel level) {
        return level == LogLevel.LOG_NONE ? LogLevel.LOG_NONE_BARRIER : level.value();
    }
}
