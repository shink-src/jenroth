package org.jenroth.library.lodformats;

public final class LodFormatSnapshots {
    private LodFormatSnapshots() {}

    public static LodFontHeader_MM6 snapshot(LodFontHeader src) {
        LodFontHeader_MM6 result = new LodFontHeader_MM6();
        result.firstChar = src.firstChar() & 0xFF;
        result.lastChar = src.lastChar() & 0xFF;
        result.field_3 = 8; // Meaning unknown, 8 in every font of MM6, MM7 and MM8.
        result.height = src.fontHeight() & 0xFF;
        return result;
    }

    public static LodFontHeader reconstruct(LodFontHeader_MM6 src) {
        return new LodFontHeader(src.firstChar, src.lastChar, src.height);
    }

    public static LodFontMetrics_MM6 snapshot(LodFontMetrics src) {
        return new LodFontMetrics_MM6(src.leftSpacing(), src.width(), src.rightSpacing());
    }

    public static LodFontMetrics reconstruct(LodFontMetrics_MM6 src) {
        return new LodFontMetrics(src.leftSpacing(), src.width(), src.rightSpacing());
    }

    public static void snapshot(LodFontAtlas src, LodFontAtlas_MM6 dst) {
        for (int i = 0; i < 256; i++) {
            dst.metrics[i] = snapshot(src.metrics[i]);
            dst.offsets[i] = Integer.toUnsignedLong(src.offsets[i]);
        }
    }

    public static void reconstruct(LodFontAtlas_MM6 src, LodFontAtlas dst) {
        for (int i = 0; i < 256; i++) {
            dst.metrics[i] = reconstruct(src.metrics[i]);
            dst.offsets[i] = (int) src.offsets[i];
        }
    }

    public static void snapshot(LodFontAtlas src, LodFontAtlas_MM6Compact dst) {
        for (int i = 0; i < 256; i++) {
            LodFontMetrics metrics = src.metrics[i];

            // The compact atlas only stores widths.
            assert metrics.leftSpacing() == 0 && metrics.rightSpacing() == 0 && metrics.width() <= 255;
            dst.widths[i] = metrics.width() & 0xFF;
            dst.offsets[i] = Integer.toUnsignedLong(src.offsets[i]);
        }
    }

    public static void reconstruct(LodFontAtlas_MM6Compact src, LodFontAtlas dst) {
        for (int i = 0; i < 256; i++) {
            dst.metrics[i] = new LodFontMetrics(0, src.widths[i], 0);
            dst.offsets[i] = (int) src.offsets[i];
        }
    }
}
