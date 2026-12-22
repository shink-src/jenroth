package org.jenroth.library.logger;

/**
 * When integrating an external log source into the logging framework, you would usually need:
 * <ol>
 * <li>To forward external log messages into {@link Logger}.</li>
 * <li>To control the log level of the external log source.</li>
 * </ol>
 * This class is an abstraction for #2.
 */
public interface LogSource {
    LogLevel level();

    void setLevel(LogLevel level);
}
