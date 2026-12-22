package org.jenroth.library.platform.proxy;

import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;

/**
 * A {@link PlatformEventLoop} that forwards to another one. Override a method and call
 * {@code ProxyEventLoop.super.method()} to forward from there.
 */
public interface ProxyEventLoop extends PlatformEventLoop {
    ProxyBase<PlatformEventLoop> eventLoopProxy();

    static ProxyEventLoop of(PlatformEventLoop base) {
        ProxyBase<PlatformEventLoop> proxy = new ProxyBase<>(base);
        return () -> proxy;
    }

    @Override
    default void exec(PlatformEventHandler eventHandler) {
        eventLoopProxy().nonNullBase().exec(eventHandler);
    }

    @Override
    default void quit() {
        eventLoopProxy().nonNullBase().quit();
    }

    @Override
    default void processMessages(PlatformEventHandler eventHandler) {
        eventLoopProxy().nonNullBase().processMessages(eventHandler);
    }

    @Override
    default void waitForMessages() {
        eventLoopProxy().nonNullBase().waitForMessages();
    }
}
