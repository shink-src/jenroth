package org.jenroth.engine;

import org.jenroth.utility.IntEnum;

/**
 * Map treasure / danger level, determines how treasure levels of random items are handled by the game.
 *
 * Higher map treasure level => better random loot given the same treasure level of a random item.
 *
 * @see RemapTreasureLevel
 */
public enum MapTreasureLevel implements IntEnum {
    MAP_TREASURE_LEVEL_1(0),
    MAP_TREASURE_LEVEL_2(1),
    MAP_TREASURE_LEVEL_3(2),
    MAP_TREASURE_LEVEL_4(3),
    MAP_TREASURE_LEVEL_5(4),
    MAP_TREASURE_LEVEL_6(5),
    MAP_TREASURE_LEVEL_7(6);

    private final int value;

    MapTreasureLevel(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MapTreasureLevel of(int value) {
        return IntEnum.of(MapTreasureLevel.class, value);
    }
}
