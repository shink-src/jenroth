package org.jenroth.library.filesystem.mounting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.dump.FileSystemDump;
import org.jenroth.library.filesystem.dump.FileSystemDumpEntry;
import org.jenroth.library.filesystem.dump.FileSystemDumpFlag;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.merging.MergingFileSystem;
import org.jenroth.library.filesystem.nullfs.NullFileSystem;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileStat;
import org.jenroth.utility.system.FileType;

class MountingFileSystemTest {
    private static FileSystemDumpEntry dir(String path) {
        return new FileSystemDumpEntry(path, FileType.FILE_DIRECTORY);
    }

    private static FileSystemDumpEntry file(String path) {
        return new FileSystemDumpEntry(path, FileType.FILE_REGULAR);
    }

    @Test
    void statExists() {
        MemoryFileSystem mfs = new MemoryFileSystem("");
        mfs.write("c/d", new Blob());

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("a/b", mfs);

        assertTrue(fs.exists("a"));
        assertTrue(fs.exists("a/b"));
        assertTrue(fs.exists("a/b/c"));
        assertTrue(fs.exists("a/b/c/d"));

        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a/b"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a/b/c"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a/b/c/d"));
    }

    @Test
    void override() {
        MemoryFileSystem mfs = new MemoryFileSystem("");
        mfs.write("a", new Blob());

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("", mfs);
        fs.mount("a", mfs);

        assertTrue(fs.exists("a"));
        assertTrue(fs.exists("a/a"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a"));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 0), fs.stat("a/a"));

        assertEquals(List.of(new DirectoryEntry("a", FileType.FILE_DIRECTORY)), fs.ls(""));
        assertEquals(List.of(new DirectoryEntry("a", FileType.FILE_REGULAR)), fs.ls("a"));
    }

    @Test
    void schrodingerOverride() {
        MemoryFileSystem mfs1 = new MemoryFileSystem("");
        MemoryFileSystem mfs2 = new MemoryFileSystem("");
        MergingFileSystem sfs = new MergingFileSystem(List.of(mfs1, mfs2));

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("", sfs);

        mfs1.write("a/a.bin", new Blob());
        mfs2.write("a", new Blob());
        assertEquals(List.of(dir(""), file("a"), dir("a"), file("a/a.bin")), FileSystemDump.dumpFileSystem(fs));

        NullFileSystem nfs = new NullFileSystem();
        fs.mount("a", nfs);
        assertEquals(List.of(dir(""), dir("a")), FileSystemDump.dumpFileSystem(fs));
    }

    @Test
    void simpleMerge() {
        MemoryFileSystem mfs1 = new MemoryFileSystem("");
        MemoryFileSystem mfs2 = new MemoryFileSystem("");

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("", mfs1);
        fs.mount("a", mfs2);

        mfs1.write("b", Blob.fromString("b"));
        mfs2.write("a", Blob.fromString("a"));

        assertEquals(List.of(
                dir(""),
                dir("a"),
                new FileSystemDumpEntry("a/a", FileType.FILE_REGULAR, "a"),
                new FileSystemDumpEntry("b", FileType.FILE_REGULAR, "b")
        ), FileSystemDump.dumpFileSystem(fs, Flags.of(FileSystemDumpFlag.FILE_SYSTEM_DUMP_WITH_CONTENTS)));
    }

    @Test
    void lsVirtualDirMissingInMount() {
        // ls of a virtual directory should list what's mounted in it, even if the mount above has nothing or a file
        // there.
        MemoryFileSystem base = new MemoryFileSystem("");
        MemoryFileSystem mfs = new MemoryFileSystem("");
        mfs.write("c", new Blob());

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("", base);
        fs.mount("a/b", mfs);

        assertEquals(List.of(new DirectoryEntry("b", FileType.FILE_DIRECTORY)), fs.ls("a"));

        base.write("a", new Blob());
        assertEquals(List.of(new DirectoryEntry("b", FileType.FILE_DIRECTORY)), fs.ls("a"));
    }

    @Test
    void writeIntoVfs() {
        MemoryFileSystem mfs = new MemoryFileSystem("");

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("a/b/c/d", mfs);
        fs.mount("a/b/g/e", mfs);

        assertThrows(RuntimeException.class, () -> fs.write("a/b/1.bin", new Blob()));
        assertThrows(RuntimeException.class, () -> fs.openForWriting("a/b/g/1.bin"));
    }

    @Test
    void readWriteThrough() {
        MemoryFileSystem mfs = new MemoryFileSystem("");

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("a", mfs);
        fs.mount("a/b", mfs);
        fs.mount("x", mfs);

        fs.write("a/b/b", Blob.fromString("123"));

        assertEquals(new FileStat(FileType.FILE_REGULAR, 3), mfs.stat("b"));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), fs.stat("a/b"));
        assertEquals("123", fs.read("x/b").str());
        assertEquals("123", fs.read("a/b/b").str());
    }

    @Test
    void remove() {
        MemoryFileSystem mfs = new MemoryFileSystem("");

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("a", mfs);

        mfs.write("a", new Blob());

        assertThrows(RuntimeException.class, () -> fs.remove("a"));
        assertTrue(fs.remove("a/a"));
        assertFalse(fs.remove("a/a"));
    }

    @Test
    void binary() {
        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("0", fs);
        fs.mount("1", fs);

        assertTrue(fs.exists(
                "1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1/1"));
        assertTrue(fs.exists(
                "0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0/0"));
    }

    @Test
    void lsMergeWithManyVirtualDirs() {
        // Listing many virtual directories on top of a mounted one used to be a use-after-free bug in C++.
        MemoryFileSystem base = new MemoryFileSystem("");
        base.write("x", new Blob());

        // Create many separate mount points so the trie has many children at root level.
        // These virtual dirs don't exist in the base FS, so each one is added to the listing.
        List<MemoryFileSystem> mounts = new ArrayList<>();
        for (int i = 0; i < 100; i++)
            mounts.add(new MemoryFileSystem(""));

        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("", base);
        for (int i = 0; i < mounts.size(); i++)
            fs.mount(Integer.toString(i), mounts.get(i));

        List<DirectoryEntry> entries = fs.ls("");
        assertEquals(101, entries.size());

        for (int i = 0; i < mounts.size(); i++)
            assertTrue(entries.contains(new DirectoryEntry(Integer.toString(i), FileType.FILE_DIRECTORY)));
        assertTrue(entries.contains(new DirectoryEntry("x", FileType.FILE_REGULAR)));
    }

    @Test
    void unmountInaccessiblePath() {
        // Unmounting "/m" leaves "m" mounted.
        MemoryFileSystem mfs = new MemoryFileSystem("");
        MountingFileSystem fs = new MountingFileSystem("");
        fs.mount("m", mfs);

        assertFalse(fs.unmount("/m"));
        assertTrue(fs.exists("m"));
    }
}
