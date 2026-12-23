package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterAiType implements IntEnum {
    MONSTER_AI_SUICIDE(0), // Never runs, used for elementals and some of the stronger monsters.
    MONSTER_AI_WIMP(1), // Always runs, used ONLY for peasants.
    MONSTER_AI_NORMAL(2), // Runs at 20% HP.
    MONSTER_AI_AGGRESSIVE(3); // Runs at 10% HP.

    private final int value;

    MonsterAiType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterAiType of(int value) {
        return IntEnum.of(MonsterAiType.class, value);
    }
}
