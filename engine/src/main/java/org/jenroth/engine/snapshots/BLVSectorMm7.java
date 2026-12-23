package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class BLVSectorMm7 implements BinaryWritable {
    public static final int SIZE = 0x74;

    public int flags;
    public int numFloors;
    public short _pad0;
    public PointerMm7 floors = new PointerMm7();
    public int numWalls;
    public short _pad1;
    public PointerMm7 walls = new PointerMm7();
    public int numCeilings;
    public short _pad2;
    public PointerMm7 ceilings = new PointerMm7();
    public int numFluids; // Always 0 in MM7, not used by the engine.
    public short _pad3;
    public PointerMm7 fluids = new PointerMm7();
    public short numPortals;
    public short _pad4;
    public PointerMm7 portals = new PointerMm7();
    public int numFaces;
    public int numNonBspFaces;
    public PointerMm7 faceIds = new PointerMm7();
    // Always 0 in MM7, not used by the engine.
    // TODO(captainurist): I feel this was supposed to be named numConvexFaces?
    public int numCylinderFaces;
    public short _pad5;
    public PointerMm7 cylinderFaces = new PointerMm7();
    public int numCogs; // Always 0 in MM7, not used by the engine.
    public short _pad6;
    public PointerMm7 cogs = new PointerMm7();
    public int numDecorations;
    public short _pad7;
    public PointerMm7 decorationIds = new PointerMm7();
    public int numMarkers; // Always 0 in MM7, not used by the engine.
    public short _pad8;
    public PointerMm7 markers = new PointerMm7();
    public int numLights;
    public short _pad9;
    public PointerMm7 lights = new PointerMm7();
    public short waterLevel; // Always -30000 in MM7, not used by the engine.
    public short mistLevel; // Always 0 in MM7, not used by the engine.
    public short lightDistanceMultiplier; // Always 0 in MM7, not used by the engine.
    public short minAmbientLightLevel;
    public short firstBspNode;
    public short exitTag; // Always 0 in MM7, not used by the engine.
    public BBoxsMm7 boundingBox = new BBoxsMm7();

    public static BLVSectorMm7 read(BinaryReader reader) {
        BLVSectorMm7 result = new BLVSectorMm7();
        result.flags = reader.i32();
        result.numFloors = reader.u16();
        result._pad0 = reader.i16();
        result.floors = PointerMm7.read(reader);
        result.numWalls = reader.u16();
        result._pad1 = reader.i16();
        result.walls = PointerMm7.read(reader);
        result.numCeilings = reader.u16();
        result._pad2 = reader.i16();
        result.ceilings = PointerMm7.read(reader);
        result.numFluids = reader.u16();
        result._pad3 = reader.i16();
        result.fluids = PointerMm7.read(reader);
        result.numPortals = reader.i16();
        result._pad4 = reader.i16();
        result.portals = PointerMm7.read(reader);
        result.numFaces = reader.u16();
        result.numNonBspFaces = reader.u16();
        result.faceIds = PointerMm7.read(reader);
        result.numCylinderFaces = reader.u16();
        result._pad5 = reader.i16();
        result.cylinderFaces = PointerMm7.read(reader);
        result.numCogs = reader.u16();
        result._pad6 = reader.i16();
        result.cogs = PointerMm7.read(reader);
        result.numDecorations = reader.u16();
        result._pad7 = reader.i16();
        result.decorationIds = PointerMm7.read(reader);
        result.numMarkers = reader.u16();
        result._pad8 = reader.i16();
        result.markers = PointerMm7.read(reader);
        result.numLights = reader.u16();
        result._pad9 = reader.i16();
        result.lights = PointerMm7.read(reader);
        result.waterLevel = reader.i16();
        result.mistLevel = reader.i16();
        result.lightDistanceMultiplier = reader.i16();
        result.minAmbientLightLevel = reader.i16();
        result.firstBspNode = reader.i16();
        result.exitTag = reader.i16();
        result.boundingBox = BBoxsMm7.read(reader);
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(flags);
        writer.u16(numFloors);
        writer.i16(_pad0);
        floors.write(writer);
        writer.u16(numWalls);
        writer.i16(_pad1);
        walls.write(writer);
        writer.u16(numCeilings);
        writer.i16(_pad2);
        ceilings.write(writer);
        writer.u16(numFluids);
        writer.i16(_pad3);
        fluids.write(writer);
        writer.i16(numPortals);
        writer.i16(_pad4);
        portals.write(writer);
        writer.u16(numFaces);
        writer.u16(numNonBspFaces);
        faceIds.write(writer);
        writer.u16(numCylinderFaces);
        writer.i16(_pad5);
        cylinderFaces.write(writer);
        writer.u16(numCogs);
        writer.i16(_pad6);
        cogs.write(writer);
        writer.u16(numDecorations);
        writer.i16(_pad7);
        decorationIds.write(writer);
        writer.u16(numMarkers);
        writer.i16(_pad8);
        markers.write(writer);
        writer.u16(numLights);
        writer.i16(_pad9);
        lights.write(writer);
        writer.i16(waterLevel);
        writer.i16(mistLevel);
        writer.i16(lightDistanceMultiplier);
        writer.i16(minAmbientLightLevel);
        writer.i16(firstBspNode);
        writer.i16(exitTag);
        boundingBox.write(writer);
    }
}
