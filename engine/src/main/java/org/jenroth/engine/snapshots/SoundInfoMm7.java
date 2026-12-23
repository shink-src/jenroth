package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class SoundInfoMm7 extends SoundInfoMm6 {
    public static final int SIZE = 120;

    public int sound3dId; // Always 0 in MM7 data.
    public int decompressed; // Always 0 in MM7 data.

    public static SoundInfoMm7 read(BinaryReader reader) {
        SoundInfoMm7 result = new SoundInfoMm7();
        result.readFields(reader);
        return result;
    }

    @Override
    protected void readFields(BinaryReader reader) {
        super.readFields(reader);
        this.sound3dId = reader.i32();
        this.decompressed = reader.i32();
    }

    @Override
    protected void writeFields(BinaryWriter writer) {
        super.writeFields(writer);
        writer.i32(sound3dId);
        writer.i32(decompressed);
    }
}
