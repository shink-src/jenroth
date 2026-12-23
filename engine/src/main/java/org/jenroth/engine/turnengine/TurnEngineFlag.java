package org.jenroth.engine.turnengine;

import org.jenroth.utility.IntEnum;

public enum TurnEngineFlag implements IntEnum {
    TE_FLAG_1(1),
    TE_HAVE_PENDING_ACTIONS(2),
    TE_PLAYER_TURN(4),
    TE_FLAG_8_finished(8);

    private final int value;

    TurnEngineFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static TurnEngineFlag of(int value) {
        return IntEnum.of(TurnEngineFlag.class, value);
    }
}
