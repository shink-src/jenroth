package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

/**
 * <ul>
 * <li>{@code WINDOW_MODE_WINDOWED} is a normal window with frame.
 * <li>{@code WINDOW_MODE_BORDERLESS} is a window without frame.
 * <li>{@code WINDOW_MODE_FULLSCREEN_BORDERLESS} is a modern fake fullscreen AKA frameless window resized to desktop
 * resolution and moved to cover the whole desktop.
 * </ul>
 */
public enum PlatformWindowMode implements IntEnum {
    WINDOW_MODE_WINDOWED(0),
    WINDOW_MODE_BORDERLESS(1),
    WINDOW_MODE_FULLSCREEN_BORDERLESS(2);

    private final int value;

    PlatformWindowMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformWindowMode of(int value) {
        return IntEnum.of(PlatformWindowMode.class, value);
    }
}
