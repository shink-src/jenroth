package org.jenroth.engine.graphics;

import org.jenroth.utility.IntEnum;

public enum SectorFlag implements IntEnum {
    SECTOR_HAS_PORTALS(8),
    SECTOR_HAS_BSP(16);

    private final int value;

    SectorFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SectorFlag of(int value) {
        return IntEnum.of(SectorFlag.class, value);
    }
}
