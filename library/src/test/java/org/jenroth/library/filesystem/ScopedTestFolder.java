package org.jenroth.library.filesystem;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/** Creates an empty folder and removes it on close. */
public final class ScopedTestFolder implements AutoCloseable {
    private final OePath path;

    public ScopedTestFolder(String path) {
        this.path = OePath.of(path);
        Fs.remove(this.path); // An earlier run could have left the folder behind.
        Fs.mkdirs(this.path);

        assertTrue(Fs.exists(this.path));
    }

    @Override
    public void close() {
        Fs.remove(path);

        assertFalse(Fs.exists(path)); // A folder left behind poisons the next run.
    }
}
