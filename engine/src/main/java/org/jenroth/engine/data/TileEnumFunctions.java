package org.jenroth.engine.data;

import static java.util.Map.entry;
import static org.jenroth.engine.data.Direction.DIRECTION_E;
import static org.jenroth.engine.data.Direction.DIRECTION_N;
import static org.jenroth.engine.data.Direction.DIRECTION_NE;
import static org.jenroth.engine.data.Direction.DIRECTION_NW;
import static org.jenroth.engine.data.Direction.DIRECTION_S;
import static org.jenroth.engine.data.Direction.DIRECTION_SE;
import static org.jenroth.engine.data.Direction.DIRECTION_SW;
import static org.jenroth.engine.data.Direction.DIRECTION_W;
import static org.jenroth.engine.data.TileVariant.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.Flags;
import org.jenroth.utility.Segment;

public final class TileEnumFunctions {
    private static final Map<TileVariant, Flags<Direction>> transitionDirectionsByTileVariant = Map.ofEntries(
            entry(TILE_VARIANT_BASE1, Flags.none()),
            entry(TILE_VARIANT_TRANSITION_N, Flags.of(DIRECTION_N)),
            entry(TILE_VARIANT_TRANSITION_S, Flags.of(DIRECTION_S)),
            entry(TILE_VARIANT_TRANSITION_E, Flags.of(DIRECTION_E)),
            entry(TILE_VARIANT_TRANSITION_W, Flags.of(DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_NE, Flags.of(DIRECTION_NE)),
            entry(TILE_VARIANT_TRANSITION_NW, Flags.of(DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_SE, Flags.of(DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_SW, Flags.of(DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_N_E, Flags.of(DIRECTION_N, DIRECTION_E)),
            entry(TILE_VARIANT_TRANSITION_N_W, Flags.of(DIRECTION_N, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_S_E, Flags.of(DIRECTION_S, DIRECTION_E)),
            entry(TILE_VARIANT_TRANSITION_S_W, Flags.of(DIRECTION_S, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_N_S, Flags.of(DIRECTION_N, DIRECTION_S)),
            entry(TILE_VARIANT_TRANSITION_E_W, Flags.of(DIRECTION_E, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_N_S_E, Flags.of(DIRECTION_N, DIRECTION_S, DIRECTION_E)),
            entry(TILE_VARIANT_TRANSITION_N_S_W, Flags.of(DIRECTION_N, DIRECTION_S, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_N_E_W, Flags.of(DIRECTION_N, DIRECTION_E, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_S_E_W, Flags.of(DIRECTION_S, DIRECTION_E, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_N_S_E_W, Flags.of(DIRECTION_N, DIRECTION_S, DIRECTION_E, DIRECTION_W)),
            entry(TILE_VARIANT_TRANSITION_NE_NW, Flags.of(DIRECTION_NE, DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_NE_SE, Flags.of(DIRECTION_NE, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_NW_SW, Flags.of(DIRECTION_NW, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_SE_SW, Flags.of(DIRECTION_SE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_NE_SW, Flags.of(DIRECTION_NE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_NW_SE, Flags.of(DIRECTION_NW, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_NE_NW_SE, Flags.of(DIRECTION_NE, DIRECTION_NW, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_NE_NW_SW, Flags.of(DIRECTION_NE, DIRECTION_NW, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_NE_SE_SW, Flags.of(DIRECTION_NE, DIRECTION_SE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_NW_SE_SW, Flags.of(DIRECTION_NW, DIRECTION_SE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_NE_NW_SE_SW,
                    Flags.of(DIRECTION_NE, DIRECTION_NW, DIRECTION_SE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_N_SE_SW, Flags.of(DIRECTION_N, DIRECTION_SE, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_S_NE_NW, Flags.of(DIRECTION_S, DIRECTION_NE, DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_E_NW_SW, Flags.of(DIRECTION_E, DIRECTION_NW, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_W_NE_SE, Flags.of(DIRECTION_W, DIRECTION_NE, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_N_SE, Flags.of(DIRECTION_N, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_N_SW, Flags.of(DIRECTION_N, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_S_NE, Flags.of(DIRECTION_S, DIRECTION_NE)),
            entry(TILE_VARIANT_TRANSITION_S_NW, Flags.of(DIRECTION_S, DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_E_NW, Flags.of(DIRECTION_E, DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_E_SW, Flags.of(DIRECTION_E, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_W_NE, Flags.of(DIRECTION_W, DIRECTION_NE)),
            entry(TILE_VARIANT_TRANSITION_W_SE, Flags.of(DIRECTION_W, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_N_E_SW, Flags.of(DIRECTION_N, DIRECTION_E, DIRECTION_SW)),
            entry(TILE_VARIANT_TRANSITION_N_W_SE, Flags.of(DIRECTION_N, DIRECTION_W, DIRECTION_SE)),
            entry(TILE_VARIANT_TRANSITION_S_E_NW, Flags.of(DIRECTION_S, DIRECTION_E, DIRECTION_NW)),
            entry(TILE_VARIANT_TRANSITION_S_W_NE, Flags.of(DIRECTION_S, DIRECTION_W, DIRECTION_NE)));

    private static final Map<Flags<Direction>, TileVariant> tileVariantByTransitionDirections = new HashMap<>();

    static {
        transitionDirectionsByTileVariant.forEach((tileVariant, directions) ->
                tileVariantByTransitionDirections.put(directions, tileVariant));
    }

    private static final List<Direction> allDirections_result = List.of(
            DIRECTION_N, DIRECTION_S, DIRECTION_E, DIRECTION_W,
            DIRECTION_NE, DIRECTION_NW, DIRECTION_SE, DIRECTION_SW);

    private TileEnumFunctions() {
    }

    //
    // TileVariant
    //

    public static Segment<TileVariant> allSpecialTileVariants() {
        return Segment.of(TILE_VARIANT_FIRST_SPECIAL, TILE_VARIANT_LAST_SPECIAL);
    }

    public static Segment<TileVariant> allTransitionTileVariants() {
        return Segment.of(TILE_VARIANT_FIRST_TRANSITION, TILE_VARIANT_LAST_TRANSITION);
    }

    public static Segment<TileVariant> allGeneratedTileVariants() {
        return Segment.of(TILE_VARIANT_FIRST_GENERATED, TILE_VARIANT_LAST_GENERATED);
    }

    public static Flags<Direction> transitionDirectionsForTileVariant(TileVariant tileVariant) {
        return transitionDirectionsByTileVariant.getOrDefault(tileVariant, Flags.none());
    }

    //
    // Tileset
    //

    public static boolean isRoad(Tileset tileset) {
        return tileset.value() >= Tileset.TILESET_FIRST_ROAD.value()
                && tileset.value() <= Tileset.TILESET_LAST_ROAD.value();
    }

    public static boolean isTerrain(Tileset tileset) {
        return tileset.value() >= Tileset.TILESET_FIRST_TERRAIN.value()
                && tileset.value() <= Tileset.TILESET_LAST_TERRAIN.value();
    }

    public static Segment<Tileset> allTerrainTilesets() {
        return Segment.of(Tileset.TILESET_FIRST_TERRAIN, Tileset.TILESET_LAST_TERRAIN);
    }

    //----- (0x47EE49)
    /**
     * @param tileset                       Tileset to get walk/run sound for.
     * @param isRunning                     Run flag.
     * @return                              Sound id to use.
     */
    public static SoundId walkSoundForTileset(Tileset tileset, boolean isRunning) {
        return switch (tileset) {
            case TILESET_INVALID -> isRunning ? SoundId.SOUND_RunDirt : SoundId.SOUND_WalkDirt;
            case TILESET_GRASS -> isRunning ? SoundId.SOUND_RunGrass : SoundId.SOUND_WalkGrass;
            case TILESET_SNOW -> isRunning ? SoundId.SOUND_RunSnow : SoundId.SOUND_WalkSnow;
            case TILESET_DESERT -> isRunning ? SoundId.SOUND_RunDesert : SoundId.SOUND_WalkDesert;
            case TILESET_DIRT -> isRunning ? SoundId.SOUND_RunDirt : SoundId.SOUND_WalkDirt; // Water sounds were used.
            case TILESET_WATER -> isRunning ? SoundId.SOUND_RunWater : SoundId.SOUND_WalkWater; // Dirt sounds were used.
            case TILESET_BADLANDS -> isRunning ? SoundId.SOUND_RunBadlands : SoundId.SOUND_WalkBadlands;
            case TILESET_SWAMP -> isRunning ? SoundId.SOUND_RunSwamp : SoundId.SOUND_WalkSwamp;
            case TILESET_COBBLE_ROAD -> isRunning ? SoundId.SOUND_RunRoad : SoundId.SOUND_WalkRoad;
            default -> {
                assert false;
                yield isRunning ? SoundId.SOUND_RunDirt : SoundId.SOUND_WalkDirt;
            }
        };
    }

    public static int foodRequiredForTileset(Tileset tileset) {
        return switch (tileset) {
            case TILESET_GRASS -> 1;
            case TILESET_SNOW, TILESET_SWAMP -> 3;
            case TILESET_BADLANDS -> 4;
            case TILESET_DESERT -> 5;
            default -> 2;
        };
    }

    //
    // Direction
    //

    public static List<Direction> allDirections() {
        return allDirections_result;
    }

    public static Vec2i offsetForDirection(Direction direction) {
        return switch (direction) {
            case DIRECTION_N -> new Vec2i(0, -1);
            case DIRECTION_S -> new Vec2i(0, 1);
            case DIRECTION_E -> new Vec2i(1, 0);
            case DIRECTION_W -> new Vec2i(-1, 0);
            case DIRECTION_NE -> new Vec2i(1, -1);
            case DIRECTION_NW -> new Vec2i(-1, -1);
            case DIRECTION_SE -> new Vec2i(1, 1);
            case DIRECTION_SW -> new Vec2i(-1, 1);
            case DIRECTION_NONE -> new Vec2i(0, 0);
        };
    }

    public static TileVariant tileVariantForTransitionDirections(Flags<Direction> directions) {
        // First we need to canonize the directions a bit.
        if (directions.has(DIRECTION_N))
            directions = directions.without(Flags.of(DIRECTION_NE, DIRECTION_NW));
        if (directions.has(DIRECTION_S))
            directions = directions.without(Flags.of(DIRECTION_SE, DIRECTION_SW));
        if (directions.has(DIRECTION_E))
            directions = directions.without(Flags.of(DIRECTION_NE, DIRECTION_SE));
        if (directions.has(DIRECTION_W))
            directions = directions.without(Flags.of(DIRECTION_NW, DIRECTION_SW));

        // Then map. Value should always exist.
        TileVariant result = tileVariantByTransitionDirections.get(directions);
        assert result != null;
        return result;
    }
}
