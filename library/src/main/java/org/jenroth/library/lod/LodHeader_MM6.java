package org.jenroth.library.lod;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class LodHeader_MM6 implements BinaryWritable {
    public static final int SIZE = 256;

    public byte[] signature = new byte[4]; // File magic, "LOD\0".
    public byte[] version = new byte[80]; // LOD version, see `LodVersion`.
    public byte[] description = new byte[80]; // Textual description, not used for anything.
    public long size; // Somehow this field always equals 100.
    public long unk_0; // Always zero.
    public long numDirectories; // Number of LOD entries that immediately follow this struct, always 1 for MM LODs.
    public byte[] unk_1 = new byte[80]; // Never set/accessed so stores random garbage.

    public static LodHeader_MM6 read(BinaryReader reader) {
        LodHeader_MM6 result = new LodHeader_MM6();
        result.signature = reader.bytes(4);
        result.version = reader.bytes(80);
        result.description = reader.bytes(80);
        result.size = reader.u32();
        result.unk_0 = reader.u32();
        result.numDirectories = reader.u32();
        result.unk_1 = reader.bytes(80);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert signature.length == 4 && version.length == 80 && description.length == 80 && unk_1.length == 80;
        writer.bytes(signature);
        writer.bytes(version);
        writer.bytes(description);
        writer.u32(size);
        writer.u32(unk_0);
        writer.u32(numDirectories);
        writer.bytes(unk_1);
    }
}
