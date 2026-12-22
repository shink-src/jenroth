package org.jenroth.library.magic;

public final class MagicEnumFunctions {
    private MagicEnumFunctions() {}

    public static String formatDescription(MagicFileFormat format) {
        return switch (format) {
            case MAGIC_UNRECOGNIZED -> "raw data";
            case MAGIC_LOD -> "LOD archive";
            case MAGIC_LOD_COMPRESSED_DATA_MM6 -> "LOD compressed data (MM6 format)";
            case MAGIC_LOD_COMPRESSED_DATA_MM7 -> "LOD compressed data (MM7 format)";
            case MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM6 -> "LOD compressed pseudo image (MM6 format)";
            case MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM8 -> "LOD compressed pseudo image (MM8 format)";
            case MAGIC_LOD_IMAGE_MM6 -> "LOD image (MM6 format)";
            case MAGIC_LOD_IMAGE_MM8 -> "LOD image (MM8 format)";
            case MAGIC_LOD_PALETTE_MM6 -> "LOD palette (MM6 format)";
            case MAGIC_LOD_SPRITE_MM6 -> "LOD sprite (MM6 format)";
            case MAGIC_LOD_FONT_MM6 -> "LOD font (MM6 format)";
            case MAGIC_LOD_FONT_MM6_COMPACT -> "LOD font (MM6 compact format)";
            case MAGIC_VID -> "VID archive";
            case MAGIC_SND -> "SND archive";
            case MAGIC_PNG -> "PNG image";
            case MAGIC_PCX -> "PCX image";
            case MAGIC_WAV -> "WAV file";
            case MAGIC_SMK -> "Smacker video";
            case MAGIC_BIK -> "Bink video";
        };
    }
}
