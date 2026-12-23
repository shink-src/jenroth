package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ActorAbility implements IntEnum {
    ABILITY_ATTACK1(0),
    ABILITY_ATTACK2(1),
    ABILITY_SPELL1(2),
    ABILITY_SPELL2(3),
    ABILITY_SPECIAL(4); // E.g. gogs exploding on death

    private final int value;

    ActorAbility(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorAbility of(int value) {
        return IntEnum.of(ActorAbility.class, value);
    }
}
