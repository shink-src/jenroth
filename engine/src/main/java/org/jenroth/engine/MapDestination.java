package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.IndoorLocation.BLV_GetFloorLevel;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.ODM_GetFloorLevel;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;

import org.jenroth.engine.data.DecorationId;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.library.geometry.Vec3f;

import java.util.Optional;

/**
 * Where a script or the UI wants the party to go. Default-constructed one stays on the current map and doesn't
 * move the party.
 */
public final class MapDestination {
    private final MapId _map;
    // Both null means don't move the party.
    private final MapStartPoint _startPoint;
    private final PartyPlacement _placement;

    public MapDestination() {
        _map = MapId.MAP_INVALID;
        _startPoint = null;
        _placement = null;
    }

    /** Start points name a spot in the map being entered. */
    public MapDestination(MapId map, MapStartPoint startPoint) {
        assert map != MapId.MAP_INVALID;
        _map = map;
        _startPoint = startPoint;
        _placement = null;
    }

    public MapDestination(MapId map, PartyPlacement placement) {
        _map = map;
        _startPoint = null;
        _placement = placement;
    }

    /** MAP_INVALID means stay on the current map. */
    public MapId map() {
        return _map;
    }

    /**
     * A {@code MapStartPoint} arrival names a decoration in the map that's being entered, so this can only be called
     * once that map is loaded. A {@code PartyPlacement} arrival is already in absolute coordinates and has no such
     * requirement.
     *
     * @return                              Where the party ends up, or empty if it shouldn't be moved at all. A map
     *                                      that has no such start point decoration leaves the party where it is.
     */
    public Optional<PartyPlacement> resolvePlacement() {
        if (_placement != null)
            return Optional.of(_placement);

        if (_startPoint != null) {
            assert _map == engine._currentLoadedMapId; // The decoration we're looking for lives in the target map.
            return placementForStartPoint(_startPoint);
        }

        return Optional.empty();
    }

    private static Optional<PartyPlacement> placementForStartPoint(MapStartPoint point) {
        DecorationId decorationId = pDecorationTable.decorationId(decorationName(point));
        if (decorationId == DecorationId.DECORATION_NULL)
            return Optional.empty();

        Optional<PartyPlacement> result = Optional.empty();
        for (LevelDecoration decoration : pLevelDecorations) {
            if (decoration.uDecorationDescID != decorationId)
                continue;

            Vec3f pos = decoration.vPosition;
            float z;
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                // Spawn point in Harmondale from Barrow Downs is up in the sky, vanilla worked it around by
                // always placing the party on the ground.
                // TODO(pskelton): fix this with a data mod moving the spawn point onto the ground instead.
                z = ODM_GetFloorLevel(pos).z();
            } else {
                z = BLV_GetFloorLevel(pos, pIndoor.GetSector(pos)).z();
            }
            result = Optional.of(new PartyPlacement(new Vec3f(pos.x(), pos.y(), z), decoration._yawAngle, 0, 0));
        }

        return result;
    }

    private static String decorationName(MapStartPoint point) {
        return switch (point) {
            case MAP_START_POINT_PARTY -> "Party Start";
            case MAP_START_POINT_NORTH -> "North Start";
            case MAP_START_POINT_SOUTH -> "South Start";
            case MAP_START_POINT_EAST -> "East Start";
            case MAP_START_POINT_WEST -> "West Start";
        };
    }
}
