package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * `MonsterId` is basically `MonsterType` x `MonsterTier`.
 */
public enum MonsterTier implements IntEnum {
    MONSTER_TIER_INVALID(0),
    MONSTER_TIER_A(1),
    MONSTER_TIER_B(2),
    MONSTER_TIER_C(3);

    public static final MonsterTier MONSTER_TIER_FIRST = MONSTER_TIER_A;
    public static final MonsterTier MONSTER_TIER_LAST = MONSTER_TIER_C;

    private final int value;

    MonsterTier(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterTier of(int value) {
        return IntEnum.of(MonsterTier.class, value);
    }
}
