package org.jenroth.library.filesystem;

import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;

/** Writes a file and removes it on close. */
public final class ScopedTestFile implements AutoCloseable {
    private final OePath path;

    public ScopedTestFile(String path, String contents) {
        this.path = OePath.of(path);
        try (FileOutputStream stream = new FileOutputStream(this.path)) {
            stream.write(contents);
        }
    }

    @Override
    public void close() {
        Fs.remove(path);
    }
}
