package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class SpellBuff_MM7 implements BinaryWritable {
    public static final int SIZE = 0x10;

    public long expireTime;
    public int power;
    public int skillMastery;
    public int overlayId;
    public int caster;
    public int isGM;

    public static SpellBuff_MM7 read(BinaryReader reader) {
        SpellBuff_MM7 result = new SpellBuff_MM7();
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
