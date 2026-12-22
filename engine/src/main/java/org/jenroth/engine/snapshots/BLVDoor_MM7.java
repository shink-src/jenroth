package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class BLVDoor_MM7 implements BinaryWritable {
    public static final int SIZE = 0x50;

    public int attributes;
    public int doorId;
    public int timeSinceTriggered;
    public Vec3i direction = new Vec3i();
    public int moveLength;
    public int openSpeed;
    public int closeSpeed;
    public Pointer_MM7 vertexIds = new Pointer_MM7();
    public Pointer_MM7 faceIds = new Pointer_MM7();
    public Pointer_MM7 sectorIds = new Pointer_MM7();
    public Pointer_MM7 deltaUs = new Pointer_MM7();
    public Pointer_MM7 deltaVs = new Pointer_MM7();
    public Pointer_MM7 xOffsets = new Pointer_MM7();
    public Pointer_MM7 yOffsets = new Pointer_MM7();
    public Pointer_MM7 zOffsets = new Pointer_MM7();
    public int numVertices;
    public int numFaces;
    public int numSectors;
    public int numOffsets;
    public int state;
    public short _pad;

    public static BLVDoor_MM7 read(BinaryReader reader) {
        BLVDoor_MM7 result = new BLVDoor_MM7();
        result.attributes = reader.i32();
        result.doorId = reader.i32();
        result.timeSinceTriggered = reader.i32();
        result.direction = reader.vec3i();
        result.moveLength = reader.i32();
        result.openSpeed = reader.i32();
        result.closeSpeed = reader.i32();
        result.vertexIds = Pointer_MM7.read(reader);
        result.faceIds = Pointer_MM7.read(reader);
        result.sectorIds = Pointer_MM7.read(reader);
        result.deltaUs = Pointer_MM7.read(reader);
        result.deltaVs = Pointer_MM7.read(reader);
        result.xOffsets = Pointer_MM7.read(reader);
        result.yOffsets = Pointer_MM7.read(reader);
        result.zOffsets = Pointer_MM7.read(reader);
        result.numVertices = reader.u16();
        result.numFaces = reader.u16();
        result.numSectors = reader.u16();
        result.numOffsets = reader.u16();
        result.state = reader.u16();
        result._pad = reader.i16();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(attributes);
        writer.i32(doorId);
        writer.i32(timeSinceTriggered);
        writer.vec3i(direction);
        writer.i32(moveLength);
        writer.i32(openSpeed);
        writer.i32(closeSpeed);
        vertexIds.write(writer);
        faceIds.write(writer);
        sectorIds.write(writer);
        deltaUs.write(writer);
        deltaVs.write(writer);
        xOffsets.write(writer);
        yOffsets.write(writer);
        zOffsets.write(writer);
        writer.u16(numVertices);
        writer.u16(numFaces);
        writer.u16(numSectors);
        writer.u16(numOffsets);
        writer.u16(state);
        writer.i16(_pad);
    }
}
