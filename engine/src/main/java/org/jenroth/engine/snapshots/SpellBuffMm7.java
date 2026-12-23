package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class SpellBuffMm7 implements BinaryWritable {
    public static final int SIZE = 0x10;

    public long expireTime;
    public int power;
    public int skillMastery;
    public int overlayId;
    public int caster;
    public int isGM;

    public static SpellBuffMm7 read(BinaryReader reader) {
        SpellBuffMm7 result = new SpellBuffMm7();
        result.expireTime = reader.i64();
        result.power = reader.u16();
        result.skillMastery = reader.u16();
        result.overlayId = reader.u16();
        result.caster = reader.u8();
        result.isGM = reader.u8();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i64(expireTime);
        writer.u16(power);
        writer.u16(skillMastery);
        writer.u16(overlayId);
        writer.u8(caster);
        writer.u8(isGM);
    }
}
