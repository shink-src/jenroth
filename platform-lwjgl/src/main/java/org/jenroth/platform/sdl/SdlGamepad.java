package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLGamepad.*;

import org.jenroth.library.platform.PlatformGamepad;

public final class SdlGamepad implements PlatformGamepad {
    private long _gamepad;

    SdlGamepad(long gamepad) {
        assert gamepad != 0;
        _gamepad = gamepad;
    }

    void close() {
        SDL_CloseGamepad(_gamepad);
        _gamepad = 0;
    }

    @Override
    public String model() {
        String model = SDL_GetGamepadName(_gamepad);
        return model != null ? model : "";
    }

    @Override
    public String serial() {
        String serial = SDL_GetGamepadSerial(_gamepad);
        return serial != null ? serial : "";
    }
}
