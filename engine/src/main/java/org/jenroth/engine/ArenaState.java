package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum ArenaState implements IntEnum {
    ARENA_STATE_INITIAL(0),
    ARENA_STATE_FIGHTING(1),
    ARENA_STATE_WON(2);

    private final int value;

    ArenaState(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ArenaState of(int value) {
        return IntEnum.of(ArenaState.class, value);
    }
}
