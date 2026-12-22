package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVFaceExtra_MM7 implements BinaryWritable {
    public static final int SIZE = 36;

    public short field_0;
    public short field_2;
    public short field_4;
    public short field_6;
    public short field_8;
    public short field_A;
    public short face_id;
    public int uAdditionalBitmapID;
    public short field_10;
    public short field_12;
    public short sTextureDeltaU;
    public short sTextureDeltaV;
    public short sCogNumber;
    public int uEventID;
    public short field_1C;
    public short field_1E;
    public short field_20;
    public short field_22;

    public static BLVFaceExtra_MM7 read(BinaryReader reader) {
        BLVFaceExtra_MM7 result = new BLVFaceExtra_MM7();
        result.field_0 = reader.i16();
        result.field_2 = reader.i16();
        result.field_4 = reader.i16();
        result.field_6 = reader.i16();
        result.field_8 = reader.i16();
        result.field_A = reader.i16();
        result.face_id = reader.i16();
        result.uAdditionalBitmapID = reader.u16();
        result.field_10 = reader.i16();
        result.field_12 = reader.i16();
        result.sTextureDeltaU = reader.i16();
        result.sTextureDeltaV = reader.i16();
        result.sCogNumber = reader.i16();
        result.uEventID = reader.u16();
        result.field_1C = reader.i16();
        result.field_1E = reader.i16();
        result.field_20 = reader.i16();
        result.field_22 = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i16(field_0);
        writer.i16(field_2);
        writer.i16(field_4);
        writer.i16(field_6);
        writer.i16(field_8);
        writer.i16(field_A);
        writer.i16(face_id);
        writer.u16(uAdditionalBitmapID);
        writer.i16(field_10);
        writer.i16(field_12);
        writer.i16(sTextureDeltaU);
        writer.i16(sTextureDeltaV);
        writer.i16(sCogNumber);
        writer.u16(uEventID);
        writer.i16(field_1C);
        writer.i16(field_1E);
        writer.i16(field_20);
        writer.i16(field_22);
    }
}
