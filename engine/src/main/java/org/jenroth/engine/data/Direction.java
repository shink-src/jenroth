package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum Direction implements IntEnum {
    DIRECTION_NONE(0),
    DIRECTION_N(1),
    DIRECTION_S(2),
    DIRECTION_E(4),
    DIRECTION_W(8),
    DIRECTION_NE(16),
    DIRECTION_NW(32),
    DIRECTION_SE(64),
    DIRECTION_SW(128);

    private final int value;

    Direction(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Direction of(int value) {
        return IntEnum.of(Direction.class, value);
    }
}
