package org.jenroth.engine;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.tables.MapTable;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

public class EngineTest {
    @AfterEach
    public void tearDown() {
        Engine.engine = null;
        EngineFileSystem.dfs = null;
        MapTable.pMapTable = null;
    }

    @Test
    public void levelStrings() {
        Engine.engine = new Engine(new GameConfig());
        Engine.initLevelStrings(Blob.copy("stale\0".getBytes(ISO_8859_1)));
        Engine.initLevelStrings(Blob.copy("\"Caf\u00E9\"\0\0Chest\0".getBytes(ISO_8859_1)));

        assertEquals("Caf\u00E9", Engine.levelString(0));
        assertEquals("", Engine.levelString(1));
        assertEquals("Chest", Engine.levelString(2));
        assertEquals("", Engine.levelString(3));
        assertEquals("", Engine.levelString(-1));
    }

    @Test
    public void mapEventsAndStringsComeFromTheFilesNamedAfterTheMap() {
        MemoryFileSystem dfs = new MemoryFileSystem("dfs");
        byte[] exitEvent = {5, 7, 0, 0, 1, 0}; // Record size, event 7, step 0, Exit and its unused byte.
        writeLod(dfs, "data/events.lod",
                Map.of("out01.str", Blob.fromString("Chest\0"), "out01.evt", Blob.copy(exitEvent)));
        writeLod(dfs, "data/icons.lod", Map.of());
        writeLod(dfs, "data/bitmaps.lod", Map.of());
        writeLod(dfs, "data/sprites.lod", Map.of());
        dfs.write("data/resource_mask_table.json", Blob.fromString("{}"));
        EngineFileSystem.dfs = dfs;
        Engine.engine = new Engine(new GameConfig());
        Engine.engine.resources().open();
        MapTable.pMapTable = new MapTable();
        MapTable.pMapTable.pInfos.get(MapId.MAP_EMERALD_ISLAND).fileName = "out01.odm";

        Engine.loadMapEventsAndStrings(MapId.MAP_EMERALD_ISLAND);

        assertEquals("Chest", Engine.levelString(0));
        assertTrue(Engine.engine._localEventMap.hasEvent(7));
    }

    private static void writeLod(MemoryFileSystem dfs, String path, Map<String, Blob> entries) {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "data";
        try (BlobOutputStream stream = new BlobOutputStream(blob -> dfs.write(path, blob), path);
                LodWriter writer = new LodWriter(stream, info)) {
            entries.forEach(writer::write);
        }
    }
}
