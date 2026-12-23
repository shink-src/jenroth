package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum LevelType implements IntEnum {
    LEVEL_NULL(0),
    LEVEL_INDOOR(1),
    LEVEL_OUTDOOR(2);

    private final int value;

    LevelType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static LevelType of(int value) {
        return IntEnum.of(LevelType.class, value);
    }
}
