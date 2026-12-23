package org.jenroth.engine.spells;

import org.jenroth.utility.IntEnum;

/**
 * Magic school, note that order corresponds to the enum order in `SPELL_TYPE`.
 */
public enum MagicSchool implements IntEnum {
    MAGIC_SCHOOL_FIRE(0),
    MAGIC_SCHOOL_AIR(1),
    MAGIC_SCHOOL_WATER(2),
    MAGIC_SCHOOL_EARTH(3),
    MAGIC_SCHOOL_SPIRIT(4),
    MAGIC_SCHOOL_MIND(5),
    MAGIC_SCHOOL_BODY(6),
    MAGIC_SCHOOL_LIGHT(7),
    MAGIC_SCHOOL_DARK(8);

    public static final MagicSchool MAGIC_SCHOOL_FIRST = MAGIC_SCHOOL_FIRE;
    public static final MagicSchool MAGIC_SCHOOL_LAST = MAGIC_SCHOOL_DARK;

    private final int value;

    MagicSchool(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MagicSchool of(int value) {
        return IntEnum.of(MagicSchool.class, value);
    }
}
