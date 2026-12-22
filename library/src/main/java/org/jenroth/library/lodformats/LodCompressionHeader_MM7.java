package org.jenroth.library.lodformats;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class LodCompressionHeader_MM7 extends LodPayloadHeader {
    public static final int SIZE = 16;

    public long version; // Always 91969.
    public byte[] signature = new byte[4]; // Always "mvii".

    public static LodCompressionHeader_MM7 read(BinaryReader reader) {
        LodCompressionHeader_MM7 result = new LodCompressionHeader_MM7();
        result.version = reader.u32();
        result.signature = reader.bytes(4);
        result.dataSize = reader.u32();
        result.decompressedSize = reader.u32(); // Size of the decompressed data, 0 if data is not compressed.
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert signature.length == 4;
        writer.u32(version);
        writer.bytes(signature);
        writer.u32(dataSize);
        writer.u32(decompressedSize);
    }
}
