package org.jenroth.library.magic;

import static org.jenroth.library.magic.MagicFileFormat.*;

import java.nio.charset.StandardCharsets;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.Png;
import org.jenroth.library.lod.Lod;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.snd.Snd;
import org.jenroth.library.vid.Vid;
import org.jenroth.utility.memory.Blob;

public final class Magic {
    private Magic() {}

    public static MagicFileFormat magic(Blob data) {
        if (Lod.detect(data))
            return MAGIC_LOD;
        if (LodFormats.detectCompressedDataMm7(data))
            return MAGIC_LOD_COMPRESSED_DATA_MM7;
        if (LodFormats.detectCompressedDataMm6(data))
            return MAGIC_LOD_COMPRESSED_DATA_MM6;
        if (LodFormats.detectCompressedPseudoImageMm6(data))
            return MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM6;
        if (LodFormats.detectCompressedPseudoImageMm8(data))
            return MAGIC_LOD_COMPRESSED_PSEUDO_IMAGE_MM8;
        if (LodFormats.detectImageMm6(data))
            return MAGIC_LOD_IMAGE_MM6;
        if (LodFormats.detectImageMm8(data))
            return MAGIC_LOD_IMAGE_MM8;
        if (LodFormats.detectPaletteMm6(data))
            return MAGIC_LOD_PALETTE_MM6;
        if (LodFormats.detectSpriteMm6(data))
            return MAGIC_LOD_SPRITE_MM6;
        if (LodFormats.detectFontMm6(data))
            return MAGIC_LOD_FONT_MM6;
        if (LodFormats.detectFontMm6Compact(data))
            return MAGIC_LOD_FONT_MM6_COMPACT;
        if (Vid.detect(data))
            return MAGIC_VID;
        if (Snd.detect(data))
            return MAGIC_SND;
        if (Png.detect(data))
            return MAGIC_PNG;
        if (Pcx.detect(data))
            return MAGIC_PCX;
        if (detectWav(data))
            return MAGIC_WAV;
        if (detectSmk(data))
            return MAGIC_SMK;
        if (detectBik(data))
            return MAGIC_BIK;
        return MAGIC_UNRECOGNIZED;
    }

    private static String fourcc(byte[] bytes) {
        return new String(bytes, StandardCharsets.ISO_8859_1);
    }

    private static boolean detectWav(Blob data) {
        if (data.size() < 12)
            return false; // Need at least the RIFF header (12 bytes): "RIFF" + ChunkSize + "WAVE".

        BinaryReader reader = BinaryReader.of(data);
        String riff = fourcc(reader.bytes(4));
        long chunkSize = reader.u32();
        String form = fourcc(reader.bytes(4));

        if (!form.equals("WAVE"))
            return false;

        return switch (riff) {
            case "RIFF" -> chunkSize == data.size() - 8;
            case "RIFX" -> Integer.toUnsignedLong(Integer.reverseBytes((int) chunkSize)) == data.size() - 8; // BE RIFF.
            case "RF64" -> chunkSize == 0xFFFFFFFFL; // 64-bit RIFF (little-endian), root ChunkSize must be 0xFFFFFFFF.
            default -> false; // Fourcc mismatch.
        };
    }

    private static boolean detectSmk(Blob data) {
        if (data.size() < 104)
            return false; // Smacker header is 104 bytes.

        BinaryReader reader = BinaryReader.of(data);
        String signature = fourcc(reader.bytes(4));
        long width = reader.u32();
        long height = reader.u32();

        return (signature.equals("SMK2") || signature.equals("SMK4")) && width > 0 && height > 0;
    }

    private static boolean detectBik(Blob data) {
        if (data.size() < 44)
            return false; // Bink header is 44 bytes.

        BinaryReader reader = BinaryReader.of(data);
        String signature = fourcc(reader.bytes(4));
        long size = reader.u32();

        String prefix = signature.substring(0, 3);
        char version = signature.charAt(3);
        boolean isBink1 = prefix.equals("BIK") && "bfghik".indexOf(version) >= 0; // Version letters FFmpeg accepts.
        boolean isBink2 = prefix.equals("KB2") && "adfghijk".indexOf(version) >= 0;
        return (isBink1 || isBink2) && size == data.size() - 8;
    }
}
