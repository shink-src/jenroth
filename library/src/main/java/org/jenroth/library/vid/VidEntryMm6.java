package org.jenroth.library.vid;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

// Note that there is no VidHeader_MM6. Entries are just stored as a serialized vector in the VID file.
public final class VidEntryMm6 implements BinaryWritable {
    public static final int SIZE = 44;

    public byte[] name = new byte[40];
    public long offset;

    public static VidEntryMm6 read(BinaryReader reader) {
        VidEntryMm6 result = new VidEntryMm6();
        result.name = reader.bytes(40);
        result.offset = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert name.length == 40;
        writer.bytes(name);
        writer.u32(offset);
    }
}
