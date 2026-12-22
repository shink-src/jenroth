package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVFace_MM7 implements BinaryWritable {
    public static final int SIZE = 0x60;

    public Planef_MM7 facePlane = new Planef_MM7();
    public Planei_MM7 facePlaneOld = new Planei_MM7();
    public int zCalc1;
    public int zCalc2;
    public int zCalc3;
    public int attributes;
    public Pointer_MM7 vertexIDs = new Pointer_MM7();
    public Pointer_MM7 xInterceptDisplacements = new Pointer_MM7();
    public Pointer_MM7 yInterceptDisplacements = new Pointer_MM7();
    public Pointer_MM7 zInterceptDisplacements = new Pointer_MM7();
    public Pointer_MM7 vertexUIds = new Pointer_MM7();
    public Pointer_MM7 vertexVIds = new Pointer_MM7();
    public int faceExtraId;
    public int bitmapId;
    public int sectorId;
    public short backSectorId;
    public BBoxs_MM7 bounding = new BBoxs_MM7();
    public int polygonType;
    public int numVertices;
    public short _pad;

    public static BLVFace_MM7 read(BinaryReader reader) {
        BLVFace_MM7 result = new BLVFace_MM7();
        result.facePlane = Planef_MM7.read(reader);
        result.facePlaneOld = Planei_MM7.read(reader);
        result.zCalc1 = reader.i32();
        result.zCalc2 = reader.i32();
        result.zCalc3 = reader.i32();
        result.attributes = reader.i32();
        result.vertexIDs = Pointer_MM7.read(reader);
        result.xInterceptDisplacements = Pointer_MM7.read(reader);
        result.yInterceptDisplacements = Pointer_MM7.read(reader);
        result.zInterceptDisplacements = Pointer_MM7.read(reader);
        result.vertexUIds = Pointer_MM7.read(reader);
        result.vertexVIds = Pointer_MM7.read(reader);
        result.faceExtraId = reader.u16();
        result.bitmapId = reader.u16();
        result.sectorId = reader.u16();
        result.backSectorId = reader.i16();
        result.bounding = BBoxs_MM7.read(reader);
        result.polygonType = reader.u8();
        result.numVertices = reader.u8();
        result._pad = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        facePlane.write(writer);
        facePlaneOld.write(writer);
        writer.i32(zCalc1);
        writer.i32(zCalc2);
        writer.i32(zCalc3);
        writer.i32(attributes);
        vertexIDs.write(writer);
        xInterceptDisplacements.write(writer);
        yInterceptDisplacements.write(writer);
        zInterceptDisplacements.write(writer);
        vertexUIds.write(writer);
        vertexVIds.write(writer);
        writer.u16(faceExtraId);
        writer.u16(bitmapId);
        writer.u16(sectorId);
        writer.i16(backSectorId);
        bounding.write(writer);
        writer.u8(polygonType);
        writer.u8(numVertices);
        writer.i16(_pad);
    }
}
