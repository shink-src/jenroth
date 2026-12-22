package org.jenroth.application.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.library.environment.Environment;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.platform.nullplatform.NullPlatform;
import org.jenroth.library.platform.nullplatform.NullPlatformOptions;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.OePath;

class GameStarterTest {
    private static OePath createDataFolder(Path dir) throws IOException {
        for (String file : List.of("anims/magic7.vid", "anims/might7.vid", "data/bitmaps.lod", "data/events.lod",
                "data/games.lod", "data/icons.lod", "data/sprites.lod", "sounds/audio.snd")) {
            Path path = dir.resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "");
        }
        return OePath.of(dir.toString());
    }

    @Test
    void aStartThatFailsOnBadDataCleansUp(@TempDir Path dir) throws IOException {
        // The empty archives pass the file check, so the start fails once the engine opens them.
        GameStarterOptions options = new GameStarterOptions();
        options.dataPath = createDataFolder(dir);
        options.headless = true;
        options.ramFsUserData = true;

        OeException exception = assertThrows(OeException.class, () -> new GameStarter(options).close());

        assertTrue(exception.getMessage().contains("events.lod' is not a valid LOD"), exception.getMessage());
        assertNull(Engine.engine);
        assertNull(Renderer.render);
        assertNull(EngineFileSystem.ufs);
        assertNull(EngineFileSystem.dfs);
        assertNull(EngineGlobals.application);
        assertNull(EngineGlobals.platform);
    }

    @Test
    void anExplicitDataPathIsUsedEvenIfItIsInvalid(@TempDir Path dir) {
        GameStarterOptions options = new GameStarterOptions();
        options.dataPath = OePath.of(dir.resolve("missing").toString());

        GameStarter.resolveDataPath(Environment.createStandardEnvironment(), options);

        assertEquals(OePath.of(dir.resolve("missing").toString()), options.dataPath);
    }

    @Test
    void missingResourcesAreShownToThePlayer(@TempDir Path dir) throws IOException {
        OePath dataPath = createDataFolder(dir);
        Files.delete(dir.resolve("sounds/audio.snd"));
        List<String> messages = new ArrayList<>();

        try (NullPlatform platform = new NullPlatform(new NullPlatformOptions()) {
            @Override
            public void showMessageBox(String title, String message) {
                messages.add(message);
            }
        }) {
            assertThrows(OeException.class, () -> GameStarter.failOnInvalidPath(dataPath, platform));
        }

        assertEquals(1, messages.size());
        assertTrue(messages.getFirst().startsWith("Required file 'sounds/audio.snd' not found."));
    }

    @Test
    void savesAreMigratedOnlyIntoAnEmptyFolder() {
        MemoryFileSystem userFs = new MemoryFileSystem("user");
        MemoryFileSystem dataFs = new MemoryFileSystem("data");
        dataFs.write("saves/first.mm7", Blob.fromString("first"));
        dataFs.write("saves/folder/nested.mm7", Blob.fromString("nested"));

        EngineFileSystem.ufs = userFs;
        EngineFileSystem.dfs = dataFs;
        try {
            GameStarter.migrateSaves();

            assertEquals("first", userFs.read("saves/first.mm7").str());
            assertEquals(1, userFs.ls("saves").size());

            dataFs.write("saves/second.mm7", Blob.fromString("second"));
            GameStarter.migrateSaves();

            assertEquals(1, userFs.ls("saves").size());
        } finally {
            EngineFileSystem.ufs = null;
            EngineFileSystem.dfs = null;
        }
    }
}
