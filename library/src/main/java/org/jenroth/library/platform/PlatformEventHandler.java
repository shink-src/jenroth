package org.jenroth.library.platform;

/**
 * Event handler interface, to be implemented in user code.
 *
 * @see PlatformEventLoop
 */
public class PlatformEventHandler {
    public void event(PlatformEvent event) {
        switch (event.type) {
            case EVENT_KEY_PRESS -> keyPressEvent((PlatformKeyEvent) event);
            case EVENT_KEY_RELEASE -> keyReleaseEvent((PlatformKeyEvent) event);
            case EVENT_MOUSE_MOVE -> mouseMoveEvent((PlatformMouseEvent) event);
            case EVENT_MOUSE_BUTTON_PRESS -> mousePressEvent((PlatformMouseEvent) event);
            case EVENT_MOUSE_BUTTON_RELEASE -> mouseReleaseEvent((PlatformMouseEvent) event);
            case EVENT_MOUSE_WHEEL -> wheelEvent((PlatformWheelEvent) event);
            case EVENT_WINDOW_MOVE -> moveEvent((PlatformMoveEvent) event);
            case EVENT_WINDOW_RESIZE -> resizeEvent((PlatformResizeEvent) event);
            case EVENT_WINDOW_ACTIVATE, EVENT_WINDOW_DEACTIVATE -> activationEvent((PlatformWindowEvent) event);
            case EVENT_WINDOW_CLOSE_REQUEST -> closeEvent((PlatformWindowEvent) event);
            case EVENT_GAMEPAD_CONNECTED, EVENT_GAMEPAD_DISCONNECTED ->
                    gamepadConnectionEvent((PlatformGamepadEvent) event);
            case EVENT_GAMEPAD_KEY_PRESS -> gamepadKeyPressEvent((PlatformGamepadKeyEvent) event);
            case EVENT_GAMEPAD_KEY_RELEASE -> gamepadKeyReleaseEvent((PlatformGamepadKeyEvent) event);
            case EVENT_GAMEPAD_AXIS -> gamepadAxisEvent((PlatformGamepadAxisEvent) event);
            case EVENT_NATIVE -> nativeEvent((PlatformNativeEvent) event);
            case EVENT_TEXT_INPUT -> textInputEvent((PlatformTextInputEvent) event);
            case EVENT_INVALID, EVENT_PAINT -> {}
        }
    }

    protected void keyPressEvent(PlatformKeyEvent event) {}

    protected void keyReleaseEvent(PlatformKeyEvent event) {}

    protected void mouseMoveEvent(PlatformMouseEvent event) {}

    protected void mousePressEvent(PlatformMouseEvent event) {}

    protected void mouseReleaseEvent(PlatformMouseEvent event) {}

    protected void wheelEvent(PlatformWheelEvent event) {}

    protected void moveEvent(PlatformMoveEvent event) {}

    protected void resizeEvent(PlatformResizeEvent event) {}

    protected void activationEvent(PlatformWindowEvent event) {}

    protected void closeEvent(PlatformWindowEvent event) {}

    protected void gamepadConnectionEvent(PlatformGamepadEvent event) {}

    protected void gamepadKeyPressEvent(PlatformGamepadKeyEvent event) {}

    protected void gamepadKeyReleaseEvent(PlatformGamepadKeyEvent event) {}

    protected void gamepadAxisEvent(PlatformGamepadAxisEvent event) {}

    protected void nativeEvent(PlatformNativeEvent event) {}

    protected void textInputEvent(PlatformTextInputEvent event) {}
}
