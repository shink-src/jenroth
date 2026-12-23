package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum VisSelectFlag implements IntEnum {
    None(0),
    VisSelectFlags_1(1), // Used to check something that seems to be ally/enemy-based?
    ExcludeType(2),
    ExclusionIfNoEvent(4),
    TargetUndead(8);

    private final int value;

    VisSelectFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static VisSelectFlag of(int value) {
        return IntEnum.of(VisSelectFlag.class, value);
    }
}
