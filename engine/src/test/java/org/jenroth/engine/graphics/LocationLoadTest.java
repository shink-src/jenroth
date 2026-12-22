package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.MapId;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.LOD;
import org.jenroth.engine.snapshots.BLVHeader_MM7;
import org.jenroth.engine.snapshots.IndoorDelta_MM7;
import org.jenroth.engine.snapshots.LocationHeader_MM7;
import org.jenroth.engine.snapshots.OutdoorDelta_MM7;
import org.jenroth.engine.snapshots.OutdoorLocation_MM7;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.library.binary.BlobSerialization;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.media.RecordingRenderer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class LocationLoadTest {
    private static final int RESPAWN_INTERVAL = 5;

    private Engine savedEngine;
    private Renderer savedRenderer;
    private LodReader savedGamesLod;
    private MapTable savedMapTable;
    private Flags<EngineFlag> savedEngineFlags;

    @BeforeEach
    void setUp() {
        savedEngine = Engine.engine;
        savedRenderer = Renderer.render;
        savedGamesLod = LOD.pGames_LOD;
        savedMapTable = MapTable.pMapTable;
        savedEngineFlags = EngineGlobals.engineFlags;

        Engine.engine = new Engine(new GameConfig());
        Renderer.render = new RecordingRenderer() {
            @Override
            public void ReleaseBSP() {}
        };
        MapTable.pMapTable = new MapTable();
        MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).fileName = "test.blv";
        MapTable.pMapTable.pInfos.get(MapId.MAP_CASTLE_HARMONDALE).fileName = "d29.blv";
        EngineGlobals.engineFlags = Flags.none();
        SaveLoad.pMapDeltas.clear();

        Actor.pActors.clear();
        SpriteObject.pSpriteObjects.clear();
        Chest.vChests.clear();
        LevelDecoration.pLevelDecorations.clear();
    }

    @AfterEach
    void tearDown() {
        Engine.engine = savedEngine;
        Renderer.render = savedRenderer;
        LOD.pGames_LOD = savedGamesLod;
        MapTable.pMapTable = savedMapTable;
        EngineGlobals.engineFlags = savedEngineFlags;
        SaveLoad.pMapDeltas.clear();
        IndoorLocation.pIndoor = null;
        OutdoorLocation.pOutdoor = null;
    }

    private static LodReader gamesLod(String name1, Blob data1, String name2, Blob data2) {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "chapter";
        Blob[] result = new Blob[1];
        try (BlobOutputStream stream = new BlobOutputStream(blob -> result[0] = blob);
             LodWriter writer = new LodWriter(stream, info)) {
            writer.write(name1, data1);
            writer.write(name2, data2);
        }
        return new LodReader(result[0]);
    }

    // A level without any geometry, that's the header followed by ten zero element counts.
    private static Blob emptyBlv() {
        return Blob.view(new byte[BLVHeader_MM7.SIZE + 10 * Integer.BYTES]);
    }

    private static void fillDelta(LocationHeader_MM7 header, int lastRespawnDay, int reputation) {
        header.info.lastRespawnDay = lastRespawnDay;
        header.info.reputation = reputation;
    }

    private static Blob indoorDelta(int lastRespawnDay, int reputation, int lastVisitTime, int outline) {
        IndoorDelta_MM7 result = new IndoorDelta_MM7();
        fillDelta(result.header, lastRespawnDay, reputation);
        result.lastVisitTime = lastVisitTime;
        result.visibleOutlines[0] = (byte) outline;
        return BlobSerialization.serialize(result);
    }

    private static Blob outdoorDelta(int lastRespawnDay, int reputation, int lastVisitTime, int revealed) {
        OutdoorDelta_MM7 result = new OutdoorDelta_MM7();
        fillDelta(result.header, lastRespawnDay, reputation);
        result.lastVisitTime = lastVisitTime;
        result.fullyRevealedCells[0][0] = revealed;
        result.partiallyRevealedCells[0][0] = revealed;
        return BlobSerialization.serialize(result);
    }

    // Enters an indoor level whose saved delta is `saved`, the one in games.lod has reputation 1.
    private static boolean enterIndoor(String name, Blob saved, int day) {
        String deltaName = name.replace(".blv", ".dlv");
        LOD.pGames_LOD = gamesLod(name, emptyBlv(), deltaName, indoorDelta(0, 1, 100, 0));
        SaveLoad.pMapDeltas.put(deltaName, saved);
        IndoorLocation.pIndoor = new IndoorLocation();
        IndoorLocation.pIndoor.decal_builder = Engine.engine.decal_builder;
        return IndoorLocation.pIndoor.Load(name, day, RESPAWN_INTERVAL);
    }

    private static void assertIndoor(int lastRespawnDay, int respawnCount, int reputation, int lastVisitTime) {
        IndoorLocation location = IndoorLocation.pIndoor;
        assertEquals(lastRespawnDay, location.dlv.lastRespawnDay, "lastRespawnDay");
        assertEquals(respawnCount, location.dlv.respawnCount, "respawnCount");
        assertEquals(reputation, location.dlv.reputation, "reputation");
        assertEquals(lastVisitTime, location.lastVisitTime.ticks(), "lastVisitTime");
    }

    @Test
    void firstVisitTakesTheDeltaFromGamesLod() {
        // A level that was never visited is spawned from games.lod.
        assertEquals(true, enterIndoor("test.blv", indoorDelta(0, 2, 200, 0), 20));
        assertIndoor(20, 0, 1, 100);
    }

    @Test
    void recentVisitKeepsTheSavedDelta() {
        // Coming back before the respawn interval has passed restores the level as it was left.
        assertEquals(false, enterIndoor("test.blv", indoorDelta(16, 2, 200, 0x80), 20));
        assertIndoor(16, 0, 2, 200);
        assertEquals((byte) 0x80, IndoorLocation.pIndoor._visible_outlines[0]);
    }

    @Test
    void timedRespawnKeepsTheHeaderAndTheMap() {
        // After the respawn interval the level is new again, but the automap and the reputation stay.
        assertEquals(true, enterIndoor("test.blv", indoorDelta(10, 2, 200, 0x80), 20));
        assertIndoor(20, 1, 2, 100);
        assertEquals((byte) 0x80, IndoorLocation.pIndoor._visible_outlines[0]);
    }

    @Test
    void levelsDontRespawnWhileLoadingASave() {
        // Loading a savegame restores the level even if the respawn interval has passed.
        EngineGlobals.engineFlags = Flags.of(EngineFlag.ENGINE_LOADING_SAVEGAME);
        assertEquals(false, enterIndoor("test.blv", indoorDelta(10, 2, 200, 0), 20));
        assertIndoor(10, 0, 2, 200);
    }

    @Test
    void castleHarmondaleNeverRespawns() {
        // The party's castle keeps its state however long the party stays away.
        assertEquals(false, enterIndoor("d29.blv", indoorDelta(10, 2, 200, 0), 2000));
        assertIndoor(10, 0, 2, 200);
    }

    @Test
    void brokenDeltaRespawnsTheLevel() {
        // A saved delta that doesn't fit the level is dropped instead of failing the load.
        assertEquals(true, enterIndoor("test.blv", Blob.fromString("junk"), 20));
        assertIndoor(20, 0, 1, 100);
    }

    @Test
    void outdoorRespawnFollowsTheSameRules() {
        // Outdoors, a timed respawn keeps the explored part of the map.
        LOD.pGames_LOD = gamesLod("test.odm", Blob.fromString("odm"), "test.ddm", outdoorDelta(0, 1, 100, 0));
        record Case(int lastRespawnDay, boolean initial, boolean timed, int reputation, int lastVisitTime,
                int revealed) {}
        for (Case test : new Case[] {
                new Case(0, true, false, 1, 100, 0),
                new Case(16, false, false, 2, 200, 0xFF),
                new Case(10, false, true, 2, 100, 0xFF)}) {
            OutdoorLocation.pOutdoor = new OutdoorLocation();
            SaveLoad.pMapDeltas.put("test.ddm", outdoorDelta(test.lastRespawnDay, 2, 200, 0xFF));

            OutdoorLocation.DeltaRespawn respawn = OutdoorLocation.pOutdoor.loadDelta(new OutdoorLocation_MM7(),
                    "test.ddm", 20, RESPAWN_INTERVAL);

            assertEquals(new OutdoorLocation.DeltaRespawn(test.initial, test.timed), respawn);
            assertEquals(test.reputation, OutdoorLocation.pOutdoor.ddm.reputation);
            assertEquals(test.lastVisitTime, OutdoorLocation.pOutdoor.lastVisitTime.ticks());
            assertEquals((byte) test.revealed, OutdoorLocation.pOutdoor.uFullyRevealedCellOnMap[0][0]);
            assertEquals((byte) test.revealed, OutdoorLocation.pOutdoor.uPartiallyRevealedCellOnMap[0][0]);
        }
    }
}
