package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum DecalFlag implements IntEnum {
    DecalFlagsNone(0x0),
    DecalFlagsFade(0x1);

    private final int value;
    DecalFlag(int value) { this.value = value; }
    @Override public int value() { return value; }

    public static DecalFlag of(int value) { return IntEnum.of(DecalFlag.class, value); }
}
