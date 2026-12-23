package org.jenroth.engine;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum MapStartPoint implements IntEnum {
    MAP_START_POINT_PARTY(0),
    MAP_START_POINT_NORTH(1),
    MAP_START_POINT_SOUTH(2),
    MAP_START_POINT_EAST(3),
    MAP_START_POINT_WEST(4);

    public static final EnumSerializer<MapStartPoint> SERIALIZER =
            EnumSerializer.builder(MapStartPoint.class, CASE_SENSITIVE)
                .add(MAP_START_POINT_PARTY, "Party Start")
                .add(MAP_START_POINT_NORTH, "North Start")
                .add(MAP_START_POINT_SOUTH, "South Start")
                .add(MAP_START_POINT_EAST, "East Start")
                .add(MAP_START_POINT_WEST, "West Start")
                .register();

    private final int value;

    MapStartPoint(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static MapStartPoint of(int value) {
        return IntEnum.of(MapStartPoint.class, value);
    }
}
