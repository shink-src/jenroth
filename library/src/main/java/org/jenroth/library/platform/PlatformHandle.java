package org.jenroth.library.platform;

/**
 * Base of the platform API handles. Closing a handle destroys the underlying platform object. Proxies don't own what
 * they proxy, so closing a proxy does nothing.
 */
public interface PlatformHandle extends AutoCloseable {
    @Override
    default void close() {}
}
