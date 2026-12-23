package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

/** Window orientations, {@code PlatformWindowOrientations} is {@code Flags<PlatformWindowOrientation>}. */
public enum PlatformWindowOrientation implements IntEnum {
    LANDSCAPE_LEFT(0x01),
    LANDSCAPE_RIGHT(0x02),
    PORTRAIT_UP(0x04),
    PORTRAIT_DOWN(0x08);

    private final int value;

    PlatformWindowOrientation(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformWindowOrientation of(int value) {
        return IntEnum.of(PlatformWindowOrientation.class, value);
    }
}
