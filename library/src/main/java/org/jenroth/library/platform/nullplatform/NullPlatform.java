package org.jenroth.library.platform.nullplatform;

import java.util.List;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformGamepad;
import org.jenroth.library.platform.PlatformWindow;

public class NullPlatform implements Platform {
    private final NullPlatformSharedState _state;

    public NullPlatform(NullPlatformOptions options) {
        _state = new NullPlatformSharedState(options);
    }

    @Override
    public PlatformWindow createWindow() {
        return new NullWindow(_state);
    }

    @Override
    public PlatformEventLoop createEventLoop() {
        return new NullEventLoop(_state);
    }

    @Override
    public List<PlatformGamepad> gamepads() {
        return List.of(); // No gamepad support in null platform.
    }

    @Override
    public void setCursorShown(boolean cursorShown) {
        _state.cursorShown = cursorShown;
    }

    @Override
    public boolean isCursorShown() {
        return _state.cursorShown;
    }

    @Override
    public List<Recti> displayGeometries() {
        return List.copyOf(_state.options.displayGeometries);
    }

    @Override
    public void showMessageBox(String title, String message) {
        // No GUI in null platform.
    }

    @Override
    public long tickCount() {
        return 0; // Time's not flowing in null platform.
    }
}
