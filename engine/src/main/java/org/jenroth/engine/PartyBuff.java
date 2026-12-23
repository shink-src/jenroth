package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

public enum PartyBuff implements IntEnum {
    PARTY_BUFF_RESIST_AIR(0),
    PARTY_BUFF_RESIST_BODY(1),
    PARTY_BUFF_DAY_OF_GODS(2),
    PARTY_BUFF_DETECT_LIFE(3),
    PARTY_BUFF_RESIST_EARTH(4),
    PARTY_BUFF_FEATHER_FALL(5),
    PARTY_BUFF_RESIST_FIRE(6),
    PARTY_BUFF_FLY(7),
    PARTY_BUFF_HASTE(8),
    PARTY_BUFF_HEROISM(9),
    PARTY_BUFF_IMMOLATION(10),
    PARTY_BUFF_INVISIBILITY(11),
    PARTY_BUFF_RESIST_MIND(12),
    PARTY_BUFF_PROTECTION_FROM_MAGIC(13),
    PARTY_BUFF_SHIELD(14),
    PARTY_BUFF_STONE_SKIN(15),
    PARTY_BUFF_TORCHLIGHT(16),
    PARTY_BUFF_RESIST_WATER(17),
    PARTY_BUFF_WATER_WALK(18),
    PARTY_BUFF_WIZARD_EYE(19);

    public static final PartyBuff PARTY_BUFF_FIRST = PARTY_BUFF_RESIST_AIR;
    public static final PartyBuff PARTY_BUFF_LAST = PARTY_BUFF_WIZARD_EYE;

    private final int value;

    PartyBuff(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PartyBuff of(int value) {
        return IntEnum.of(PartyBuff.class, value);
    }
}
