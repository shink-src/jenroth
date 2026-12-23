package org.jenroth.library.lodformats;

import java.util.Arrays;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LodFontAtlasMm6 implements BinaryWritable {
    public static final int SIZE = 4096;

    public final LodFontMetricsMm6[] metrics = new LodFontMetricsMm6[256];
    public final long[] offsets = new long[256];

    public LodFontAtlasMm6() {
        Arrays.fill(metrics, new LodFontMetricsMm6(0, 0, 0));
    }

    public static LodFontAtlasMm6 read(BinaryReader reader) {
        LodFontAtlasMm6 result = new LodFontAtlasMm6();
        reader.array(result.metrics, LodFontMetricsMm6::read);
        for (int i = 0; i < result.offsets.length; i++)
            result.offsets[i] = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        for (LodFontMetricsMm6 entry : metrics)
            entry.write(writer);
        for (long offset : offsets)
            writer.u32(offset);
    }
}
