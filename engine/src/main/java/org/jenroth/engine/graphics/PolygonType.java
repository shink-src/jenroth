package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum PolygonType implements IntEnum {
    POLYGON_Invalid(0),
    POLYGON_VerticalWall(1),
    POLYGON_unk(2),
    POLYGON_Floor(3),
    POLYGON_InBetweenFloorAndWall(4),
    POLYGON_Ceiling(5),
    POLYGON_InBetweenCeilingAndWall(6);

    private final int value;

    PolygonType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PolygonType of(int value) {
        return IntEnum.of(PolygonType.class, value);
    }
}
