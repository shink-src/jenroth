package org.jenroth.library.lod;

import org.jenroth.utility.IntEnum;

public enum LodOpenFlag implements IntEnum {
    LOD_ALLOW_DUPLICATES(0x1); // Allow duplicate entries, read only the 1st one.

    private final int value;

    LodOpenFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
