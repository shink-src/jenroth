package org.jenroth.engine.snapshots;

import static org.jenroth.engine.data.TileVariant.*;
import static org.jenroth.engine.data.Tileset.*;
import static org.jenroth.engine.snapshots.TileVariant_MM7.Values.*;
import static org.jenroth.engine.snapshots.Tileset_MM7.Values.*;

import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;

public final class EnumSnapshots {
    private EnumSnapshots() {}

    public static TileVariant reconstruct(TileVariant_MM7 src, boolean isRoad, String name) {
        if (isRoad) {
            return switch (src.value()) {
                case TILE_VARIANT_MM7_BASE1_NSEW -> TILE_VARIANT_ROAD_N_S_E_W;
                case TILE_VARIANT_MM7_BASE2_NS -> TILE_VARIANT_ROAD_N_S;
                case TILE_VARIANT_MM7_BASE3_EW -> TILE_VARIANT_ROAD_E_W;
                case TILE_VARIANT_MM7_BASE4_NE -> TILE_VARIANT_ROAD_N_E;
                case TILE_VARIANT_MM7_SPECIAL1_NW -> TILE_VARIANT_ROAD_N_W;
                case TILE_VARIANT_MM7_SPECIAL2_SE -> TILE_VARIANT_ROAD_S_E;
                case TILE_VARIANT_MM7_SPECIAL3_SW -> TILE_VARIANT_ROAD_S_W;
                case TILE_VARIANT_MM7_SPECIAL4_NS_E -> TILE_VARIANT_ROAD_N_S_E;
                case TILE_VARIANT_MM7_SPECIAL5_NS_W -> TILE_VARIANT_ROAD_N_S_W;
                case TILE_VARIANT_MM7_SPECIAL6_EW_N -> TILE_VARIANT_ROAD_N_E_W;
                case TILE_VARIANT_MM7_SPECIAL7_EW_S -> TILE_VARIANT_ROAD_S_E_W;
                case TILE_VARIANT_MM7_SPECIAL8_NCAP -> TILE_VARIANT_ROAD_N;
                case TILE_VARIANT_MM7_NE1_SE1_ECAP -> TILE_VARIANT_ROAD_E;
                case TILE_VARIANT_MM7_SCAP -> TILE_VARIANT_ROAD_S;
                case TILE_VARIANT_MM7_NW1_SW1_WCAP -> TILE_VARIANT_ROAD_W;
                case TILE_VARIANT_MM7_DN -> TILE_VARIANT_ROAD_N_E_W;
                case TILE_VARIANT_MM7_E1_DS -> TILE_VARIANT_ROAD_S_E_W;
                case TILE_VARIANT_MM7_W1_DW -> TILE_VARIANT_ROAD_N_S_W;
                case TILE_VARIANT_MM7_N1_DE -> TILE_VARIANT_ROAD_N_S_E;
                case TILE_VARIANT_MM7_S1_DSW -> TILE_VARIANT_ROAD_D_S_W;
                case TILE_VARIANT_MM7_XNE1_XSE1_DNE -> TILE_VARIANT_ROAD_D_N_E;
                case TILE_VARIANT_MM7_DSE -> TILE_VARIANT_ROAD_D_S_E;
                case TILE_VARIANT_MM7_XNW1_XSW1_DNW -> TILE_VARIANT_ROAD_D_N_W;
                default -> TILE_VARIANT_INVALID;
            };
        } else {
            return switch (src.value()) {
                case TILE_VARIANT_MM7_BASE1_NSEW -> TILE_VARIANT_BASE1;
                case TILE_VARIANT_MM7_BASE2_NS -> TILE_VARIANT_BASE2;
                case TILE_VARIANT_MM7_BASE3_EW -> TILE_VARIANT_BASE3;
                case TILE_VARIANT_MM7_BASE4_NE -> TILE_VARIANT_BASE4;
                case TILE_VARIANT_MM7_SPECIAL1_NW -> TILE_VARIANT_SPECIAL1;
                case TILE_VARIANT_MM7_SPECIAL2_SE -> TILE_VARIANT_SPECIAL2;
                case TILE_VARIANT_MM7_SPECIAL3_SW -> TILE_VARIANT_SPECIAL3;
                case TILE_VARIANT_MM7_SPECIAL4_NS_E -> TILE_VARIANT_SPECIAL4;
                case TILE_VARIANT_MM7_SPECIAL5_NS_W -> TILE_VARIANT_SPECIAL5;
                case TILE_VARIANT_MM7_SPECIAL6_EW_N -> TILE_VARIANT_SPECIAL6;
                case TILE_VARIANT_MM7_SPECIAL7_EW_S -> TILE_VARIANT_SPECIAL7;
                case TILE_VARIANT_MM7_SPECIAL8_NCAP -> TILE_VARIANT_SPECIAL8;
                case TILE_VARIANT_MM7_NE1_SE1_ECAP ->
                        name.endsWith("ne") ? TILE_VARIANT_TRANSITION_N_E : TILE_VARIANT_TRANSITION_S_E;
                case TILE_VARIANT_MM7_SCAP -> TILE_VARIANT_INVALID;
                case TILE_VARIANT_MM7_NW1_SW1_WCAP ->
                        name.endsWith("nw") ? TILE_VARIANT_TRANSITION_N_W : TILE_VARIANT_TRANSITION_S_W;
                case TILE_VARIANT_MM7_DN -> TILE_VARIANT_INVALID;
                case TILE_VARIANT_MM7_E1_DS -> TILE_VARIANT_TRANSITION_E;
                case TILE_VARIANT_MM7_W1_DW -> TILE_VARIANT_TRANSITION_W;
                case TILE_VARIANT_MM7_N1_DE -> TILE_VARIANT_TRANSITION_N;
                case TILE_VARIANT_MM7_S1_DSW -> TILE_VARIANT_TRANSITION_S;
                case TILE_VARIANT_MM7_XNE1_XSE1_DNE ->
                        name.endsWith("xne") ? TILE_VARIANT_TRANSITION_NE : TILE_VARIANT_TRANSITION_SE;
                case TILE_VARIANT_MM7_DSE -> TILE_VARIANT_INVALID;
                case TILE_VARIANT_MM7_XNW1_XSW1_DNW ->
                        name.endsWith("xnw") ? TILE_VARIANT_TRANSITION_NW : TILE_VARIANT_TRANSITION_SW;
                default -> TILE_VARIANT_INVALID;
            };
        }
    }

    public static Tileset reconstruct(Tileset_MM7 src) {
        return switch (src.value()) {
            case TILESET_MM7_INVALID -> TILESET_INVALID;
            case TILESET_MM7_GRASS -> TILESET_GRASS;
            case TILESET_MM7_SNOW -> TILESET_SNOW;
            case TILESET_MM7_DESERT -> TILESET_DESERT;
            case TILESET_MM7_DIRT -> TILESET_DIRT;
            case TILESET_MM7_WATER -> TILESET_WATER;
            case TILESET_MM7_BADLANDS -> TILESET_BADLANDS;
            case TILESET_MM7_SWAMP -> TILESET_SWAMP;
            case TILESET_MM7_ROAD_GRASS_COBBLE -> TILESET_COBBLE_ROAD;

            // These don't exist so we map them to what's in the tile data.
            case TILESET_MM7_COOLED_LAVA -> TILESET_DIRT;
            case TILESET_MM7_TROPICAL -> TILESET_DIRT;
            case TILESET_MM7_CITY -> TILESET_DESERT;
            case TILESET_MM7_ROAD_GRASS_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_SNOW_COBBLE -> TILESET_DIRT;
            case TILESET_MM7_ROAD_SNOW_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_SAND_COBBLE -> TILESET_INVALID;
            case TILESET_MM7_ROAD_SAND_DIRT -> TILESET_INVALID;
            case TILESET_MM7_ROAD_VOLCANO_COBBLE -> TILESET_DIRT;
            case TILESET_MM7_ROAD_VOLCANO_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_CRACKED_COBBLE -> TILESET_DIRT;
            case TILESET_MM7_ROAD_CRACKED_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_SWAMP_COBBLE -> TILESET_DIRT;
            case TILESET_MM7_ROAD_SWAMP_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_TROPICAL_COBBLE -> TILESET_DIRT;
            case TILESET_MM7_ROAD_TROPICAL_DIRT -> TILESET_DIRT;
            case TILESET_MM7_ROAD_CITY_STONE -> TILESET_DIRT;
            default -> TILESET_INVALID;
        };
    }
}
