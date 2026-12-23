package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterMovementType implements IntEnum {
    MONSTER_MOVEMENT_TYPE_SHORT(0),
    MONSTER_MOVEMENT_TYPE_MEDIUM(1),
    MONSTER_MOVEMENT_TYPE_LONG(2),
    MONSTER_MOVEMENT_TYPE_GLOBAL(3),
    MONSTER_MOVEMENT_TYPE_FREE(4),
    MONSTER_MOVEMENT_TYPE_STATIONARY(5);

    private final int value;

    MonsterMovementType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterMovementType of(int value) {
        return IntEnum.of(MonsterMovementType.class, value);
    }
}
