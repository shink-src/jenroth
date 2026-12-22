package org.jenroth.library.platform.proxy;

import org.jenroth.library.platform.PlatformOpenGLContext;

/**
 * A {@link PlatformOpenGLContext} that forwards to another one. Override a method and call
 * {@code ProxyOpenGLContext.super.method()} to forward from there.
 */
public interface ProxyOpenGLContext extends PlatformOpenGLContext {
    ProxyBase<PlatformOpenGLContext> openGLContextProxy();

    static ProxyOpenGLContext of(PlatformOpenGLContext base) {
        ProxyBase<PlatformOpenGLContext> proxy = new ProxyBase<>(base);
        return () -> proxy;
    }

    @Override
    default boolean bind() {
        return openGLContextProxy().nonNullBase().bind();
    }

    @Override
    default boolean unbind() {
        return openGLContextProxy().nonNullBase().unbind();
    }

    @Override
    default long nativeHandle() {
        return openGLContextProxy().nonNullBase().nativeHandle();
    }

    @Override
    default void swapBuffers() {
        openGLContextProxy().nonNullBase().swapBuffers();
    }

    @Override
    default long getProcAddress(String name) {
        return openGLContextProxy().nonNullBase().getProcAddress(name);
    }
}
