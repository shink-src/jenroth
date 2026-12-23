package org.jenroth.library.lod;

import org.jenroth.library.serialization.CaseSensitivity;
import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum LodVersion implements IntEnum {
    LOD_VERSION_MM6(0),
    LOD_VERSION_MM6_GAME(1),
    LOD_VERSION_MM7(2),
    LOD_VERSION_MM8(3);

    public static final EnumSerializer<LodVersion> SERIALIZER =
            EnumSerializer.builder(LodVersion.class, CaseSensitivity.CASE_SENSITIVE)
                    .add(LOD_VERSION_MM6, "MMVI")
                    .add(LOD_VERSION_MM6_GAME, "GameMMVI")
                    .add(LOD_VERSION_MM7, "MMVII")
                    .add(LOD_VERSION_MM8, "MMVIII")
                    .register();

    private final int value;

    LodVersion(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
