package org.jenroth.library.platform.proxy;

import org.jenroth.library.platform.PlatformGamepad;

/**
 * A {@link PlatformGamepad} that forwards to another one.
 */
public interface ProxyGamepad extends PlatformGamepad {
    ProxyBase<PlatformGamepad> gamepadProxy();

    static ProxyGamepad of(PlatformGamepad base) {
        ProxyBase<PlatformGamepad> proxy = new ProxyBase<>(base);
        return () -> proxy;
    }

    @Override
    default String model() {
        return gamepadProxy().nonNullBase().model();
    }

    @Override
    default String serial() {
        return gamepadProxy().nonNullBase().serial();
    }
}
