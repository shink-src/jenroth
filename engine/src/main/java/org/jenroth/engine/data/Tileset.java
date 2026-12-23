package org.jenroth.engine.data;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

/**
 * Tile set id.
 */
public enum Tileset implements IntEnum {
    TILESET_INVALID(0),
    TILESET_GRASS(1),
    TILESET_SNOW(2),
    TILESET_DESERT(3),
    TILESET_DIRT(4), // This one has only 3 tiles.
    TILESET_WATER(5), // Water tile & shoreline tiles.
    TILESET_BADLANDS(6), // Looks like Deyja.
    TILESET_SWAMP(7),
    TILESET_COBBLE_ROAD(8); // Cobble road on dirt.

    public static final Tileset TILESET_FIRST_TERRAIN = TILESET_GRASS;
    public static final Tileset TILESET_LAST_TERRAIN = TILESET_SWAMP;
    public static final Tileset TILESET_FIRST_ROAD = TILESET_COBBLE_ROAD;
    public static final Tileset TILESET_LAST_ROAD = TILESET_COBBLE_ROAD;

    public static final EnumSerializer<Tileset> SERIALIZER =
            EnumSerializer.builder(Tileset.class, CASE_INSENSITIVE)
                .add(TILESET_INVALID, "invalid")
                .add(TILESET_GRASS, "grass")
                .add(TILESET_SNOW, "snow")
                .add(TILESET_DESERT, "desert")
                .add(TILESET_DIRT, "dirt")
                .add(TILESET_WATER, "water")
                .add(TILESET_BADLANDS, "badlands")
                .add(TILESET_SWAMP, "swamp")
                .add(TILESET_COBBLE_ROAD, "cobble_road")
                .register();

    private final int value;

    Tileset(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static Tileset of(int value) {
        return IntEnum.of(Tileset.class, value);
    }
}
