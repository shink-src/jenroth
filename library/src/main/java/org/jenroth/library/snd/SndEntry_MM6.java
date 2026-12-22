package org.jenroth.library.snd;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

// Note that there is no SndHeader_MM6. Entries are just stored as a serialized vector in the SND file.
public final class SndEntry_MM6 implements BinaryWritable {
    public static final int SIZE = 52;

    public byte[] name = new byte[40];
    public long offset;
    public long size;
    public long decompressedSize;

    public static SndEntry_MM6 read(BinaryReader reader) {
        SndEntry_MM6 result = new SndEntry_MM6();
        result.name = reader.bytes(40);
        result.offset = reader.u32();
        result.size = reader.u32();
        result.decompressedSize = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 40;
        writer.bytes(name);
        writer.u32(offset);
        writer.u32(size);
        writer.u32(decompressedSize);
    }
}
