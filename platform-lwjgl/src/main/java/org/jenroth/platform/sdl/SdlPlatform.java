package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLInit.*;
import static org.lwjgl.sdl.SDLLog.*;
import static org.lwjgl.sdl.SDLMessageBox.SDL_ShowSimpleMessageBox;
import static org.lwjgl.sdl.SDLMouse.*;
import static org.lwjgl.sdl.SDLStdinc.SDL_free;
import static org.lwjgl.sdl.SDLTimer.SDL_GetTicks;
import static org.lwjgl.sdl.SDLVideo.*;
import static org.lwjgl.sdl.SDLVulkan.SDL_Vulkan_GetInstanceExtensions;
import static org.lwjgl.sdl.SDLVulkan.nSDL_Vulkan_CreateSurface;
import static org.lwjgl.sdl.SDLVulkan.nSDL_Vulkan_DestroySurface;
import static org.jenroth.library.logger.Logger.MM_LOG_IN;

import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDL_LogOutputFunction;
import org.lwjgl.sdl.SDL_Rect;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformGamepad;
import org.jenroth.library.platform.PlatformWindow;

public final class SdlPlatform implements Platform {
    // Never freed, SDL can log at any point, even after SDL_Quit.
    private static final SDL_LogOutputFunction _logCallback =
            SDL_LogOutputFunction.create(SdlPlatform::sdlLogCallback);

    private final SdlPlatformSharedState _state;
    private final boolean _initialized;
    private boolean _closed = false;

    public SdlPlatform() {
        _state = new SdlPlatformSharedState();

        SDL_SetLogOutputFunction(_logCallback, 0);

        _initialized = SDL_Init(SDL_INIT_VIDEO | SDL_INIT_GAMEPAD);
        if (!_initialized) {
            _state.logSdlError("SDL_Init");
            return;
        }

        _state.initializeGamepads();
    }

    @Override
    public void close() {
        if (_closed)
            return;

        _closed = true;
        _state.close(); // Asserts that all windows & event loops are closed.
        SDL_Quit(); // Safe to call even if there were errors in initialization.
    }

    @Override
    public PlatformWindow createWindow() {
        return createWindow(SDL_WINDOW_HIDDEN | SDL_WINDOW_OPENGL);
    }

    @Override
    public PlatformWindow createVulkanWindow() {
        return createWindow(SDL_WINDOW_HIDDEN | SDL_WINDOW_VULKAN);
    }

    @Override
    public List<String> vulkanInstanceExtensions() {
        if (!_initialized)
            return List.of();
        PointerBuffer exts = SDL_Vulkan_GetInstanceExtensions();
        if (exts == null)
            return List.of();
        List<String> result = new ArrayList<>(exts.remaining());
        for (int i = exts.position(); i < exts.limit(); i++)
            result.add(MemoryUtil.memUTF8(exts.get(i)));
        return result;
    }

    @Override
    public long createVulkanSurface(long nativeWindow, long vkInstanceHandle) {
        if (!_initialized)
            return 0L;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer pSurface = stack.mallocLong(1);
            if (!nSDL_Vulkan_CreateSurface(nativeWindow, vkInstanceHandle, 0L, MemoryUtil.memAddress(pSurface))) {
                _state.logSdlError("SDL_Vulkan_CreateSurface");
                return 0L;
            }
            return pSurface.get(0);
        }
    }

    @Override
    public void destroyVulkanSurface(long vkInstanceHandle, long surfaceHandle) {
        if (!_initialized)
            return;
        nSDL_Vulkan_DestroySurface(vkInstanceHandle, surfaceHandle, 0L);
    }

    private PlatformWindow createWindow(long flags) {
        if (!_initialized)
            return null;

        long window = SDL_CreateWindow("", 100, 100, flags);
        if (window == 0) {
            _state.logSdlError("SDL_CreateWindow");
            return null;
        }

        int id = SDL_GetWindowID(window);
        if (id == 0) {
            _state.logSdlError("SDL_GetWindowID");
            SDL_DestroyWindow(window);
            return null;
        }

        SdlWindow result = new SdlWindow(_state, window, id);
        _state.registerWindow(result);
        return result;
    }

    @Override
    public PlatformEventLoop createEventLoop() {
        if (!_initialized)
            return null;

        return new SdlEventLoop(_state);
    }

    @Override
    public List<PlatformGamepad> gamepads() {
        return _state.allGamepads();
    }

    @Override
    public void setCursorShown(boolean cursorShown) {
        if (!_initialized)
            return;

        if (cursorShown) {
            if (!SDL_ShowCursor())
                _state.logSdlError("SDL_ShowCursor");
        } else {
            if (!SDL_HideCursor())
                _state.logSdlError("SDL_HideCursor");
        }
    }

    @Override
    public boolean isCursorShown() {
        if (!_initialized)
            return true;

        return SDL_CursorVisible();
    }

    @Override
    public List<Recti> displayGeometries() {
        if (!_initialized)
            return List.of();

        IntBuffer displays = SDL_GetDisplays();
        if (displays == null) {
            _state.logSdlError("SDL_GetDisplays");
            return List.of();
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            List<Recti> result = new ArrayList<>();
            SDL_Rect rect = SDL_Rect.malloc(stack);
            for (int i = displays.position(); i < displays.limit(); i++) {
                if (!SDL_GetDisplayBounds(displays.get(i), rect)) {
                    _state.logSdlError("SDL_GetDisplayBounds");
                    return List.of();
                }

                result.add(new Recti(rect.x(), rect.y(), rect.w(), rect.h()));
            }
            return result;
        } finally {
            SDL_free(displays);
        }
    }

    @Override
    public void showMessageBox(String title, String message) {
        // No need to check _initialized here, SDL_ShowSimpleMessageBox works even before SDL_Init.
        if (!SDL_ShowSimpleMessageBox(0, title, message, 0))
            _state.logSdlError("SDL_ShowSimpleMessageBox");
    }

    @Override
    public long tickCount() {
        return SDL_GetTicks(); // Works without SDL_Init.
    }

    private static void sdlLogCallback(long userdata, int category, int priority, long message) {
        LogLevel level = SdlEnumTranslation.translateSdlLogLevel(priority);
        if (category == SDL_LOG_CATEGORY_ASSERT)
            level = LogLevel.LOG_CRITICAL; // SDL issues assertion failures at SDL_LOG_PRIORITY_WARN.

        MM_LOG_IN(SdlPlatformSharedState.logCategory(), level, "{}", MemoryUtil.memUTF8(message));
    }
}
