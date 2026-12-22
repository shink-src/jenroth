package org.jenroth.engine.evt;

import org.jenroth.utility.IntEnum;

public enum Season implements IntEnum {
    SEASON_SPRING(0),
    SEASON_SUMMER(1),
    SEASON_AUTUMN(2),
    SEASON_WINTER(3);

    private final int _value;

    Season(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static Season of(int value) {
        return IntEnum.of(Season.class, value);
    }
}
