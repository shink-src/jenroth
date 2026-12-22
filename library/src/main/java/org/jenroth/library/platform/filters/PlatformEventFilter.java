package org.jenroth.library.platform.filters;

import java.util.List;

import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformGamepadAxisEvent;
import org.jenroth.library.platform.PlatformGamepadEvent;
import org.jenroth.library.platform.PlatformGamepadKeyEvent;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformMoveEvent;
import org.jenroth.library.platform.PlatformNativeEvent;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.library.platform.PlatformTextInputEvent;
import org.jenroth.library.platform.PlatformWheelEvent;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.utility.Segment;

/**
 * A filter in the event handling chain of a {@link FilteringEventHandler}. Each handler method returns whether the
 * event was consumed, and consumed events aren't passed any further.
 */
public interface PlatformEventFilter {
    /**
     * @return                              Types of the events this filter is installed for, all of them by default
     *                                      (C++ {@code EVENTS_ALL}). Must not change while the filter is installed.
     */
    default List<PlatformEventType> eventTypes() {
        return Segment.of(PlatformEventType.EVENT_FIRST, PlatformEventType.EVENT_LAST).stream().toList();
    }

    default boolean event(PlatformEvent event) {
        return switch (event.type) {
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
            case EVENT_INVALID, EVENT_PAINT -> false;
        };
    }

    default boolean keyPressEvent(PlatformKeyEvent event) {
        return false;
    }

    default boolean keyReleaseEvent(PlatformKeyEvent event) {
        return false;
    }

    default boolean mouseMoveEvent(PlatformMouseEvent event) {
        return false;
    }

    default boolean mousePressEvent(PlatformMouseEvent event) {
        return false;
    }

    default boolean mouseReleaseEvent(PlatformMouseEvent event) {
        return false;
    }

    default boolean wheelEvent(PlatformWheelEvent event) {
        return false;
    }

    default boolean moveEvent(PlatformMoveEvent event) {
        return false;
    }

    default boolean resizeEvent(PlatformResizeEvent event) {
        return false;
    }

    default boolean activationEvent(PlatformWindowEvent event) {
        return false;
    }

    default boolean closeEvent(PlatformWindowEvent event) {
        return false;
    }

    default boolean gamepadConnectionEvent(PlatformGamepadEvent event) {
        return false;
    }

    default boolean gamepadKeyPressEvent(PlatformGamepadKeyEvent event) {
        return false;
    }

    default boolean gamepadKeyReleaseEvent(PlatformGamepadKeyEvent event) {
        return false;
    }

    default boolean gamepadAxisEvent(PlatformGamepadAxisEvent event) {
        return false;
    }

    default boolean nativeEvent(PlatformNativeEvent event) {
        return false;
    }

    default boolean textInputEvent(PlatformTextInputEvent event) {
        return false;
    }
}
