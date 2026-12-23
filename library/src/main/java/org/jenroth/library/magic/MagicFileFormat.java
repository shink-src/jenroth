package org.jenroth.library.magic;

import org.jenroth.utility.IntEnum;

public enum MagicFileFormat implements IntEnum {
    MAGIC_UNRECOGNIZED(0),
    MAGIC_LOD(1),
    MAGIC_LOD_COMPRESSED_DATA_MM6(2),
    MAGIC_LOD_COMPRESSED_DATA_MM7(3),
    MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM6(4),
    MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM8(5),
    MAGIC_LOD_IMAGE_MM6(6),
    MAGIC_LOD_IMAGE_MM8(7),
    MAGIC_LOD_PALETTE_MM6(8),
    MAGIC_LOD_SPRITE_MM6(9),
    MAGIC_LOD_FONT_MM6(10),
    MAGIC_LOD_FONT_MM6_COMPACT(11),
    MAGIC_VID(12),
    MAGIC_SND(13),
    MAGIC_PNG(14),
    MAGIC_PCX(15),
    MAGIC_WAV(16),
    MAGIC_SMK(17),
    MAGIC_BIK(18);

    private final int value;

    MagicFileFormat(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }
}
