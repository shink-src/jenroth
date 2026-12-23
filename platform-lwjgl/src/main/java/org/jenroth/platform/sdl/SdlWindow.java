package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLHints.*;
import static org.lwjgl.sdl.SDLKeyboard.*;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLPixels.SDL_PIXELFORMAT_RGBA8888;
import static org.lwjgl.sdl.SDLSurface.*;
import static org.lwjgl.sdl.SDLVideo.*;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.jenroth.library.geometry.Marginsi;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformVSyncMode;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.library.platform.PlatformWindowOrientation;
import org.jenroth.utility.Flags;

public final class SdlWindow implements PlatformWindow {
    private final SdlPlatformSharedState state;
    private long window;
    private final int id;

    SdlWindow(SdlPlatformSharedState state, long window, int id) {
        assert state != null;
        assert window != 0;
        assert id != 0;

        this.state = state;
        this.window = window;
        this.id = id;
    }

    @Override
    public void close() {
        if (window == 0)
            return;

        state.unregisterWindow(this);
        SDL_DestroyWindow(window);
        window = 0;
    }

    int id() {
        return id;
    }

    @Override
    public void setTitle(String title) {
        if (!SDL_SetWindowTitle(window, title))
            state.logSdlError("SDL_SetWindowTitle");
    }

    @Override
    public String title() {
        return SDL_GetWindowTitle(window);
    }

    @Override
    public void setIcon(RgbaImage image) {
        ByteBuffer pixels = MemoryUtil.memAlloc(image.pixels().length * 4);
        try {
            pixels.asIntBuffer().put(image.pixels());

            // TODO(captainurist): this packed format reverses the channels on little-endian, should be RGBA32.
            SDL_Surface icon = SDL_CreateSurfaceFrom(image.width(), image.height(), SDL_PIXELFORMAT_RGBA8888, pixels,
                    image.width() * 4);
            if (icon == null) {
                state.logSdlError("SDL_CreateSurfaceFrom");
                return;
            }

            if (!SDL_SetWindowIcon(window, icon))
                state.logSdlError("SDL_SetWindowIcon");
            SDL_DestroySurface(icon);
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }

    @Override
    public void resize(Sizei size) {
        if (!SDL_SetWindowSize(window, size.w(), size.h()))
            state.logSdlError("SDL_SetWindowSize");
    }

    @Override
    public Sizei size() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            if (!SDL_GetWindowSize(window, w, h)) {
                state.logSdlError("SDL_GetWindowSize");
                return new Sizei();
            }
            return new Sizei(w.get(0), h.get(0));
        }
    }

    @Override
    public void setPosition(Vec2i pos) {
        if (!SDL_SetWindowPosition(window, pos.x(), pos.y()))
            state.logSdlError("SDL_SetWindowPosition");
    }

    @Override
    public Vec2i position() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x = stack.mallocInt(1);
            IntBuffer y = stack.mallocInt(1);
            if (!SDL_GetWindowPosition(window, x, y)) {
                state.logSdlError("SDL_GetWindowPosition");
                return new Vec2i();
            }
            return new Vec2i(x.get(0), y.get(0));
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (visible) {
            if (!SDL_ShowWindow(window))
                state.logSdlError("SDL_ShowWindow");
        } else {
            if (!SDL_HideWindow(window))
                state.logSdlError("SDL_HideWindow");
        }
    }

    @Override
    public boolean isVisible() {
        return (SDL_GetWindowFlags(window) & SDL_WINDOW_HIDDEN) == 0;
    }

    @Override
    public void setResizable(boolean resizable) {
        if (!SDL_SetWindowResizable(window, resizable))
            state.logSdlError("SDL_SetWindowResizable");
    }

    @Override
    public boolean isResizable() {
        return (SDL_GetWindowFlags(window) & SDL_WINDOW_RESIZABLE) != 0;
    }

    @Override
    public void setWindowMode(PlatformWindowMode mode) {
        boolean fullscreen = mode == PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS;
        if (!fullscreen) {
            if (!SDL_SetWindowFullscreen(window, false))
                state.logSdlError("SDL_SetWindowFullscreen");
            if (!SDL_SetWindowBordered(window, mode == PlatformWindowMode.WINDOW_MODE_WINDOWED))
                state.logSdlError("SDL_SetWindowBordered");
        } else {
            if (!SDL_SetWindowBordered(window, false))
                state.logSdlError("SDL_SetWindowBordered");
            if (!SDL_SetWindowFullscreen(window, true))
                state.logSdlError("SDL_SetWindowFullscreen");
        }
        if (isVisible())
            SDL_SyncWindow(window);
    }

    @Override
    public PlatformWindowMode windowMode() {
        long flags = SDL_GetWindowFlags(window);
        if ((flags & SDL_WINDOW_FULLSCREEN) != 0)
            return PlatformWindowMode.WINDOW_MODE_FULLSCREEN_BORDERLESS;
        if ((flags & SDL_WINDOW_BORDERLESS) != 0)
            return PlatformWindowMode.WINDOW_MODE_BORDERLESS;
        return PlatformWindowMode.WINDOW_MODE_WINDOWED;
    }

    @Override
    public void setOrientations(Flags<PlatformWindowOrientation> orientations) {
        StringBuilder hints = new StringBuilder();

        if (orientations.has(PlatformWindowOrientation.LANDSCAPE_LEFT))
            hints.append("LandscapeLeft ");
        if (orientations.has(PlatformWindowOrientation.LANDSCAPE_RIGHT))
            hints.append("LandscapeRight ");
        if (orientations.has(PlatformWindowOrientation.PORTRAIT_UP))
            hints.append("Portrait ");
        if (orientations.has(PlatformWindowOrientation.PORTRAIT_DOWN))
            hints.append("PortraitUpsideDown ");

        if (!SDL_SetHintWithPriority(SDL_HINT_ORIENTATIONS, hints, SDL_HINT_OVERRIDE))
            state.logSdlError("SDL_SetHintWithPriority");
    }

    @Override
    public Flags<PlatformWindowOrientation> orientations() {
        Flags<PlatformWindowOrientation> orientations = Flags.none();

        // TODO(captainurist): these query hints named after the orientations, not SDL_HINT_ORIENTATIONS.
        if (SDL_GetHint("LandscapeLeft") != null)
            orientations = orientations.with(PlatformWindowOrientation.LANDSCAPE_LEFT);
        if (SDL_GetHint("LandscapeRight") != null)
            orientations = orientations.with(PlatformWindowOrientation.LANDSCAPE_RIGHT);
        if (SDL_GetHint("Portrait") != null)
            orientations = orientations.with(PlatformWindowOrientation.PORTRAIT_UP);
        if (SDL_GetHint("PortraitUpsideDown") != null)
            orientations = orientations.with(PlatformWindowOrientation.PORTRAIT_DOWN);

        return orientations;
    }

    @Override
    public void setGrabsMouse(boolean grabsMouse) {
        if (!SDL_SetWindowMouseGrab(window, grabsMouse))
            state.logSdlError("SDL_SetWindowMouseGrab");
    }

    @Override
    public boolean grabsMouse() {
        return SDL_GetWindowMouseGrab(window);
    }

    @Override
    public void setMouseRelative(boolean mouseRelative) {
        SDL_SetWindowRelativeMouseMode(window, mouseRelative);
    }

    @Override
    public boolean isMouseRelative() {
        return SDL_GetWindowRelativeMouseMode(window);
    }

    @Override
    public Marginsi frameMargins() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer top = stack.mallocInt(1);
            IntBuffer left = stack.mallocInt(1);
            IntBuffer bottom = stack.mallocInt(1);
            IntBuffer right = stack.mallocInt(1);
            if (!SDL_GetWindowBordersSize(window, top, left, bottom, right)) {
                state.logSdlError("SDL_GetWindowBordersSize");
                return new Marginsi();
            }
            return new Marginsi(left.get(0), top.get(0), right.get(0), bottom.get(0));
        }
    }

    @Override
    public long nativeHandle() {
        return window;
    }

    @Override
    public void activate() {
        if (!SDL_RaiseWindow(window))
            state.logSdlError("SDL_RaiseWindow");
    }

    @Override
    public void warpMouse(Vec2i position) {
        SDL_WarpMouseInWindow(window, position.x(), position.y());
    }

    @Override
    public void setTextInputEnabled(boolean enabled) {
        if (SDL_TextInputActive(window) == enabled)
            return;

        if (enabled) {
            if (!SDL_StartTextInput(window))
                state.logSdlError("SDL_StartTextInput");
        } else if (!SDL_StopTextInput(window)) {
            state.logSdlError("SDL_StopTextInput");
        }
    }

    @Override
    public PlatformOpenGLContext createOpenGLContext(PlatformOpenGLOptions options) {
        if (options.versionMajor != -1)
            SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, options.versionMajor);

        if (options.versionMinor != -1)
            SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, options.versionMinor);

        if (options.depthBits != -1)
            SDL_GL_SetAttribute(SDL_GL_DEPTH_SIZE, options.depthBits);

        if (options.stencilBits != -1)
            SDL_GL_SetAttribute(SDL_GL_STENCIL_SIZE, options.stencilBits);

        SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK,
                SdlEnumTranslation.translatePlatformOpenGLProfile(options.profile));
        SDL_GL_SetAttribute(SDL_GL_DOUBLEBUFFER, options.doubleBuffered ? 1 : 0);

        long ctx = SDL_GL_CreateContext(window);
        if (ctx == 0) {
            state.logSdlError("SDL_GL_CreateContext");
            return null;
        }

        int vsyncValue = SdlEnumTranslation.translatePlatformVSyncMode(options.vsyncMode);

        boolean success = SDL_GL_SetSwapInterval(vsyncValue);
        if (!success && options.vsyncMode == PlatformVSyncMode.GL_VSYNC_ADAPTIVE) // Retry with normal vsync.
            success = SDL_GL_SetSwapInterval(
                    SdlEnumTranslation.translatePlatformVSyncMode(PlatformVSyncMode.GL_VSYNC_NORMAL));

        if (!success)
            state.logSdlError("SDL_GL_SetSwapInterval"); // Not critical, the context is still returned.

        return new SdlOpenGLContext(state, window, ctx);
    }
}
