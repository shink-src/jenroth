package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWriter;

public final class SoundInfo_MM7 extends SoundInfo_MM6 {
    public static final int SIZE = 120;

    public int sound3dId; // Always 0 in MM7 data.
    public int decompressed; // Always 0 in MM7 data.

    public static SoundInfo_MM7 read(BinaryReader reader) {
        SoundInfo_MM7 result = new SoundInfo_MM7();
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
