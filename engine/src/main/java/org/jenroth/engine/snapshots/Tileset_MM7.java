package org.jenroth.engine.snapshots;

import org.jenroth.utility.IntEnum;

public record Tileset_MM7(int value) implements IntEnum {
    public static final class Values {
        public static final int TILESET_MM7_INVALID = 255; // Tile with id 0 has tile set = 255.
        public static final int TILESET_MM7_GRASS = 0;
        public static final int TILESET_MM7_SNOW = 1;
        public static final int TILESET_MM7_DESERT = 2; // Sand.
        public static final int TILESET_MM7_COOLED_LAVA = 3; // Somehow this tileset is all dirt in the data files.
        public static final int TILESET_MM7_DIRT = 4; // This one has only 3 tiles.
        public static final int TILESET_MM7_WATER = 5; // Water tile & shoreline tiles.
        public static final int TILESET_MM7_BADLANDS = 6; // Looks like Deyja.
        public static final int TILESET_MM7_SWAMP = 7;
        public static final int TILESET_MM7_TROPICAL = 8; // This is all dirt.
        public static final int TILESET_MM7_CITY = 9; // This is sand too, lol.
        public static final int TILESET_MM7_ROAD_GRASS_COBBLE = 10; // Cobble road on dirt, actually.
        public static final int TILESET_MM7_ROAD_GRASS_DIRT = 11; // This is all dirt.
        public static final int TILESET_MM7_ROAD_SNOW_COBBLE = 12; // This is all dirt.
        public static final int TILESET_MM7_ROAD_SNOW_DIRT = 13; // This is all dirt.
        public static final int TILESET_MM7_ROAD_SAND_COBBLE = 14; // This doesn't exist in mm7 tiles at all.
        public static final int TILESET_MM7_ROAD_SAND_DIRT = 15; // This doesn't exist in mm7 tiles at all.
        public static final int TILESET_MM7_ROAD_VOLCANO_COBBLE = 16; // This is all dirt.
        public static final int TILESET_MM7_ROAD_VOLCANO_DIRT = 17; // This is all dirt.
        public static final int TILESET_MM7_ROAD_CRACKED_COBBLE = 22; // This is all dirt.
        public static final int TILESET_MM7_ROAD_CRACKED_DIRT = 23; // This is all dirt.
        public static final int TILESET_MM7_ROAD_SWAMP_COBBLE = 24; // This is all dirt.
        public static final int TILESET_MM7_ROAD_SWAMP_DIRT = 25; // This is all dirt.
        public static final int TILESET_MM7_ROAD_TROPICAL_COBBLE = 26; // This is all dirt.
        public static final int TILESET_MM7_ROAD_TROPICAL_DIRT = 27; // This is all dirt.
        public static final int TILESET_MM7_ROAD_CITY_STONE = 28; // This is all dirt.

        private Values() {}
    }
}
