package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum LocationFlag implements IntEnum {
    LocationNone(0x0),
    LocationIndoors(0x1),
    LocationBuildings(0x2),
    LocationTerrain(0x4);

    private final int value;
    LocationFlag(int value) { this.value = value; }
    @Override public int value() { return value; }

    public static LocationFlag of(int value) { return IntEnum.of(LocationFlag.class, value); }
}
