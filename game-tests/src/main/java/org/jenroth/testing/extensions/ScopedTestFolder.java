package org.jenroth.testing.extensions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * An empty folder that is removed on close.
 */
public final class ScopedTestFolder implements AutoCloseable {
    private final OePath _path;

    public ScopedTestFolder(OePath path) {
        _path = path;
        Fs.remove(path); // An earlier run could have left the folder behind.
        Fs.mkdirs(path);

        assertTrue(Fs.exists(path));
    }

    public OePath path() {
        return _path;
    }

    @Override
    public void close() {
        try {
            Fs.remove(_path);
        } catch (RuntimeException e) {
            // Cleanup errors shouldn't hide the failure of the test.
        }

        assertFalse(Fs.exists(_path)); // A folder left behind poisons the next run.
    }
}
