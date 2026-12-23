package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Item types used in random item creation code.
 *
 * @see https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Scripts/Core/ConstAndBits.lua#L592
 */
public enum RandomItemType implements IntEnum {
    RANDOM_ITEM_ANY(0), // This can also spawn artifacts at ITEM_TREASURE_LEVEL_6, unlike all other values here.

    // Values in 1-19 are ItemType + 1, but those are not used in MM7?
    // See code in itemTypeOrSkillForRandomItemType().

    RANDOM_ITEM_WEAPON(20), // A single-handed weapon.
    RANDOM_ITEM_ARMOR(21),
    RANDOM_ITEM_MICS(22), // For items requiring CHARACTER_SKILL_MISC - magic shop items.
    RANDOM_ITEM_SWORD(23),
    RANDOM_ITEM_DAGGER(24),
    RANDOM_ITEM_AXE(25),
    RANDOM_ITEM_SPEAR(26),
    RANDOM_ITEM_BOW(27),
    RANDOM_ITEM_MACE(28),
    RANDOM_ITEM_CLUB(29), // For items requiring CHARACTER_SKILL_CLUB, which is a hidden skill.
    RANDOM_ITEM_STAFF(30),
    RANDOM_ITEM_LEATHER_ARMOR(31),
    RANDOM_ITEM_CHAIN_ARMOR(32),
    RANDOM_ITEM_PLATE_ARMOR(33),
    RANDOM_ITEM_SHIELD(34),
    RANDOM_ITEM_HELMET(35),
    RANDOM_ITEM_BELT(36),
    RANDOM_ITEM_CLOAK(37),
    RANDOM_ITEM_GAUNTLETS(38),
    RANDOM_ITEM_BOOTS(39),
    RANDOM_ITEM_RING(40),
    RANDOM_ITEM_AMULET(41),
    RANDOM_ITEM_WAND(42),
    RANDOM_ITEM_SPELL_SCROLL(43),
    RANDOM_ITEM_POTION(44),
    RANDOM_ITEM_REAGENT(45),
    RANDOM_ITEM_GEM(46);

    // MMExtension also has Gems2 = 47
    //                  and Gold_ = 50

    public static final RandomItemType RANDOM_ITEM_FIRST_SPAWNABLE = RANDOM_ITEM_WEAPON;
    public static final RandomItemType RANDOM_ITEM_LAST_SPAWNABLE = RANDOM_ITEM_GEM;

    private final int value;

    RandomItemType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static RandomItemType of(int value) {
        return IntEnum.of(RandomItemType.class, value);
    }
}
