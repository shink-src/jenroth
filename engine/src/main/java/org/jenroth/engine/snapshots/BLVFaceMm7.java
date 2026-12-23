package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVFaceMm7 implements BinaryWritable {
    public static final int SIZE = 0x60;

    public PlanefMm7 facePlane = new PlanefMm7();
    public PlaneiMm7 facePlaneOld = new PlaneiMm7();
    public int zCalc1;
    public int zCalc2;
    public int zCalc3;
    public int attributes;
    public PointerMm7 vertexIDs = new PointerMm7();
    public PointerMm7 xInterceptDisplacements = new PointerMm7();
    public PointerMm7 yInterceptDisplacements = new PointerMm7();
    public PointerMm7 zInterceptDisplacements = new PointerMm7();
    public PointerMm7 vertexUIds = new PointerMm7();
    public PointerMm7 vertexVIds = new PointerMm7();
    public int faceExtraId;
    public int bitmapId;
    public int sectorId;
    public short backSectorId;
    public BBoxsMm7 bounding = new BBoxsMm7();
    public int polygonType;
    public int numVertices;
    public short _pad;

    public static BLVFaceMm7 read(BinaryReader reader) {
        BLVFaceMm7 result = new BLVFaceMm7();
        result.facePlane = PlanefMm7.read(reader);
        result.facePlaneOld = PlaneiMm7.read(reader);
        result.zCalc1 = reader.i32();
        result.zCalc2 = reader.i32();
        result.zCalc3 = reader.i32();
        result.attributes = reader.i32();
        result.vertexIDs = PointerMm7.read(reader);
        result.xInterceptDisplacements = PointerMm7.read(reader);
        result.yInterceptDisplacements = PointerMm7.read(reader);
        result.zInterceptDisplacements = PointerMm7.read(reader);
        result.vertexUIds = PointerMm7.read(reader);
        result.vertexVIds = PointerMm7.read(reader);
        result.faceExtraId = reader.u16();
        result.bitmapId = reader.u16();
        result.sectorId = reader.u16();
        result.backSectorId = reader.i16();
        result.bounding = BBoxsMm7.read(reader);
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
