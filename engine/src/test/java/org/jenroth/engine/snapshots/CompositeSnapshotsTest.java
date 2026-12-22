package org.jenroth.engine.snapshots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.lod.LodOpenFlag;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.snapshots.CommonSnapshots;
import org.jenroth.utility.memory.Blob;

class CompositeSnapshotsTest {
    static List<Path> savegames() throws IOException {
        try (Stream<Path> files = Files.list(Path.of("..", "test", "Data"))) {
            List<Path> result = files.filter(path -> path.toString().endsWith(".mm7")).sorted().toList();
            assertTrue(result.size() > 100);
            return result;
        }
    }

    @Test
    void duplicateFaceVerticesAreDropped() {
        BLVFace face = face(1, 1, 2, 3, 2, 3, 4, 1);
        CompositeSnapshots.dropDuplicateFaceVertices(face);
        assertArrayEquals(new int[] {1, 2, 3, 4}, face.vertexIds);
        assertArrayEquals(new short[] {10, 20, 30, 40}, face.textureUs);
        assertArrayEquals(new short[] {100, 200, 300, 400}, face.textureVs);
    }

    @Test
    void faceWithoutAreaIsCollapsedUnlessADoorStretchesIt() {
        List<Vec3f> line = List.of(new Vec3f(0, 0, 0), new Vec3f(1, 0, 0), new Vec3f(2, 0, 0));
        List<Vec3f> triangle = List.of(new Vec3f(0, 0, 0), new Vec3f(1, 0, 0), new Vec3f(1, 1, 0));

        BLVFace collapsed = face(0, 1, 2);
        CompositeSnapshots.repairFaceNormal(collapsed, line, List.of());
        assertEquals(2, collapsed.vertexIds.length);

        BLVFace stretched = face(0, 1, 2);
        CompositeSnapshots.repairFaceNormal(stretched, line, triangle);
        assertEquals(new Vec3f(0, 0, 1), stretched.facePlane.normal());
    }

    @Test
    void localTileIdsAreMappedThroughTheTilesetsOfTheMap() {
        int[] baseIds = {1000, 2000, 3000, 4000};
        assertEquals(5, CompositeSnapshots.mapToGlobalTileId(baseIds, 5));
        assertEquals(1000, CompositeSnapshots.mapToGlobalTileId(baseIds, 90));
        assertEquals(2001, CompositeSnapshots.mapToGlobalTileId(baseIds, 127));
        assertEquals(4035, CompositeSnapshots.mapToGlobalTileId(baseIds, 233));
        assertEquals(0, CompositeSnapshots.mapToGlobalTileId(baseIds, 234));
    }

    // Texture coordinates of a vertex are its id times 10 and times 100.
    private static BLVFace face(int... vertexIds) {
        BLVFace face = new BLVFace();
        face.vertexIds = vertexIds.clone();
        face.textureUs = new short[vertexIds.length];
        face.textureVs = new short[vertexIds.length];
        for (int i = 0; i < vertexIds.length; i++) {
            face.textureUs[i] = (short) (vertexIds[i] * 10);
            face.textureVs[i] = (short) (vertexIds[i] * 100);
        }
        return face;
    }

    @Test
    void repositorySavegamesRoundTripEntryByEntry() throws IOException {
        for (Path path : savegames()) {
            Blob original = Blob.fromFile(path.toString());
            Blob written = SaveGame_MM7.deserialize(original).serialize();
            try (LodReader expected = new LodReader(original, LodOpenFlag.LOD_ALLOW_DUPLICATES);
                 LodReader actual = new LodReader(written)) {
                List<String> names = new ArrayList<>(expected.ls());
                names.remove("luadata.bin"); // Some saves have it, the engine doesn't read it.
                if (!names.contains("z.bin"))
                    names.add("z.bin");
                assertEquals(names, actual.ls(), path.toString());
                for (String name : names)
                    if (!name.equals("z.bin"))
                        assertArrayEquals(expected.read(name).toByteArray(), actual.read(name).toByteArray(),
                                path + " " + name);
            }
        }
    }

    @Test
    void savegameContentsMakeSense() throws IOException {
        for (Path path : savegames()) {
            SaveGame_MM7 save = SaveGame_MM7.deserialize(Blob.fromFile(path.toString()));
            String location = CommonSnapshots.reconstruct(save.header.locationName).toLowerCase();
            assertTrue(location.endsWith(".odm") || location.endsWith(".blv"), path + " " + location);
            for (Character_MM7 character : save.party.characters) {
                assertFalse(CommonSnapshots.reconstruct(character.name).isEmpty(), path.toString());
                assertTrue(character.level > 0 && character.level < 1000, path + " level " + character.level);
            }

            SaveGameLite_MM7 lite = SaveGameLite_MM7.deserialize(Blob.fromFile(path.toString()));
            assertArrayEquals(save.header.name, lite.header.name);
            assertArrayEquals(save.thumbnail.toByteArray(), lite.thumbnail.toByteArray());
        }
    }

    @Test
    void repositoryMapDeltasRoundTripByteForByte() throws IOException {
        int indoor = 0;
        int outdoor = 0;
        for (Path path : savegames()) {
            for (Map.Entry<String, Blob> entry : SaveGame_MM7.deserialize(Blob.fromFile(path.toString()))
                    .mapDeltas.entrySet()) {
                Blob delta = LodFormats.decodeMaybeCompressed(entry.getValue());
                BinaryReader reader = BinaryReader.of(delta);
                LocationHeader_MM7 header = LocationHeader_MM7.read(reader);

                // Deltas of never visited maps come straight from the game data and have no counts in the header.
                if (header.totalFacesCount == 0 || header.decorationCount == 0)
                    continue;

                String message = path + " " + entry.getKey();
                Blob written;
                if (entry.getKey().endsWith(".dlv")) {
                    IndoorLocation_MM7 location = indoorContext(header, delta);
                    written = BlobSerialization.serialize(
                            BlobSerialization.deserialize(delta, r -> IndoorDelta_MM7.read(r, location)));
                    indoor++;
                } else {
                    OutdoorLocation_MM7 location = outdoorContext(header);
                    written = BlobSerialization.serialize(
                            BlobSerialization.deserialize(delta, r -> OutdoorDelta_MM7.read(r, location)));
                    outdoor++;
                }
                assertArrayEquals(delta.toByteArray(), written.toByteArray(), message);
            }
        }
        assertTrue(indoor > 100 && outdoor > 100, indoor + " indoor, " + outdoor + " outdoor");
    }

    // The level files are game data, so the counts that size a delta are recovered from the delta itself.
    static IndoorLocation_MM7 indoorContext(LocationHeader_MM7 header, Blob delta) {
        IndoorLocation_MM7 result = new IndoorLocation_MM7();
        for (int i = 0; i < header.totalFacesCount; i++)
            result.faces.add(new BLVFace_MM7());
        for (int i = 0; i < header.decorationCount; i++)
            result.decorations.add(new LevelDecoration_MM7());
        result.doorCount = 200;

        BinaryReader reader = BinaryReader.of(delta);
        reader.skip(LocationHeader_MM7.SIZE + 875 + 4L * header.totalFacesCount + 2L * header.decorationCount);
        reader.vector(Actor_MM7::read);
        reader.vector(SpriteObject_MM7::read);
        reader.vector(Chest_MM7::read);
        long left = delta.size() - reader.stream().position();
        result.header.doorsDataSizeBytes = Math.toIntExact(left - result.doorCount * BLVDoor_MM7.SIZE
                - PersistentVariables_MM7.SIZE - Long.BYTES - MapWeather_MM7.SIZE);
        return result;
    }

    static OutdoorLocation_MM7 outdoorContext(LocationHeader_MM7 header) {
        OutdoorLocation_MM7 result = new OutdoorLocation_MM7();
        BSPModelData_MM7 model = new BSPModelData_MM7();
        model.numFaces = header.totalFacesCount;
        result.models.add(model);
        for (int i = 0; i < header.decorationCount; i++)
            result.decorations.add(new LevelDecoration_MM7());
        return result;
    }
}
