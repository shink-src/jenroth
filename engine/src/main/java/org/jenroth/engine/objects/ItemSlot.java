package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

/**
 * Slot on the paperdoll that the item can be equipped into.
 */
public enum ItemSlot implements IntEnum {
    ITEM_SLOT_INVALID(0),

    ITEM_SLOT_OFF_HAND(1),
    ITEM_SLOT_MAIN_HAND(2),
    ITEM_SLOT_BOW(3),
    ITEM_SLOT_ARMOUR(4),
    ITEM_SLOT_HELMET(5),
    ITEM_SLOT_BELT(6),
    ITEM_SLOT_CLOAK(7),
    ITEM_SLOT_GAUNTLETS(8),
    ITEM_SLOT_BOOTS(9),
    ITEM_SLOT_AMULET(10),
    ITEM_SLOT_RING1(11),
    ITEM_SLOT_RING2(12),
    ITEM_SLOT_RING3(13),
    ITEM_SLOT_RING4(14),
    ITEM_SLOT_RING5(15),
    ITEM_SLOT_RING6(16);

    public static final ItemSlot ITEM_SLOT_FIRST_VALID = ITEM_SLOT_OFF_HAND;
    public static final ItemSlot ITEM_SLOT_LAST_VALID = ITEM_SLOT_RING6;

    private final int value;

    ItemSlot(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemSlot of(int value) {
        return IntEnum.of(ItemSlot.class, value);
    }
}
