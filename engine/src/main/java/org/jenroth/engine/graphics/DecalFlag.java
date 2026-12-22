package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum DecalFlag implements IntEnum {
    DecalFlagsNone(0x0),
    DecalFlagsFade(0x1);

    private final int _value;
    DecalFlag(int value) { _value = value; }
    @Override public int value() { return _value; }

    public static DecalFlag of(int value) { return IntEnum.of(DecalFlag.class, value); }
}
