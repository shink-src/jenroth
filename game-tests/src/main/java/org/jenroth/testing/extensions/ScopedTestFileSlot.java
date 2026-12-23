package org.jenroth.testing.extensions;

import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * A path for a file that a test is going to create. The file is removed both now and on close.
 */
public final class ScopedTestFileSlot implements AutoCloseable {
    private final OePath path;

    public ScopedTestFileSlot(OePath path) {
        this.path = path;
        Fs.remove(path); // An earlier run could have left the file behind.
    }

    public OePath path() {
        return path;
    }

    @Override
    public void close() {
        try {
            Fs.remove(path);
        } catch (RuntimeException e) {
            // Cleanup errors shouldn't hide the failure of the test.
        }
    }
}
