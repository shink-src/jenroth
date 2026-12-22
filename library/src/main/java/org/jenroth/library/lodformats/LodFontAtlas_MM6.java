package org.jenroth.library.lodformats;

import java.util.Arrays;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LodFontAtlas_MM6 implements BinaryWritable {
    public static final int SIZE = 4096;

    public final LodFontMetrics_MM6[] metrics = new LodFontMetrics_MM6[256];
    public final long[] offsets = new long[256];

    public LodFontAtlas_MM6() {
        Arrays.fill(metrics, new LodFontMetrics_MM6(0, 0, 0));
    }

    public static LodFontAtlas_MM6 read(BinaryReader reader) {
        LodFontAtlas_MM6 result = new LodFontAtlas_MM6();
        reader.array(result.metrics, LodFontMetrics_MM6::read);
        for (int i = 0; i < result.offsets.length; i++)
            result.offsets[i] = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        for (LodFontMetrics_MM6 entry : metrics)
            entry.write(writer);
        for (long offset : offsets)
            writer.u32(offset);
    }
}
