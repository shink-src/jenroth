package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLVideo.*;

import org.jenroth.library.platform.PlatformOpenGLContext;

public final class SdlOpenGLContext implements PlatformOpenGLContext {
    private final SdlPlatformSharedState _state;
    private final long _window;
    private final long _context;

    SdlOpenGLContext(SdlPlatformSharedState state, long window, long context) {
        assert state != null;
        assert window != 0;
        assert context != 0;

        _state = state;
        _window = window;
        _context = context;
    }

    @Override
    public boolean bind() {
        boolean succeeded = SDL_GL_MakeCurrent(_window, _context);

        if (!succeeded)
            _state.logSdlError("SDL_GL_MakeCurrent");

        return succeeded;
    }

    @Override
    public boolean unbind() {
        boolean succeeded = SDL_GL_MakeCurrent(_window, 0);

        if (!succeeded)
            _state.logSdlError("SDL_GL_MakeCurrent");

        return succeeded;
    }

    @Override
    public long nativeHandle() {
        return _context;
    }

    @Override
    public void swapBuffers() {
        if (!SDL_GL_SwapWindow(_window))
            _state.logSdlError("SDL_GL_SwapWindow");
    }

    @Override
    public long getProcAddress(String name) {
        if (SDL_GL_GetCurrentWindow() != _window || SDL_GL_GetCurrentContext() != _context)
            if (!bind())
                return 0;

        return SDL_GL_GetProcAddress(name);
    }
}
