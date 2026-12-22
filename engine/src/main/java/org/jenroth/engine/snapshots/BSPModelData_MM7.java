package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;
import org.jenroth.library.geometry.Vec3i;

public final class BSPModelData_MM7 implements BinaryWritable {
    public static final int SIZE = 188;

    // Seems to be a unique (?) internal model name, e.g. "FireGuild_E", maybe a
    // remnant of the mapping software that was used by NWC. Not used by the engine.
    public byte[] modelName = new byte[32];
    // Sometimes different from the first model name, mainly for boats and chests.
    // Why? No idea.
    public byte[] modelName2 = new byte[32];
    // The renderer set this to 1 when it drew the model, and nothing cleared it or read
    // it back. Zero in all shipped map data.
    public int wasSeenUnused;
    public int numVertices;
    public Pointer_MM7 vertices = new Pointer_MM7();
    public int numFaces;
    public int numConvexFaces;
    public Pointer_MM7 faces = new Pointer_MM7();
    public Pointer_MM7 facesOrdering = new Pointer_MM7();
    public int numNodes;
    public Pointer_MM7 nodes = new Pointer_MM7();
    public int numDecorations;
    public int centerX; // Always 0 in MM7 data. Unused in Jenroth.
    public int centerY; // Always 0 in MM7 data. Unused in Jenroth.
    public Vec3i position = new Vec3i();
    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;
    public int otherMinX; // These are not used in Jenroth.
    public int otherMinY;
    public int otherMinZ;
    public int otherMaxX;
    public int otherMaxY;
    public int otherMaxZ;
    public Vec3i boundingCenter = new Vec3i();
    public int boundingRadius;

    public static BSPModelData_MM7 read(BinaryReader reader) {
        BSPModelData_MM7 result = new BSPModelData_MM7();
        result.modelName = reader.bytes(32);
        result.modelName2 = reader.bytes(32);
        result.wasSeenUnused = reader.i32();
        result.numVertices = reader.i32();
        result.vertices = Pointer_MM7.read(reader);
        result.numFaces = reader.i32();
        result.numConvexFaces = reader.i32();
        result.faces = Pointer_MM7.read(reader);
        result.facesOrdering = Pointer_MM7.read(reader);
        result.numNodes = reader.i32();
        result.nodes = Pointer_MM7.read(reader);
        result.numDecorations = reader.i32();
        result.centerX = reader.i32();
        result.centerY = reader.i32();
        result.position = reader.vec3i();
        result.minX = reader.i32();
        result.minY = reader.i32();
        result.minZ = reader.i32();
        result.maxX = reader.i32();
        result.maxY = reader.i32();
        result.maxZ = reader.i32();
        result.otherMinX = reader.i32();
        result.otherMinY = reader.i32();
        result.otherMinZ = reader.i32();
        result.otherMaxX = reader.i32();
        result.otherMaxY = reader.i32();
        result.otherMaxZ = reader.i32();
        result.boundingCenter = reader.vec3i();
        result.boundingRadius = reader.i32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        assert modelName.length == 32;
        writer.bytes(modelName);
        assert modelName2.length == 32;
        writer.bytes(modelName2);
        writer.i32(wasSeenUnused);
        writer.i32(numVertices);
        vertices.write(writer);
        writer.i32(numFaces);
        writer.i32(numConvexFaces);
        faces.write(writer);
        facesOrdering.write(writer);
        writer.i32(numNodes);
        nodes.write(writer);
        writer.i32(numDecorations);
        writer.i32(centerX);
        writer.i32(centerY);
        writer.vec3i(position);
        writer.i32(minX);
        writer.i32(minY);
        writer.i32(minZ);
        writer.i32(maxX);
        writer.i32(maxY);
        writer.i32(maxZ);
        writer.i32(otherMinX);
        writer.i32(otherMinY);
        writer.i32(otherMinZ);
        writer.i32(otherMaxX);
        writer.i32(otherMaxY);
        writer.i32(otherMaxZ);
        writer.vec3i(boundingCenter);
        writer.i32(boundingRadius);
    }
}
