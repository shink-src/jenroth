package org.jenroth.engine.data;

import org.jenroth.utility.IntEnum;

public enum TileFlag implements IntEnum {
    TILE_BURN(1),
    TILE_WATER(2), // Literally water.
    TILE_BLOCK(4),
    TILE_REPULSE(8),
    TILE_FLAT(16),
    TILE_WAVY(32),
    TILE_DONT_DRAW(64),
    TILE_SHORE(256), // Shore tile that's drawn on top of the water.
    TILE_TRANSITION(512), // Transition tile, e.g. dirt-sand, dirt-water, grass-dirt, etc. All road tiles have this set.
    TILE_SCROLL_DOWN(1024),
    TILE_SCROLL_UP(2048),
    TILE_SCROLL_LEFT(4096),
    TILE_SCROLL_RIGHT(8192),
    TILE_GENERATED_TRANSITION(16384); // OE-specific, transition tile that was auto-generated, tile id might not be
    // stable between runs.

    private final int value;

    TileFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static TileFlag of(int value) {
        return IntEnum.of(TileFlag.class, value);
    }
}
