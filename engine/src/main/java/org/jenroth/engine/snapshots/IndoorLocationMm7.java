package org.jenroth.engine.snapshots;

import java.util.ArrayList;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.geometry.Vec3s;

/**
 * Contents of a `.blv` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class IndoorLocationMm7 {
    public BLVHeaderMm7 header = new BLVHeaderMm7();
    public ArrayList<Vec3s> vertices = new ArrayList<>();
    public ArrayList<BLVFaceMm7> faces = new ArrayList<>();
    public short[] faceData = new short[0];
    public ArrayList<byte[]> faceTextures = new ArrayList<>(); // char[10] each.
    public ArrayList<BLVFaceExtraMm7> faceExtras = new ArrayList<>();
    public ArrayList<byte[]> faceExtraTextures = new ArrayList<>(); // char[10] each.
    public ArrayList<BLVSectorMm7> sectors = new ArrayList<>();
    public int[] sectorData = new int[0];
    public int[] sectorLightData = new int[0];
    public long doorCount;
    public ArrayList<LevelDecorationMm7> decorations = new ArrayList<>();
    public ArrayList<byte[]> decorationNames = new ArrayList<>(); // char[32] each.
    public ArrayList<BLVLightMm7> lights = new ArrayList<>();
    public ArrayList<BSPNodeMm7> bspNodes = new ArrayList<>();
    public ArrayList<SpawnPointMm7> spawnPoints = new ArrayList<>();
    public ArrayList<BLVMapOutlineMm7> mapOutlines = new ArrayList<>();

    public static IndoorLocationMm7 read(BinaryReader reader) {
        IndoorLocationMm7 result = new IndoorLocationMm7();
        result.header = BLVHeaderMm7.read(reader);
        result.vertices = reader.vector(BinaryReader::vec3s);
        result.faces = reader.vector(BLVFaceMm7::read);
        result.faceData = reader.i16Array(result.header.faceDataSizeBytes / 2);
        result.faceTextures = reader.array(result.faces.size(), r -> r.bytes(10));
        result.faceExtras = reader.vector(BLVFaceExtraMm7::read);
        result.faceExtraTextures = reader.array(result.faceExtras.size(), r -> r.bytes(10));
        result.sectors = reader.vector(BLVSectorMm7::read);
        result.sectorData = reader.u16Array(result.header.sectorDataSizeBytes / 2);
        result.sectorLightData = reader.u16Array(result.header.sectorLightDataSizeBytes / 2);
        result.doorCount = reader.u32();
        result.decorations = reader.vector(LevelDecorationMm7::read);
        result.decorationNames = reader.array(result.decorations.size(), r -> r.bytes(32));
        result.lights = reader.vector(BLVLightMm7::read);
        result.bspNodes = reader.vector(BSPNodeMm7::read);
        result.spawnPoints = reader.vector(SpawnPointMm7::read);
        result.mapOutlines = reader.vector(BLVMapOutlineMm7::read);
        return result;
    }
}
