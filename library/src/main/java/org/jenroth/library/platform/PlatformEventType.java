package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

public enum PlatformEventType implements IntEnum {
    EVENT_INVALID(-1),

    /** Key pressed, sent as {@link PlatformKeyEvent}. */
    EVENT_KEY_PRESS(0),

    /** Key released, sent as {@link PlatformKeyEvent}. */
    EVENT_KEY_RELEASE(1),

    /** Mouse button pressed, sent as {@link PlatformMouseEvent}. */
    EVENT_MOUSE_BUTTON_PRESS(2),

    /** Mouse button released, sent as {@link PlatformMouseEvent}. */
    EVENT_MOUSE_BUTTON_RELEASE(3),

    /** Mouse pointer moved, sent as {@link PlatformMouseEvent}. */
    EVENT_MOUSE_MOVE(4),

    /** Mouse wheel rotated, sent as {@link PlatformWheelEvent}. */
    EVENT_MOUSE_WHEEL(5),

    /** Window moved, sent as {@link PlatformMoveEvent}. */
    EVENT_WINDOW_MOVE(6),

    /** Window resized, sent as {@link PlatformResizeEvent}. */
    EVENT_WINDOW_RESIZE(7),

    /** Window activated (gained focus), sent as {@link PlatformWindowEvent}. */
    EVENT_WINDOW_ACTIVATE(8),

    /** Window deactivated (lost focus), sent as {@link PlatformWindowEvent}. */
    EVENT_WINDOW_DEACTIVATE(9),

    /** Window close was requested (e.g. by pressing the window close button), sent as {@link PlatformWindowEvent}. */
    EVENT_WINDOW_CLOSE_REQUEST(10),

    /** Gamepad was added to the system, sent as {@link PlatformGamepadEvent}. */
    EVENT_GAMEPAD_CONNECTED(11),

    /** Gamepad was removed from the system, sent as {@link PlatformGamepadEvent}. */
    EVENT_GAMEPAD_DISCONNECTED(12),

    /** Gamepad key pressed, sent as {@link PlatformGamepadKeyEvent}. */
    EVENT_GAMEPAD_KEY_PRESS(13),

    /** Gamepad key released, sent as {@link PlatformGamepadKeyEvent}. */
    EVENT_GAMEPAD_KEY_RELEASE(14),

    /** Gamepad axis event, sent as {@link PlatformGamepadAxisEvent}. */
    EVENT_GAMEPAD_AXIS(15),

    /** Text input event, sent as {@link PlatformTextInputEvent}. */
    EVENT_TEXT_INPUT(16),

    /** Native event, sent as {@link PlatformNativeEvent}. */
    EVENT_NATIVE(17),

    /**
     * Frame boundary in an event trace, sent as {@code PaintEvent} from core. Platforms never send it, so it lies
     * outside of {@code [EVENT_FIRST, EVENT_LAST]}.
     */
    EVENT_PAINT(18);

    public static final PlatformEventType EVENT_FIRST = EVENT_KEY_PRESS;
    public static final PlatformEventType EVENT_LAST = EVENT_NATIVE;

    private final int value;

    PlatformEventType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformEventType of(int value) {
        return IntEnum.of(PlatformEventType.class, value);
    }
}
