package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum CharacterBuff implements IntEnum {
    CHARACTER_BUFF_RESIST_AIR(0),
    CHARACTER_BUFF_BLESS(1),
    CHARACTER_BUFF_RESIST_BODY(2),
    CHARACTER_BUFF_RESIST_EARTH(3),
    CHARACTER_BUFF_FATE(4),
    CHARACTER_BUFF_RESIST_FIRE(5),
    CHARACTER_BUFF_HAMMERHANDS(6),
    CHARACTER_BUFF_HASTE(7),
    CHARACTER_BUFF_HEROISM(8),
    CHARACTER_BUFF_RESIST_MIND(9),
    CHARACTER_BUFF_PAIN_REFLECTION(10),
    CHARACTER_BUFF_PRESERVATION(11),
    CHARACTER_BUFF_REGENERATION(12),
    CHARACTER_BUFF_SHIELD(13),
    CHARACTER_BUFF_STONESKIN(14),
    CHARACTER_BUFF_ACCURACY(15),
    CHARACTER_BUFF_ENDURANCE(16),
    CHARACTER_BUFF_INTELLIGENCE(17),
    CHARACTER_BUFF_LUCK(18),
    CHARACTER_BUFF_STRENGTH(19),
    CHARACTER_BUFF_PERSONALITY(20),
    CHARACTER_BUFF_SPEED(21),
    CHARACTER_BUFF_RESIST_WATER(22),
    CHARACTER_BUFF_WATER_WALK(23);

    public static final CharacterBuff CHARACTER_BUFF_FIRST = CHARACTER_BUFF_RESIST_AIR;
    public static final CharacterBuff CHARACTER_BUFF_LAST = CHARACTER_BUFF_WATER_WALK;

    private final int value;

    CharacterBuff(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static CharacterBuff of(int value) {
        return IntEnum.of(CharacterBuff.class, value);
    }
}
