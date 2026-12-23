package org.jenroth.library.filesystem.masking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileType;

class MaskingFileSystemTest {
    @Test
    void simpleMasks() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a/b/c/d", new Blob());
        fs0.write("a/b/c/e", new Blob());
        fs0.write("a/b/1/d", new Blob());
        fs0.write("a/b/1/e", new Blob());

        MaskingFileSystem fs1 = new MaskingFileSystem(fs0);
        assertTrue(fs1.exists("a"));
        assertTrue(fs1.exists("a/b/c/d"));

        fs1.mask("a/b/c/d");
        assertFalse(fs1.exists("a/b/c/d"));
        assertTrue(fs0.exists("a/b/c/d"));
        assertEquals(List.of(new DirectoryEntry("e", FileType.FILE_REGULAR)), fs1.ls("a/b/c"));

        fs1.mask("a/b/c/e");
        assertFalse(fs1.exists("a/b/c/e"));
        assertTrue(fs0.exists("a/b/c/e"));
        assertEquals(List.of(), fs1.ls("a/b/c")); // Masking might result in observable empty dirs.

        fs1.mask("");
        assertEquals(List.of(), fs1.ls(""));

        assertTrue(fs1.unmask("a/b/c/e"));
        assertFalse(fs1.exists("a/b/c/e")); // Still masked.
        assertTrue(fs1.unmask(""));
        assertTrue(fs1.exists("a/b/c/e"));
        assertFalse(fs1.exists("a/b/c/d"));

        fs1.clearMasks();
        assertTrue(fs1.exists("a/b/c/d"));
    }

    @Test
    void persistentMasking() {
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        MaskingFileSystem fs1 = new MaskingFileSystem(fs0);

        fs1.mask("a");
        fs0.write("a", new Blob());
        assertFalse(fs1.exists("a"));
        assertTrue(fs0.exists("a"));
    }

    @Test
    void unmaskInaccessiblePath() {
        // Unmasking "/a" leaves "a" masked.
        MemoryFileSystem fs0 = new MemoryFileSystem("");
        fs0.write("a", new Blob());
        MaskingFileSystem fs = new MaskingFileSystem(fs0);
        fs.mask("a");

        assertFalse(fs.unmask("/a"));
        assertFalse(fs.exists("a"));
    }
}
