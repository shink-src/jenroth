package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ItemTreasureLevel implements IntEnum {
    ITEM_TREASURE_LEVEL_INVALID(0),
    ITEM_TREASURE_LEVEL_1(1),
    ITEM_TREASURE_LEVEL_2(2),
    ITEM_TREASURE_LEVEL_3(3),
    ITEM_TREASURE_LEVEL_4(4),
    ITEM_TREASURE_LEVEL_5(5),
    ITEM_TREASURE_LEVEL_6(6), // 5% chance for an artifact.
    ITEM_TREASURE_LEVEL_7(7); // Guaranteed artifact.

    public static final ItemTreasureLevel ITEM_TREASURE_LEVEL_FIRST_RANDOM = ITEM_TREASURE_LEVEL_1;
    public static final ItemTreasureLevel ITEM_TREASURE_LEVEL_LAST_RANDOM = ITEM_TREASURE_LEVEL_6;

    private final int value;

    ItemTreasureLevel(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemTreasureLevel of(int value) {
        return IntEnum.of(ItemTreasureLevel.class, value);
    }
}
