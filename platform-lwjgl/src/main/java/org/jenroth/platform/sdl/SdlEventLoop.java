package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLEvents.*;
import static org.lwjgl.sdl.SDLMouse.SDL_GetMouseState;

import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_GamepadAxisEvent;
import org.lwjgl.sdl.SDL_GamepadButtonEvent;
import org.lwjgl.sdl.SDL_GamepadDeviceEvent;
import org.lwjgl.sdl.SDL_KeyboardEvent;
import org.lwjgl.sdl.SDL_MouseButtonEvent;
import org.lwjgl.sdl.SDL_MouseMotionEvent;
import org.lwjgl.sdl.SDL_MouseWheelEvent;
import org.lwjgl.sdl.SDL_TextInputEvent;
import org.lwjgl.sdl.SDL_TouchFingerEvent;
import org.lwjgl.sdl.SDL_WindowEvent;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventHandler;
import org.jenroth.library.platform.PlatformEventLoop;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformGamepadAxisEvent;
import org.jenroth.library.platform.PlatformGamepadEvent;
import org.jenroth.library.platform.PlatformGamepadKeyEvent;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformMoveEvent;
import org.jenroth.library.platform.PlatformNativeEvent;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.library.platform.PlatformTextInputEvent;
import org.jenroth.library.platform.PlatformWheelEvent;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.utility.Flags;

public final class SdlEventLoop implements PlatformEventLoop {
    private final SdlPlatformSharedState _state;
    private boolean _quitRequested = false;
    private boolean _closed = false;

    SdlEventLoop(SdlPlatformSharedState state) {
        assert state != null;

        _state = state;
        _state.registerEventLoop();
    }

    @Override
    public void close() {
        if (_closed)
            return;

        _closed = true;
        _state.unregisterEventLoop();
    }

    @Override
    public void exec(PlatformEventHandler eventHandler) {
        assert eventHandler != null;

        _quitRequested = false;

        try (SDL_Event event = SDL_Event.calloc()) {
            while (SDL_WaitEvent(event)) {
                dispatchEvent(eventHandler, event);

                if (_quitRequested)
                    break;
            }
        }
    }

    @Override
    public void quit() {
        _quitRequested = true;
    }

    @Override
    public void processMessages(PlatformEventHandler eventHandler) {
        assert eventHandler != null;

        try (SDL_Event event = SDL_Event.calloc()) {
            while (SDL_PollEvent(event))
                dispatchEvent(eventHandler, event);
        }
    }

    @Override
    public void waitForMessages() {
        if (!SDL_WaitEvent(null))
            _state.logSdlError("SDL_WaitEvent");
    }

    private void dispatchEvent(PlatformEventHandler eventHandler, SDL_Event event) {
        dispatchNativeEvent(eventHandler, event);

        switch (event.type()) {
            case SDL_EVENT_QUIT -> dispatchQuitEvent(eventHandler);
            case SDL_EVENT_KEY_UP, SDL_EVENT_KEY_DOWN -> dispatchKeyEvent(eventHandler, event.key());
            case SDL_EVENT_MOUSE_MOTION -> dispatchMouseMoveEvent(eventHandler, event.motion());
            case SDL_EVENT_MOUSE_BUTTON_UP, SDL_EVENT_MOUSE_BUTTON_DOWN ->
                    dispatchMouseButtonEvent(eventHandler, event.button());
            case SDL_EVENT_MOUSE_WHEEL -> dispatchMouseWheelEvent(eventHandler, event.wheel());
            case SDL_EVENT_FINGER_UP, SDL_EVENT_FINGER_DOWN, SDL_EVENT_FINGER_MOTION ->
                    dispatchTouchFingerEvent(eventHandler, event.tfinger());
            case SDL_EVENT_WINDOW_FOCUS_GAINED, SDL_EVENT_WINDOW_FOCUS_LOST, SDL_EVENT_WINDOW_CLOSE_REQUESTED,
                    SDL_EVENT_WINDOW_MOVED, SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED ->
                    dispatchWindowEvent(eventHandler, event.window());
            case SDL_EVENT_GAMEPAD_ADDED -> dispatchGamepadConnectedEvent(eventHandler, event.gdevice());
            case SDL_EVENT_GAMEPAD_REMOVED -> dispatchGamepadDisconnectedEvent(eventHandler, event.gdevice());
            case SDL_EVENT_GAMEPAD_BUTTON_DOWN, SDL_EVENT_GAMEPAD_BUTTON_UP ->
                    dispatchGamepadButtonEvent(eventHandler, event.gbutton());
            case SDL_EVENT_GAMEPAD_AXIS_MOTION -> dispatchGamepadAxisEvent(eventHandler, event.gaxis());
            case SDL_EVENT_TEXT_INPUT -> dispatchTextInputEvent(eventHandler, event.text());
            default -> {}
        }
    }

    private void dispatchEvent(PlatformEventHandler eventHandler, PlatformEvent event) {
        assert event.type.compareTo(PlatformEventType.EVENT_FIRST) >= 0
                && event.type.compareTo(PlatformEventType.EVENT_LAST) <= 0;

        eventHandler.event(event);
    }

    private void dispatchNativeEvent(PlatformEventHandler eventHandler, SDL_Event event) {
        PlatformNativeEvent e = new PlatformNativeEvent();
        e.type = PlatformEventType.EVENT_NATIVE;
        e.nativeEvent = event.address();

        dispatchEvent(eventHandler, e);
    }

    private void dispatchQuitEvent(PlatformEventHandler eventHandler) {
        // We don't notify the app of a "termination event", but close all windows instead.

        // Saving the ids and not the windows is intentional as literally anything could happen inside the event
        // handlers.
        for (int id : _state.allWindowIds()) {
            if (!_state.hasWindow(id))
                continue;

            PlatformWindowEvent e = new PlatformWindowEvent();
            e.type = PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST;
            e.window = _state.window(id);
            dispatchEvent(eventHandler, e);
        }
    }

    private void dispatchKeyEvent(PlatformEventHandler eventHandler, SDL_KeyboardEvent event) {
        if (event.windowID() == 0)
            return; // This happens.

        PlatformKeyEvent e = new PlatformKeyEvent();
        e.window = _state.window(event.windowID());
        e.type = event.type() == SDL_EVENT_KEY_UP
                ? PlatformEventType.EVENT_KEY_RELEASE
                : PlatformEventType.EVENT_KEY_PRESS;
        e.isAutoRepeat = event.repeat();
        e.mods = SdlEnumTranslation.translateSdlMods(event.mod() & 0xFFFF);

        // Translating the keycode works for a Russian keyboard layout because SDL_HINT_KEYCODE_OPTIONS includes
        // latin_letters by default.
        e.key = SdlEnumTranslation.translateSdlKey(event.key());

        if (e.key != PlatformKey.KEY_NONE)
            dispatchEvent(eventHandler, e);
    }

    private void dispatchMouseMoveEvent(PlatformEventHandler eventHandler, SDL_MouseMotionEvent event) {
        if (event.windowID() == 0)
            return; // This happens.

        PlatformMouseEvent e = new PlatformMouseEvent();
        e.type = PlatformEventType.EVENT_MOUSE_MOVE;
        e.window = _state.window(event.windowID());
        e.button = PlatformMouseButton.BUTTON_NONE;
        e.buttons = SdlEnumTranslation.translateSdlMouseButtons(event.state());
        e.isDoubleClick = false;
        // TODO(pskelton): mouse events are floats in SDL3
        e.pos = new Vec2i((int) event.x(), (int) event.y());
        e.rel = new Vec2i((int) event.xrel(), (int) event.yrel());
        dispatchEvent(eventHandler, e);
    }

    private void dispatchMouseButtonEvent(PlatformEventHandler eventHandler, SDL_MouseButtonEvent event) {
        if (event.windowID() == 0)
            return; // This happens.

        PlatformMouseEvent e = new PlatformMouseEvent();
        e.type = event.type() == SDL_EVENT_MOUSE_BUTTON_UP
                ? PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE
                : PlatformEventType.EVENT_MOUSE_BUTTON_PRESS;
        e.window = _state.window(event.windowID());
        e.button = SdlEnumTranslation.translateSdlMouseButton(event.button() & 0xFF);
        e.buttons = SdlEnumTranslation.translateSdlMouseButtons(SDL_GetMouseState(null, null));
        e.pos = new Vec2i((int) event.x(), (int) event.y());

        if (event.type() == SDL_EVENT_MOUSE_BUTTON_UP) {
            e.isDoubleClick = false;
        } else {
            // The number of clicks reported by SDL starts at 1, and by clicking repeatedly you can get it literally to
            // 100s. Every 2nd click is treated as a double click.
            int clicks = event.clicks() & 0xFF;
            assert clicks > 0;
            e.isDoubleClick = clicks % 2 == 0;
        }

        if (e.button != PlatformMouseButton.BUTTON_NONE)
            dispatchEvent(eventHandler, e);
    }

    private void dispatchMouseWheelEvent(PlatformEventHandler eventHandler, SDL_MouseWheelEvent event) {
        if (event.windowID() == 0)
            return; // This happens.

        PlatformWheelEvent e = new PlatformWheelEvent();
        e.type = PlatformEventType.EVENT_MOUSE_WHEEL;
        e.window = _state.window(event.windowID());
        // SDL inverts y for us when the direction is SDL_MOUSEWHEEL_FLIPPED, so there's no need to check for it.
        e.angleDelta = new Vec2i((int) event.x(), (int) event.y());
        dispatchEvent(eventHandler, e);
    }

    private void dispatchTouchFingerEvent(PlatformEventHandler eventHandler, SDL_TouchFingerEvent event) {
        if (event.windowID() == 0)
            return; // This happens.

        PlatformMouseEvent e = new PlatformMouseEvent();
        switch (event.type()) {
            case SDL_EVENT_FINGER_DOWN -> {
                e.type = PlatformEventType.EVENT_MOUSE_BUTTON_PRESS;
                e.button = PlatformMouseButton.BUTTON_LEFT;
                // Not calling SDL_GetMouseState here because if we want buttons to sync up properly then we'd also
                // need to get touch state from inside the mouse event.
                e.buttons = Flags.of(PlatformMouseButton.BUTTON_LEFT);
            }
            case SDL_EVENT_FINGER_UP -> {
                e.type = PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE;
                e.button = PlatformMouseButton.BUTTON_LEFT;
            }
            case SDL_EVENT_FINGER_MOTION -> e.type = PlatformEventType.EVENT_MOUSE_MOVE;
            default -> {
                return;
            }
        }
        PlatformWindow window = _state.window(event.windowID());
        Sizei size = window.size();
        e.window = window;
        e.pos = new Vec2i((int) (event.x() * size.w()), (int) (event.y() * size.h()));

        dispatchEvent(eventHandler, e);
    }

    private void dispatchWindowEvent(PlatformEventHandler eventHandler, SDL_WindowEvent event) {
        if (event.windowID() == 0)
            return; // Shouldn't really happen, but we check just in case.

        PlatformEventType type;
        switch (event.type()) {
            case SDL_EVENT_WINDOW_FOCUS_GAINED -> type = PlatformEventType.EVENT_WINDOW_ACTIVATE;
            case SDL_EVENT_WINDOW_FOCUS_LOST -> type = PlatformEventType.EVENT_WINDOW_DEACTIVATE;
            case SDL_EVENT_WINDOW_CLOSE_REQUESTED -> type = PlatformEventType.EVENT_WINDOW_CLOSE_REQUEST;
            case SDL_EVENT_WINDOW_MOVED -> {
                dispatchWindowMoveEvent(eventHandler, event);
                return;
            }
            // SDL reports window resizes with two events. SDL_EVENT_WINDOW_RESIZED is only fired for resizes triggered
            // by the user or the window manager. SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED is fired every time the window
            // size changes, including with a call to SDL_SetWindowSize. We need the latter.
            case SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED -> {
                dispatchWindowResizeEvent(eventHandler, event);
                return;
            }
            default -> {
                return;
            }
        }

        PlatformWindowEvent e = new PlatformWindowEvent();
        e.type = type;
        e.window = _state.window(event.windowID());
        dispatchEvent(eventHandler, e);
    }

    private void dispatchWindowMoveEvent(PlatformEventHandler eventHandler, SDL_WindowEvent event) {
        PlatformMoveEvent e = new PlatformMoveEvent();
        e.type = PlatformEventType.EVENT_WINDOW_MOVE;
        e.window = _state.window(event.windowID());
        e.pos = new Vec2i(event.data1(), event.data2());
        dispatchEvent(eventHandler, e);
    }

    private void dispatchWindowResizeEvent(PlatformEventHandler eventHandler, SDL_WindowEvent event) {
        PlatformResizeEvent e = new PlatformResizeEvent();
        e.type = PlatformEventType.EVENT_WINDOW_RESIZE;
        e.window = _state.window(event.windowID());
        e.size = new Sizei(event.data1(), event.data2());
        dispatchEvent(eventHandler, e);
    }

    private void dispatchGamepadConnectedEvent(PlatformEventHandler eventHandler, SDL_GamepadDeviceEvent event) {
        PlatformGamepadEvent e = new PlatformGamepadEvent();
        e.type = PlatformEventType.EVENT_GAMEPAD_CONNECTED;
        e.gamepad = _state.initializeGamepad(event.which());
        if (e.gamepad == null)
            return;

        dispatchEvent(eventHandler, e);
    }

    private void dispatchGamepadDisconnectedEvent(PlatformEventHandler eventHandler, SDL_GamepadDeviceEvent event) {
        PlatformGamepadEvent e = new PlatformGamepadEvent();
        e.type = PlatformEventType.EVENT_GAMEPAD_DISCONNECTED;
        e.gamepad = _state.gamepad(event.which());
        if (e.gamepad == null)
            return;

        try {
            dispatchEvent(eventHandler, e);
        } finally {
            _state.deinitializeGamepad(event.which());
        }
    }

    private void dispatchGamepadButtonEvent(PlatformEventHandler eventHandler, SDL_GamepadButtonEvent event) {
        PlatformGamepadKeyEvent e = new PlatformGamepadKeyEvent();
        e.gamepad = _state.gamepad(event.which());
        e.type = event.type() == SDL_EVENT_GAMEPAD_BUTTON_UP
                ? PlatformEventType.EVENT_GAMEPAD_KEY_RELEASE
                : PlatformEventType.EVENT_GAMEPAD_KEY_PRESS;
        e.key = SdlEnumTranslation.translateSdlGamepadButton(event.button());

        if (e.gamepad == null || e.key == PlatformKey.KEY_NONE)
            return;

        dispatchEvent(eventHandler, e);
    }

    private void dispatchGamepadAxisEvent(PlatformEventHandler eventHandler, SDL_GamepadAxisEvent event) {
        PlatformGamepadAxisEvent e = new PlatformGamepadAxisEvent();
        e.gamepad = _state.gamepad(event.which());
        e.type = PlatformEventType.EVENT_GAMEPAD_AXIS;
        e.axis = SdlEnumTranslation.translateSdlGamepadAxis(event.axis());
        e.value = Math.clamp(event.value() / 31767.0f, -1.0f, 1.0f);

        if (e.gamepad == null || e.axis == PlatformKey.KEY_NONE)
            return;

        dispatchEvent(eventHandler, e);
    }

    private void dispatchTextInputEvent(PlatformEventHandler eventHandler, SDL_TextInputEvent event) {
        PlatformTextInputEvent e = new PlatformTextInputEvent();
        e.type = PlatformEventType.EVENT_TEXT_INPUT;
        e.window = _state.window(event.windowID());
        String text = event.textString();
        e.text = text != null ? text : "";

        dispatchEvent(eventHandler, e);
    }
}
