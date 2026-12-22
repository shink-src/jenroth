package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLError.SDL_GetError;
import static org.lwjgl.sdl.SDLGamepad.*;
import static org.lwjgl.sdl.SDLJoystick.*;
import static org.lwjgl.sdl.SDLStdinc.SDL_free;
import static org.jenroth.library.logger.Logger.MM_ERROR_IN;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.logger.LogCategory;
import org.jenroth.library.platform.PlatformGamepad;

/**
 * State shared between the handles created by one {@link SdlPlatform}.
 */
final class SdlPlatformSharedState {
    private static final LogCategory _logCategory = new LogCategory("sdl", new SdlLogSource());

    private final Map<Integer, SdlWindow> _windowById = new LinkedHashMap<>();
    private final Map<Integer, SdlGamepad> _gamepadById = new LinkedHashMap<>();
    private int _eventLoopCount = 0;

    static LogCategory logCategory() {
        return _logCategory;
    }

    void close() {
        assert _windowById.isEmpty(); // Platform should be closed after all windows.
        assert _eventLoopCount == 0; // And all event loops!

        _gamepadById.values().forEach(SdlGamepad::close);
        _gamepadById.clear();
    }

    void logSdlError(String sdlFunctionName) {
        String errorMessage = SDL_GetError();
        if (errorMessage == null || errorMessage.isEmpty())
            errorMessage = "No error";
        MM_ERROR_IN(_logCategory, "SDL error in {}: {}", sdlFunctionName, errorMessage);
    }

    void registerWindow(SdlWindow window) {
        assert !_windowById.containsKey(window.id());
        _windowById.put(window.id(), window);
    }

    void unregisterWindow(SdlWindow window) {
        assert _windowById.containsKey(window.id());
        _windowById.remove(window.id());
    }

    List<Integer> allWindowIds() {
        return new ArrayList<>(_windowById.keySet());
    }

    SdlWindow window(int id) {
        assert _windowById.containsKey(id);
        return _windowById.get(id);
    }

    boolean hasWindow(int id) {
        return _windowById.containsKey(id);
    }

    void registerEventLoop() {
        _eventLoopCount++;
    }

    void unregisterEventLoop() {
        _eventLoopCount--;
    }

    void initializeGamepads() {
        IntBuffer joysticks = SDL_GetJoysticks();
        if (joysticks == null) {
            logSdlError("SDL_GetJoysticks");
            return;
        }

        try {
            for (int i = joysticks.position(); i < joysticks.limit(); i++)
                if (SDL_IsGamepad(joysticks.get(i)))
                    initializeGamepad(joysticks.get(i));
        } finally {
            SDL_free(joysticks);
        }
    }

    SdlGamepad initializeGamepad(int gamepadId) {
        assert SDL_IsGamepad(gamepadId);

        long gamepad = SDL_OpenGamepad(gamepadId);
        if (gamepad == 0) {
            logSdlError("SDL_GameControllerOpen");
            return null;
        }

        long joystick = SDL_GetGamepadJoystick(gamepad);
        if (joystick == 0) {
            logSdlError("SDL_GameControllerGetJoystick");
            SDL_CloseGamepad(gamepad);
            return null;
        }

        int id = SDL_GetJoystickID(joystick);
        if (id == 0) {
            logSdlError("SDL_JoystickInstanceID");
            SDL_CloseGamepad(gamepad);
            return null;
        }

        // TODO(captainurist): The same id can be added twice, this happens with @pskelton's xbox controller. Figure
        // out why it happens and either fix the bug in our logic, or add a comment here describing what's happening.
        SdlGamepad existing = _gamepadById.get(id);
        if (existing != null) {
            SDL_CloseGamepad(gamepad); // SDL refcounts opens of the same gamepad.
            return existing;
        }

        SdlGamepad result = new SdlGamepad(gamepad);
        _gamepadById.put(id, result);
        return result;
    }

    void deinitializeGamepad(int id) {
        assert _gamepadById.containsKey(id);

        _gamepadById.remove(id).close();
    }

    List<PlatformGamepad> allGamepads() {
        return new ArrayList<>(_gamepadById.values());
    }

    SdlGamepad gamepad(int id) {
        return _gamepadById.get(id);
    }
}
