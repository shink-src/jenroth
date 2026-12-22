package org.jenroth.library.lod;

import org.jenroth.utility.IntEnum;

public enum LodOpenFlag implements IntEnum {
    LOD_ALLOW_DUPLICATES(0x1); // Allow duplicate entries, read only the 1st one.

    private final int _value;

    LodOpenFlag(int value) {
        _value = value;
    }

    @Override
    public int value() {
        return _value;
    }
}
