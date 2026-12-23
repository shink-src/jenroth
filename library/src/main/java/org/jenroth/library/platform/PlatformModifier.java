package org.jenroth.library.platform;

import org.jenroth.utility.IntEnum;

/** Keyboard modifiers, {@code PlatformModifiers} is {@code Flags<PlatformModifier>}. */
public enum PlatformModifier implements IntEnum {
    MOD_SHIFT(0x00000001),
    MOD_CTRL(0x00000002),
    MOD_ALT(0x00000004),
    MOD_META(0x00000008),
    MOD_NUM(0x00000010);

    private final int value;

    PlatformModifier(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PlatformModifier of(int value) {
        return IntEnum.of(PlatformModifier.class, value);
    }
}
