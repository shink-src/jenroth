package org.jenroth.application.startup;

import java.util.List;

import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.lowercase.LowercaseFileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.merging.MergingFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.filesystem.nativefs.NativeFileSystem;
import org.jenroth.utility.system.OePath;

/**
 * Sets up {@link EngineFileSystem#ufs} and {@link EngineFileSystem#dfs}. Closing resets both.
 */
public final class FileSystemStarter implements AutoCloseable {
    // Top-level folders of the resources built into the engine jar.
    private static final List<String> EMBEDDED_FOLDERS = List.of("data", "images", "scripts", "shaders");

    @Override
    public void close() {
        EngineFileSystem.ufs = null;
        EngineFileSystem.dfs = null;
    }

    /**
     * @param ramFs                         Whether to keep the user data in memory instead of in {@code path}.
     * @param path                          Folder for the user data, ignored if {@code ramFs} is set.
     */
    public void initUserFs(boolean ramFs, OePath path) {
        assert EngineFileSystem.ufs == null;

        EngineFileSystem.ufs = ramFs ? new MemoryFileSystem("ramfs") : new NativeFileSystem(path);
    }

    /**
     * @param path                          Game data folder. File names in it are matched case-insensitively.
     * @param pathOverridesBuiltIn          Whether files in {@code path} override the ones built into the engine.
     */
    public void initDataFs(OePath path, boolean pathOverridesBuiltIn) {
        assert EngineFileSystem.dfs == null;

        FileSystem embeddedFs = createEmbeddedFs();
        FileSystem dirFs = new LowercaseFileSystem(new NativeFileSystem(path));
        EngineFileSystem.dfs = new MergingFileSystem(
                pathOverridesBuiltIn ? List.of(dirFs, embeddedFs) : List.of(embeddedFs, dirFs));
    }

    private static FileSystem createEmbeddedFs() {
        MountingFileSystem result = new MountingFileSystem("embedded");
        for (String folder : EMBEDDED_FOLDERS)
            result.mount(folder, new EmbeddedFileSystem(folder, "embedded/" + folder));
        return result;
    }
}
