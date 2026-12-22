package org.jenroth.library.lod;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LodEntry_MM6 implements BinaryWritable {
    public static final int SIZE = 32;

    public byte[] name = new byte[16];
    public long dataOffset; // For a root entry offset is 0-based, otherwise it's relative to directory offset.
    public long dataSize; // For a directory this also includes the directory contents.
    public long unk_0; // Seems to be always 0.
    public int numItems; // Non-zero if this is a directory.
    public int priority; // Seems to be always 0.

    public static LodEntry_MM6 read(BinaryReader reader) {
        LodEntry_MM6 result = new LodEntry_MM6();
        result.name = reader.bytes(16);
        result.dataOffset = reader.u32();
        result.dataSize = reader.u32();
        result.unk_0 = reader.u32();
        result.numItems = reader.u16();
        result.priority = reader.u16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 16;
        writer.bytes(name);
        writer.u32(dataOffset);
        writer.u32(dataSize);
        writer.u32(unk_0);
        writer.u16(numItems);
        writer.u16(priority);
    }
}
