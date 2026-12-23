package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterSpecialAbility implements IntEnum {
    MONSTER_SPECIAL_ABILITY_NONE(0),
    MONSTER_SPECIAL_ABILITY_MULTI_SHOT(1),
    MONSTER_SPECIAL_ABILITY_SUMMON(2),
    MONSTER_SPECIAL_ABILITY_EXPLODE(3);

    public static final MonsterSpecialAbility MONSTER_SPECIAL_ABILITY_FIRST = MONSTER_SPECIAL_ABILITY_MULTI_SHOT;
    public static final MonsterSpecialAbility MONSTER_SPECIAL_ABILITY_LAST = MONSTER_SPECIAL_ABILITY_EXPLODE;

    private final int value;

    MonsterSpecialAbility(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterSpecialAbility of(int value) {
        return IntEnum.of(MonsterSpecialAbility.class, value);
    }
}
