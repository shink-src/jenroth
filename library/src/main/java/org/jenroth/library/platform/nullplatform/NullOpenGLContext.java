package org.jenroth.library.platform.nullplatform;

import org.jenroth.library.platform.PlatformOpenGLContext;

public class NullOpenGLContext implements PlatformOpenGLContext {
    private final NullPlatformSharedState state;

    NullOpenGLContext(NullPlatformSharedState state) {
        assert state != null;

        this.state = state;
        bind();
    }

    @Override
    public void close() {
        state.contextByThread.values().removeIf(context -> context == this);
    }

    @Override
    public boolean bind() {
        state.contextByThread.put(Thread.currentThread(), this);
        return true;
    }

    @Override
    public boolean unbind() {
        return state.contextByThread.remove(Thread.currentThread(), this);
    }

    @Override
    public long nativeHandle() {
        return 0;
    }

    @Override
    public void swapBuffers() {
        // Do nothing.
    }

    @Override
    public long getProcAddress(String name) {
        return 0; // No OpenGL support.
    }
}
