package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLVideo.*;

import org.jenroth.library.platform.PlatformOpenGLContext;

public final class SdlOpenGLContext implements PlatformOpenGLContext {
    private final SdlPlatformSharedState state;
    private final long window;
    private final long context;

    SdlOpenGLContext(SdlPlatformSharedState state, long window, long context) {
        assert state != null;
        assert window != 0;
        assert context != 0;

        this.state = state;
        this.window = window;
        this.context = context;
    }

    @Override
    public boolean bind() {
        boolean succeeded = SDL_GL_MakeCurrent(window, context);

        if (!succeeded)
            state.logSdlError("SDL_GL_MakeCurrent");

        return succeeded;
    }

    @Override
    public boolean unbind() {
        boolean succeeded = SDL_GL_MakeCurrent(window, 0);

        if (!succeeded)
            state.logSdlError("SDL_GL_MakeCurrent");

        return succeeded;
    }

    @Override
    public long nativeHandle() {
        return context;
    }

    @Override
    public void swapBuffers() {
        if (!SDL_GL_SwapWindow(window))
            state.logSdlError("SDL_GL_SwapWindow");
    }

    @Override
    public long getProcAddress(String name) {
        if (SDL_GL_GetCurrentWindow() != window || SDL_GL_GetCurrentContext() != context)
            if (!bind())
                return 0;

        return SDL_GL_GetProcAddress(name);
    }
}
