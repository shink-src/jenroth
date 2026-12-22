package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public class SoundInfo_MM6 implements BinaryWritable {
    public static final int SIZE = 112;

    public byte[] name = new byte[32]; // File name in audio.snd.
    public int soundId;
    public int type;
    public int flags;
    // Vanilla's runtime sample pointers, always 0 in MM7 data. 0 is the WAV from
    // audio.snd, the rest point into the static per-character spell sound buffers:
    //   1-4    quick spell cast sound of party member 1-4.
    //   5-8    quick spell impact sound of party member 1-4.
    //   9-12   wand cast sound of party member 1-4.
    //   13-16  wand impact sound of party member 1-4.
    // Cast sounds use rows 1-4 and 9-12, impact sounds use rows 5-8 and 13-16, so
    // no sound uses all rows.
    //
    // Why are cache pointers here? Vanilla frees slot 0 of a non-system sound as
    // soon as it stops playing, so the party's own quick spell and wand sounds are
    // kept resident in static per-member buffers and played from these slots. Every
    // slot of a sound points at a copy of the same sample, slot N at the copy in
    // the buffer of the member who owns row N. The owner matters because each
    // buffer is overwritten when its member changes quick spell or wand, so a
    // caster plays from its own member's slot, the one copy it knows is current,
    // and stale slots left behind in other sounds are never read.
    public int[] soundData = new int[17];

    public static SoundInfo_MM6 read(BinaryReader reader) {
        SoundInfo_MM6 result = new SoundInfo_MM6();
        result.readFields(reader);
        return result;
    }

    protected void readFields(BinaryReader reader) {
        this.name = reader.bytes(32);
        this.soundId = reader.i32();
        this.type = reader.i32();
        this.flags = reader.i32();
        this.soundData = reader.i32Array(17);
    }

    @Override
    public void write(BinaryWriter writer) {
        writeFields(writer);
    }

    protected void writeFields(BinaryWriter writer) {
        assert name.length == 32;
        writer.bytes(name);
        writer.i32(soundId);
        writer.i32(type);
        writer.i32(flags);
        assert soundData.length == 17;
        writer.i32Array(soundData);
    }
}
