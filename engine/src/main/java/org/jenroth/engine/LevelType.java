package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum LevelType implements IntEnum {
    LEVEL_NULL(0),
    LEVEL_INDOOR(1),
    LEVEL_OUTDOOR(2);

    private final int _value;

    LevelType(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static LevelType of(int value) {
        return IntEnum.of(LevelType.class, value);
    }
}
