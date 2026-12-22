package org.jenroth.library.lod;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LodFileEntry_MM8 implements BinaryWritable {
    public static final int SIZE = 76;

    public byte[] name = new byte[64]; // Bytes after the terminating zero are garbage.
    public long dataOffset;
    public long dataSize;
    public long unk_0; // Always zero.

    public static LodFileEntry_MM8 read(BinaryReader reader) {
        LodFileEntry_MM8 result = new LodFileEntry_MM8();
        result.name = reader.bytes(64);
        result.dataOffset = reader.u32();
        result.dataSize = reader.u32();
        result.unk_0 = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 64;
        writer.bytes(name);
        writer.u32(dataOffset);
        writer.u32(dataSize);
        writer.u32(unk_0);
    }
}
