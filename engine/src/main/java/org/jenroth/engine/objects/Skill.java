package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum Skill implements IntEnum {
    SKILL_INVALID(-1),
    SKILL_STAFF(0),
    SKILL_SWORD(1),
    SKILL_DAGGER(2),
    SKILL_AXE(3),
    SKILL_SPEAR(4),
    SKILL_BOW(5),
    SKILL_MACE(6),
    SKILL_BLASTER(7),
    SKILL_SHIELD(8),
    SKILL_LEATHER(9),
    SKILL_CHAIN(10),
    SKILL_PLATE(11),
    SKILL_FIRE(12),
    SKILL_AIR(13),
    SKILL_WATER(14),
    SKILL_EARTH(15),
    SKILL_SPIRIT(16),
    SKILL_MIND(17),
    SKILL_BODY(18),
    SKILL_LIGHT(19),
    SKILL_DARK(20),
    SKILL_ITEM_ID(21),
    SKILL_MERCHANT(22),
    SKILL_REPAIR(23),
    SKILL_BODYBUILDING(24),
    SKILL_MEDITATION(25),
    SKILL_PERCEPTION(26),
    SKILL_DIPLOMACY(27), // Not used in MM7.
    SKILL_THIEVERY(28), // Not used in MM7.
    SKILL_TRAP_DISARM(29),
    SKILL_DODGE(30),
    SKILL_UNARMED(31),
    SKILL_MONSTER_ID(32),
    SKILL_ARMSMASTER(33),
    SKILL_STEALING(34),
    SKILL_ALCHEMY(35),
    SKILL_LEARNING(36),
    SKILL_CLUB(37), // In vanilla clubs are using separate hidden & non-upgradable skill.
    SKILL_MISC(38); // Hidden skill that's always 1. Used for wetsuits, for example.

    public static final Skill SKILL_FIRST_VISIBLE = SKILL_STAFF;
    public static final Skill SKILL_LAST_VISIBLE = SKILL_LEARNING;
    public static final Skill SKILL_FIRST = SKILL_STAFF;
    public static final Skill SKILL_LAST = SKILL_MISC;

    private final int value;

    Skill(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Skill of(int value) {
        return IntEnum.of(Skill.class, value);
    }
}
