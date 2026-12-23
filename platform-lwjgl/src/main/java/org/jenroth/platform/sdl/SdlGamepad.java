package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLGamepad.*;

import org.jenroth.library.platform.PlatformGamepad;

public final class SdlGamepad implements PlatformGamepad {
    private long gamepad;

    SdlGamepad(long gamepad) {
        assert gamepad != 0;
        this.gamepad = gamepad;
    }

    void close() {
        SDL_CloseGamepad(gamepad);
        gamepad = 0;
    }

    @Override
    public String model() {
        String model = SDL_GetGamepadName(gamepad);
        return model != null ? model : "";
    }

    @Override
    public String serial() {
        String serial = SDL_GetGamepadSerial(gamepad);
        return serial != null ? serial : "";
    }
}
