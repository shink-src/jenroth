package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum MonsterSupertype implements IntEnum {
    MONSTER_SUPERTYPE_NONE(0), // OE addition, didn't exist in the original binary.
    MONSTER_SUPERTYPE_UNDEAD(1),
    MONSTER_SUPERTYPE_KREEGAN(2),
    MONSTER_SUPERTYPE_DRAGON(3),
    MONSTER_SUPERTYPE_ELF(4),
    MONSTER_SUPERTYPE_WATER_ELEMENTAL(5),
    MONSTER_SUPERTYPE_TREANT(6),
    MONSTER_SUPERTYPE_TITAN(7),
    MONSTER_SUPERTYPE_NOT_ARENA(8); // Can't be spawned in Arena, no MM7 monster belongs to this supertype.

    private final int value;

    MonsterSupertype(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MonsterSupertype of(int value) {
        return IntEnum.of(MonsterSupertype.class, value);
    }
}
