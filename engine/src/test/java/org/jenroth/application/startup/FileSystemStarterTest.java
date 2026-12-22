package org.jenroth.application.startup;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.utility.system.OePath;

class FileSystemStarterTest {
    @Test
    void dataFsOverlaysTheGameFolderOnTheBuiltInResources(@TempDir Path dir) throws IOException {
        byte[] override = "{}".getBytes(StandardCharsets.UTF_8);
        Files.createDirectories(dir.resolve("Data"));
        Files.write(dir.resolve("Data/Resource_Mask_Table.json"), override);

        for (boolean pathOverridesBuiltIn : new boolean[] {true, false}) {
            try (FileSystemStarter starter = new FileSystemStarter()) {
                starter.initDataFs(OePath.of(dir.toString()), pathOverridesBuiltIn);

                assertTrue(EngineFileSystem.dfs.exists("images/Jenroth.png"));
                byte[] actual = EngineFileSystem.dfs.read("data/resource_mask_table.json").toByteArray();
                if (pathOverridesBuiltIn) {
                    assertArrayEquals(override, actual);
                } else {
                    assertNotEquals(override.length, actual.length);
                }
            }
        }
    }
}
