package org.jenroth.library.filesystem;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/** Creates an empty folder and removes it on close. */
public final class ScopedTestFolder implements AutoCloseable {
    private final OePath _path;

    public ScopedTestFolder(String path) {
        _path = OePath.of(path);
        Fs.remove(_path); // An earlier run could have left the folder behind.
        Fs.mkdirs(_path);

        assertTrue(Fs.exists(_path));
    }

    @Override
    public void close() {
        Fs.remove(_path);

        assertFalse(Fs.exists(_path)); // A folder left behind poisons the next run.
    }
}
