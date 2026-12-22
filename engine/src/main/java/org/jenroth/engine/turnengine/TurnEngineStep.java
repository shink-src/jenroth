package org.jenroth.engine.turnengine;

import org.jenroth.utility.IntEnum;

public enum TurnEngineStep implements IntEnum {
    TE_NONE(0),
    TE_WAIT(1), // Monsters' turn.
    TE_ATTACK(2), // Party is attacking.
    TE_MOVEMENT(3); // Party is moving.

    private final int _value;

    TurnEngineStep(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }

    public static TurnEngineStep of(int value) {
        return IntEnum.of(TurnEngineStep.class, value);
    }
}
