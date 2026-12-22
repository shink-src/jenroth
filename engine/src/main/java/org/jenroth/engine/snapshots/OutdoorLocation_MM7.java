package org.jenroth.engine.snapshots;

import java.util.ArrayList;
import java.util.stream.Stream;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.geometry.Vec3f;

/**
 * Contents of a `.odm` file, fields are laid out in the order in which they are laid out in the file.
 */
public final class OutdoorLocation_MM7 {
    public byte[] name = new byte[32]; // Always "blank" in MM7 data.
    public byte[] fileName = new byte[32]; // Always "default.odm" in MM7 data.
    public byte[] description = new byte[32]; // Always "MM6 Outdoor v1.00" or "MM6 Outdoor v7.00" in MM7 data.
    public byte[] skyTexture = new byte[32];
    public byte[] groundTilesetUnused = new byte[32];
    public OutdoorTileType_MM7[] tileTypes = Stream.generate(OutdoorTileType_MM7::new).limit(4)
            .toArray(OutdoorTileType_MM7[]::new);
    public int[] heightMap = new int[128 * 128];
    public int[] tileMap = new int[128 * 128];
    public int[] attributeMap = new int[128 * 128];
    public long normalCount; // Number of elements in `normals`.
    public int[] someOtherMap = new int[128 * 128 * 2]; // Not used in OE, not even sure what this is.
    public int[] normalMap = new int[128 * 128 * 2]; // Indices into `normals`, unused as we recalculate normals.
    public ArrayList<Vec3f> normals = new ArrayList<>();
    public ArrayList<BSPModelData_MM7> models = new ArrayList<>();
    public ArrayList<BSPModelExtras_MM7> modelExtras = new ArrayList<>(); // Parallel to `models`.
    public ArrayList<LevelDecoration_MM7> decorations = new ArrayList<>();
    public ArrayList<byte[]> decorationNames = new ArrayList<>(); // char[32] each.
    public int[] decorationPidList = new int[0];
    public int[] decorationMap = new int[128 * 128];
    public ArrayList<SpawnPoint_MM7> spawnPoints = new ArrayList<>();

    public static OutdoorLocation_MM7 read(BinaryReader reader) {
        OutdoorLocation_MM7 result = new OutdoorLocation_MM7();
        result.name = reader.bytes(32);
        result.fileName = reader.bytes(32);
        result.description = reader.bytes(32);
        result.skyTexture = reader.bytes(32);
        result.groundTilesetUnused = reader.bytes(32);
        reader.array(result.tileTypes, OutdoorTileType_MM7::read);
        result.heightMap = reader.u8Array(128 * 128);
        result.tileMap = reader.u8Array(128 * 128);
        result.attributeMap = reader.u8Array(128 * 128);
        result.normalCount = reader.u32();
        result.someOtherMap = reader.i32Array(128 * 128 * 2);
        result.normalMap = reader.u16Array(128 * 128 * 2);
        result.normals = reader.array(Math.toIntExact(result.normalCount), BinaryReader::vec3f);
        result.models = reader.vector(BSPModelData_MM7::read);
        for (BSPModelData_MM7 model : result.models)
            result.modelExtras.add(BSPModelExtras_MM7.read(reader, model));
        result.decorations = reader.vector(LevelDecoration_MM7::read);
        result.decorationNames = reader.array(result.decorations.size(), r -> r.bytes(32));
        result.decorationPidList = reader.u16Array(reader.count());
        result.decorationMap = reader.i32Array(128 * 128);
        result.spawnPoints = reader.vector(SpawnPoint_MM7::read);
        return result;
    }
}
