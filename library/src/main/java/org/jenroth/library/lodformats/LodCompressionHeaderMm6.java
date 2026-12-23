package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class LodCompressionHeaderMm6 extends LodPayloadHeader {
    public static final int SIZE = 8;

    public static LodCompressionHeaderMm6 read(BinaryReader reader) {
        LodCompressionHeaderMm6 result = new LodCompressionHeaderMm6();
        result.dataSize = reader.u32();
        result.decompressedSize = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.u32(dataSize);
        writer.u32(decompressedSize);
    }
}
