package org.jenroth.engine;

import static org.jenroth.engine.MapId.MAP_ARENA;
import static org.jenroth.engine.MapId.MAP_CELESTE;
import static org.jenroth.engine.MapId.MAP_DRAGON_CAVES;
import static org.jenroth.engine.MapId.MAP_EMERALD_ISLAND;
import static org.jenroth.engine.MapId.MAP_LINCOLN;
import static org.jenroth.engine.MapId.MAP_PIT;
import static org.jenroth.engine.MapId.MAP_SHOALS;

import org.jenroth.utility.Segment;

public final class MapEnumFunctions {
    private MapEnumFunctions() {
    }

    /** Is map an outdoor map? */
    public static boolean isMapOutdoor(MapId mapid) {
        return mapid.value() >= MAP_EMERALD_ISLAND.value() && mapid.value() <= MAP_SHOALS.value()
                && mapid != MAP_PIT && mapid != MAP_CELESTE;
    }

    /** Is map an indoor map? */
    public static boolean isMapIndoor(MapId mapid) {
        return (mapid.value() >= MAP_DRAGON_CAVES.value() && mapid.value() <= MAP_ARENA.value())
                || mapid == MAP_PIT || mapid == MAP_CELESTE;
    }

    /** Is map an outdoor underwater map (requires wetsuit etc.)? */
    public static boolean isMapUnderwater(MapId mapid) {
        return mapid == MAP_SHOALS;
    }

    /** Is hirelings interactions are forbidden on this map? */
    public static boolean isHirelingsBlockedOnMap(MapId mapid) {
        return (mapid == MAP_SHOALS) || (mapid == MAP_LINCOLN);
    }

    public static Segment<MapId> allMaps() {
        return Segment.of(MapId.MAP_FIRST, MapId.MAP_LAST);
    }
}
