package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum ItemRarity implements IntEnum {
    RARITY_COMMON(0),
    RARITY_ARTIFACT(1), // Artifacts always give positive bonuses.
    RARITY_RELIC(2), // Relics can be more powerful than artifacts but carry a penalty (have a negative bonus).
    RARITY_SPECIAL(3); // Pretty much just weak artifacts, and often quest items. Not in the loot table, so can
    // only be found where the level designers have put them.

    private final int value;

    ItemRarity(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static ItemRarity of(int value) {
        return IntEnum.of(ItemRarity.class, value);
    }
}
