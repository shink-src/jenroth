package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.geometry.Vec3s;

/**
 * Contents of a `.blv` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class IndoorLocation_MM7 {
    public BLVHeader_MM7 header = new BLVHeader_MM7();
    public ArrayList<Vec3s> vertices = new ArrayList<>();
    public ArrayList<BLVFace_MM7> faces = new ArrayList<>();
    public short[] faceData = new short[0];
    public ArrayList<byte[]> faceTextures = new ArrayList<>(); // char[10] each.
    public ArrayList<BLVFaceExtra_MM7> faceExtras = new ArrayList<>();
    public ArrayList<byte[]> faceExtraTextures = new ArrayList<>(); // char[10] each.
    public ArrayList<BLVSector_MM7> sectors = new ArrayList<>();
    public int[] sectorData = new int[0];
    public int[] sectorLightData = new int[0];
    public long doorCount;
    public ArrayList<LevelDecoration_MM7> decorations = new ArrayList<>();
    public ArrayList<byte[]> decorationNames = new ArrayList<>(); // char[32] each.
    public ArrayList<BLVLight_MM7> lights = new ArrayList<>();
    public ArrayList<BSPNode_MM7> bspNodes = new ArrayList<>();
    public ArrayList<SpawnPoint_MM7> spawnPoints = new ArrayList<>();
    public ArrayList<BLVMapOutline_MM7> mapOutlines = new ArrayList<>();

    public static IndoorLocation_MM7 read(BinaryReader reader) {
        IndoorLocation_MM7 result = new IndoorLocation_MM7();
        result.header = BLVHeader_MM7.read(reader);
        result.vertices = reader.vector(BinaryReader::vec3s);
        result.faces = reader.vector(BLVFace_MM7::read);
        result.faceData = reader.i16Array(result.header.faceDataSizeBytes / 2);
        result.faceTextures = reader.array(result.faces.size(), r -> r.bytes(10));
        result.faceExtras = reader.vector(BLVFaceExtra_MM7::read);
        result.faceExtraTextures = reader.array(result.faceExtras.size(), r -> r.bytes(10));
        result.sectors = reader.vector(BLVSector_MM7::read);
        result.sectorData = reader.u16Array(result.header.sectorDataSizeBytes / 2);
        result.sectorLightData = reader.u16Array(result.header.sectorLightDataSizeBytes / 2);
        result.doorCount = reader.u32();
        result.decorations = reader.vector(LevelDecoration_MM7::read);
        result.decorationNames = reader.array(result.decorations.size(), r -> r.bytes(32));
        result.lights = reader.vector(BLVLight_MM7::read);
        result.bspNodes = reader.vector(BSPNode_MM7::read);
        result.spawnPoints = reader.vector(SpawnPoint_MM7::read);
        result.mapOutlines = reader.vector(BLVMapOutline_MM7::read);
        return result;
    }
}
