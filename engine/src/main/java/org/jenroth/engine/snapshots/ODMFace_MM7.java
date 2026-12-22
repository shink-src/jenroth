package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class ODMFace_MM7 implements BinaryWritable {
    public static final int SIZE = 308;

    public Planei_MM7 facePlane = new Planei_MM7();
    public int zCalc1; // Fixpoint face plane zcalc values. We recalculate these on load from face plane equation.
    public int zCalc2;
    public int zCalc3;
    public int attributes;
    public short[] vertexIds = new short[20];
    public short[] textureUs = new short[20];
    public short[] textureVs = new short[20];
    public short[] xInterceptDisplacements = new short[20];
    public short[] yInterceptDisplacements = new short[20];
    public short[] zInterceptDisplacements = new short[20];
    public short textureId;
    public short textureDeltaU;
    public short textureDeltaV;
    public BBoxs_MM7 boundingBox = new BBoxs_MM7();
    public short cogNumber; // Used to identify vertices by this number. Why "cog"? No idea.
    public short eventId;
    public short eventTriggerType; // Always 0 in MM7, unused in Jenroth.
    public byte field_128;
    public byte field_129;
    public int gradientVertex1; // Not sure what these are, unused in Jenroth.
    public int gradientVertex2;
    public int gradientVertex3;
    public int gradientVertex4;
    public int numVertices;
    public int polygonType;
    // Is in [0, 24] in MM7 data, unused in Jenroth.
    // TODO(captainurist): What is this? Could be minimum shade?
    public int shadeType;
    public int visible; // Always 0 in MM7 data, unused in Jenroth.
    public byte field_132;
    public byte field_133;

    public static ODMFace_MM7 read(BinaryReader reader) {
        ODMFace_MM7 result = new ODMFace_MM7();
        result.facePlane = Planei_MM7.read(reader);
        result.zCalc1 = reader.i32();
        result.zCalc2 = reader.i32();
        result.zCalc3 = reader.i32();
        result.attributes = reader.i32();
        result.vertexIds = reader.i16Array(20);
        result.textureUs = reader.i16Array(20);
        result.textureVs = reader.i16Array(20);
        result.xInterceptDisplacements = reader.i16Array(20);
        result.yInterceptDisplacements = reader.i16Array(20);
        result.zInterceptDisplacements = reader.i16Array(20);
        result.textureId = reader.i16();
        result.textureDeltaU = reader.i16();
        result.textureDeltaV = reader.i16();
        result.boundingBox = BBoxs_MM7.read(reader);
        result.cogNumber = reader.i16();
        result.eventId = reader.i16();
        result.eventTriggerType = reader.i16();
        result.field_128 = reader.i8();
        result.field_129 = reader.i8();
        result.gradientVertex1 = reader.u8();
        result.gradientVertex2 = reader.u8();
        result.gradientVertex3 = reader.u8();
        result.gradientVertex4 = reader.u8();
        result.numVertices = reader.u8();
        result.polygonType = reader.u8();
        result.shadeType = reader.u8();
        result.visible = reader.u8();
        result.field_132 = reader.i8();
        result.field_133 = reader.i8();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        facePlane.write(writer);
        writer.i32(zCalc1);
        writer.i32(zCalc2);
        writer.i32(zCalc3);
        writer.i32(attributes);
        assert vertexIds.length == 20;
        writer.i16Array(vertexIds);
        assert textureUs.length == 20;
        writer.i16Array(textureUs);
        assert textureVs.length == 20;
        writer.i16Array(textureVs);
        assert xInterceptDisplacements.length == 20;
        writer.i16Array(xInterceptDisplacements);
        assert yInterceptDisplacements.length == 20;
        writer.i16Array(yInterceptDisplacements);
        assert zInterceptDisplacements.length == 20;
        writer.i16Array(zInterceptDisplacements);
        writer.i16(textureId);
        writer.i16(textureDeltaU);
        writer.i16(textureDeltaV);
        boundingBox.write(writer);
        writer.i16(cogNumber);
        writer.i16(eventId);
        writer.i16(eventTriggerType);
        writer.i8(field_128);
        writer.i8(field_129);
        writer.u8(gradientVertex1);
        writer.u8(gradientVertex2);
        writer.u8(gradientVertex3);
        writer.u8(gradientVertex4);
        writer.u8(numVertices);
        writer.u8(polygonType);
        writer.u8(shadeType);
        writer.u8(visible);
        writer.i8(field_132);
        writer.i8(field_133);
    }
}
