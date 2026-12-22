package org.jenroth.library.logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.system.DirectoryEntry;

class RotatingLogSinkTest {
    @Test
    @SuppressWarnings("try") // Opening the sink is what's under test.
    void NonExistingDir() {
        MemoryFileSystem fs = new MemoryFileSystem("memfs");
        try (RotatingLogSink sink = new RotatingLogSink("some_dir/rotating_log.txt", fs, 16)) { // Should create a dir.
            List<DirectoryEntry> list = fs.ls("some_dir");
            assertEquals(1, list.size());
            assertTrue(list.get(0).name().startsWith("rotating_log"));
            assertTrue(list.get(0).name().endsWith(".txt"));
        }
    }
}
