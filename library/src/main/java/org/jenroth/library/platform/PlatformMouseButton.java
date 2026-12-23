package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

/** Mouse buttons, {@code PlatformMouseButtons} is {@code Flags<PlatformMouseButton>}. */
public enum PlatformMouseButton implements IntEnum {
    BUTTON_NONE(0),
    BUTTON_LEFT(0x1),
    BUTTON_MIDDLE(0x2),
    BUTTON_RIGHT(0x4);

    private final int value;

    PlatformMouseButton(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformMouseButton of(int value) {
        return IntEnum.of(PlatformMouseButton.class, value);
    }
}
