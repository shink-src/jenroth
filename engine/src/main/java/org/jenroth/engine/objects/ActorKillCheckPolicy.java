package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ActorKillCheckPolicy implements IntEnum {
    KILL_CHECK_ANY(0),
    KILL_CHECK_GROUPID(1),
    KILL_CHECK_MONSTERID(2),
    KILL_CHECK_ACTORID(3);

    private final int value;

    ActorKillCheckPolicy(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ActorKillCheckPolicy of(int value) {
        return IntEnum.of(ActorKillCheckPolicy.class, value);
    }
}
