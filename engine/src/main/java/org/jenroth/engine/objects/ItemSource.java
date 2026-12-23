package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ItemSource implements IntEnum {
    ITEM_SOURCE_MAP(0),
    ITEM_SOURCE_MONSTER(1),
    ITEM_SOURCE_CHEST(2),
    ITEM_SOURCE_SCRIPT(3);

    private final int value;

    ItemSource(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemSource of(int value) {
        return IntEnum.of(ItemSource.class, value);
    }
}
