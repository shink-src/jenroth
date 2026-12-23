package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum LevelDecorationFlag implements IntEnum {
    LEVEL_DECORATION_TRIGGERED_BY_TOUCH(0x01),
    LEVEL_DECORATION_TRIGGERED_BY_MONSTER(0x02),
    LEVEL_DECORATION_TRIGGERED_BY_OBJECT(0x04),
    LEVEL_DECORATION_VISIBLE_ON_MAP(0x08),
    LEVEL_DECORATION_CHEST(0x10),
    LEVEL_DECORATION_INVISIBLE(0x20),
    LEVEL_DECORATION_OBELISK_CHEST(0x40);

    private final int value;

    LevelDecorationFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static LevelDecorationFlag of(int value) {
        return IntEnum.of(LevelDecorationFlag.class, value);
    }
}
