package org.jenroth.library.environment;

import org.jenroth.library.environment.posix.PosixEnvironment;
import org.jenroth.library.environment.win.WinEnvironment;
import org.jenroth.utility.system.OePath;

/**
 * Base interface akin to {@code Platform} that provides an abstraction for the process's environment.
 *
 * <p>Environment variables are read and written through the C runtime, so that native libraries see the changes.
 * {@link System#getenv(String)} returns a snapshot of the environment and doesn't see later changes. The standard
 * implementations use the foreign function API, so the application has to be started with
 * {@code --enable-native-access=ALL-UNNAMED}.
 *
 * <p>Why is this interface not a part of {@code Platform}? Mainly for the following reasons:
 * <ul>
 * <li>{@code Platform} handles an unrelated domain (UI and window management). Using a {@code NullPlatform} while still
 * relying on {@code Environment} working as usual looks like a perfectly valid use case.
 * <li>Posix and Windows {@code Environment} implementations don't depend on SDL, but if {@code Environment} was a part
 * of {@code Platform} then we'd still drag SDL with it (and into our unit tests).
 * <li>{@code Environment} doesn't depend on {@code Logger}.
 * </ul>
 */
public interface Environment {
    /**
     * @return                              Newly created standard {@code Environment} instance.
     */
    static Environment createStandardEnvironment() {
        return OePath.IS_WINDOWS ? new WinEnvironment() : new PosixEnvironment();
    }

    /**
     * Windows-only function for querying the registry. Always returns an empty string on non-Windows systems.
     *
     * @param path                          Registry path to query.
     * @return                              Value at the given path, or an empty string in case of an error.
     */
    String queryRegistry(String path);

    /**
     * Accessor for various system paths.
     *
     * @param path                          Path to get.
     * @return                              Requested path, or an empty string in case of an error.
     */
    String path(EnvironmentPath path);

    /**
     * Same as C {@code getenv}.
     *
     * <p>Returns an empty string for non-existent environment variables, and thus doesn't distinguish between empty and
     * non-existent values (and you shouldn't, either).
     *
     * @param key                           Name of the environment variable to query. UTF-8 on POSIX.
     * @return                              Value of the environment variable.
     */
    String getenv(String key);

    /**
     * Same as POSIX {@code setenv(key, value, 1)}.
     *
     * @param key                           Name of the environment variable to set.
     * @param value                         Value of the environment variable.
     */
    void setenv(String key, String value);
}
