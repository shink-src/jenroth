package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum DecorationDataFlag implements IntEnum {
    DECORATION_DATA_MOVE_THROUGH(1),
    DECORATION_DATA_DONT_DRAW(2),
    DECORATION_DATA_FLICKER_SLOW(4),
    DECORATION_DATA_FLICKER_AVERAGE(8),
    DECORATION_DATA_FLICKER_FAST(16),
    DECORATION_DATA_MARKER(32),
    DECORATION_DATA_SLOW_LOOP(64),
    DECORATION_DATA_EMITS_FIRE(128),
    DECORATION_DATA_SOUND_ON_DAWN(256),
    DECORATION_DATA_SOUND_ON_DUSK(512),
    DECORATION_DATA_EMITS_SMOKE(1024);

    private final int value;

    DecorationDataFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static DecorationDataFlag of(int value) {
        return IntEnum.of(DecorationDataFlag.class, value);
    }
}
