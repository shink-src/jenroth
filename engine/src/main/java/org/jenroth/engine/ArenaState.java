package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum ArenaState implements IntEnum {
    ARENA_STATE_INITIAL(0),
    ARENA_STATE_FIGHTING(1),
    ARENA_STATE_WON(2);

    private final int _value;

    ArenaState(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static ArenaState of(int value) {
        return IntEnum.of(ArenaState.class, value);
    }
}
