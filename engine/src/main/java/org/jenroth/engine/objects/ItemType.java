package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ItemType implements IntEnum {
    ITEM_TYPE_INVALID(-1), // No items in the game have this type.
    ITEM_TYPE_SINGLE_HANDED(0), // Also blasters.
    ITEM_TYPE_TWO_HANDED(1),
    ITEM_TYPE_BOW(2),
    ITEM_TYPE_ARMOUR(3),
    ITEM_TYPE_SHIELD(4),
    ITEM_TYPE_HELMET(5),
    ITEM_TYPE_BELT(6),
    ITEM_TYPE_CLOAK(7),
    ITEM_TYPE_GAUNTLETS(8),
    ITEM_TYPE_BOOTS(9),
    ITEM_TYPE_RING(10),
    ITEM_TYPE_AMULET(11),
    ITEM_TYPE_WAND(12),
    ITEM_TYPE_REAGENT(13),
    ITEM_TYPE_POTION(14),
    ITEM_TYPE_SPELL_SCROLL(15),
    ITEM_TYPE_BOOK(16),
    ITEM_TYPE_MESSAGE_SCROLL(17),
    ITEM_TYPE_GOLD(18),
    ITEM_TYPE_GEM(19),
    ITEM_TYPE_MISC(20); // Items with no type in items.txt - quest items, ores, and unused placeholder entries.

    public static final ItemType ITEM_TYPE_FIRST = ITEM_TYPE_SINGLE_HANDED;
    public static final ItemType ITEM_TYPE_LAST = ITEM_TYPE_MISC;
    public static final ItemType ITEM_TYPE_FIRST_SPECIAL_ENCHANTABLE = ITEM_TYPE_SINGLE_HANDED;
    public static final ItemType ITEM_TYPE_LAST_SPECIAL_ENCHANTABLE = ITEM_TYPE_AMULET;
    public static final ItemType ITEM_TYPE_FIRST_NORMAL_ENCHANTABLE = ITEM_TYPE_ARMOUR;
    public static final ItemType ITEM_TYPE_LAST_NORMAL_ENCHANTABLE = ITEM_TYPE_AMULET;

    private final int value;

    ItemType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemType of(int value) {
        return IntEnum.of(ItemType.class, value);
    }
}
