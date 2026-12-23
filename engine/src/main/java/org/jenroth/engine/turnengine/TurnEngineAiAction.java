package org.jenroth.engine.turnengine;

import org.jenroth.utility.IntEnum;

public enum TurnEngineAiAction implements IntEnum {
    TE_AI_STAND(0),
    TE_AI_RANGED_ATTACK(1),
    TE_AI_PURSUE(2),
    TE_AI_MELEE_ATTACK(3),
    TE_AI_FLEE(4);

    private final int value;

    TurnEngineAiAction(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static TurnEngineAiAction of(int value) {
        return IntEnum.of(TurnEngineAiAction.class, value);
    }
}
