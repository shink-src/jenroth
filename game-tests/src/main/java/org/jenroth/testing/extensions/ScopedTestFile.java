package org.jenroth.testing.extensions;

import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/**
 * A file with the given contents that is removed on close.
 */
public final class ScopedTestFile implements AutoCloseable {
    private final OePath path;

    public ScopedTestFile(OePath path, String contents) {
        this.path = path;
        try (FileOutputStream stream = new FileOutputStream(path)) {
            stream.write(contents);
        }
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
