package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ActiveOverlay_MM7 implements BinaryWritable {
    public static final int SIZE = 0x14;

    public short field_0;
    public short indexToOverlayTable;
    public short spriteFrameTime;
    public short animLength;
    public short screenSpaceX;
    public short screenSpaceY;
    public int pid;
    public short projSize;
    public int fpDamageMod;

    public static ActiveOverlay_MM7 read(BinaryReader reader) {
        ActiveOverlay_MM7 result = new ActiveOverlay_MM7();
        result.field_0 = reader.i16();
        result.indexToOverlayTable = reader.i16();
        result.spriteFrameTime = reader.i16();
        result.animLength = reader.i16();
        result.screenSpaceX = reader.i16();
        result.screenSpaceY = reader.i16();
        result.pid = reader.u16();
        result.projSize = reader.i16();
        result.fpDamageMod = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(field_0);
        writer.i16(indexToOverlayTable);
        writer.i16(spriteFrameTime);
        writer.i16(animLength);
        writer.i16(screenSpaceX);
        writer.i16(screenSpaceY);
        writer.u16(pid);
        writer.i16(projSize);
        writer.i32(fpDamageMod);
    }
}
