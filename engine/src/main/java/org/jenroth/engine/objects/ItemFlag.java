package org.jenroth.engine.objects;

import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

public enum ItemFlag implements IntEnum {
    ITEM_IDENTIFIED(1),
    ITEM_BROKEN(2),
    ITEM_TEMP_BONUS(8), // Has a temporary enchantment.
    ITEM_AURA_EFFECT_RED(16),
    ITEM_AURA_EFFECT_BLUE(32),
    ITEM_AURA_EFFECT_GREEN(64),
    ITEM_AURA_EFFECT_PURPLE(128),
    ITEM_STOLEN(256),
    ITEM_HARDENED(512);

    public static final Flags<ItemFlag> ITEM_ENCHANT_ANIMATION_MASK = Flags.fromValue(0xf0);

    private final int value;

    ItemFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemFlag of(int value) {
        return IntEnum.of(ItemFlag.class, value);
    }
}
