package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum ArenaLevel implements IntEnum {
    ARENA_LEVEL_INVALID(0),
    ARENA_LEVEL_PAGE(1),
    ARENA_LEVEL_SQUIRE(2),
    ARENA_LEVEL_KNIGHT(3),
    ARENA_LEVEL_LORD(4);

    public static final ArenaLevel ARENA_LEVEL_FIRST_VALID = ARENA_LEVEL_PAGE;
    public static final ArenaLevel ARENA_LEVEL_LAST_VALID = ARENA_LEVEL_LORD;

    private final int value;

    ArenaLevel(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ArenaLevel of(int value) {
        return IntEnum.of(ArenaLevel.class, value);
    }
}
