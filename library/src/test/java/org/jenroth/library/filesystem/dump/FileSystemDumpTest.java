package org.jenroth.library.filesystem.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.nullfs.NullFileSystem;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.FileType;

class FileSystemDumpTest {
    private static final Flags<FileSystemDumpFlag> WITH_CONTENTS =
            Flags.of(FileSystemDumpFlag.FILE_SYSTEM_DUMP_WITH_CONTENTS);

    private static FileSystemDumpEntry dir(String path) {
        return new FileSystemDumpEntry(path, FileType.FILE_DIRECTORY);
    }

    private static FileSystemDumpEntry file(String path) {
        return new FileSystemDumpEntry(path, FileType.FILE_REGULAR);
    }

    private static FileSystemDumpEntry file(String path, String content) {
        return new FileSystemDumpEntry(path, FileType.FILE_REGULAR, content);
    }

    @Test
    void dumpEmpty() {
        NullFileSystem fs = new NullFileSystem();
        assertEquals(List.of(dir("")), FileSystemDump.dumpFileSystem(fs));
    }

    @Test
    void dumpLimitAndContents() {
        MemoryFileSystem fs = new MemoryFileSystem("");
        fs.write("1/2/3", Blob.fromString("123"));
        fs.write("0.0", Blob.fromString("123"));
        fs.write("0.1", Blob.fromString("123"));
        fs.write("0.2", Blob.fromString("123"));

        assertEquals(List.of(), FileSystemDump.dumpFileSystem(fs, Flags.none(), 0));
        assertEquals(List.of(), FileSystemDump.dumpFileSystem(fs, WITH_CONTENTS, 0));

        assertEquals(List.of(dir(""), file("0.0")), FileSystemDump.dumpFileSystem(fs, Flags.none(), 2));
        assertEquals(List.of(dir(""), file("0.0", "123")), FileSystemDump.dumpFileSystem(fs, WITH_CONTENTS, 2));

        assertEquals(List.of(
                dir(""),
                file("0.0"),
                file("0.1"),
                file("0.2"),
                dir("1"),
                dir("1/2"),
                file("1/2/3")
        ), FileSystemDump.dumpFileSystem(fs, Flags.none()));

        assertEquals(List.of(
                dir(""),
                file("0.0", "123"),
                file("0.1", "123"),
                file("0.2", "123"),
                dir("1"),
                dir("1/2"),
                file("1/2/3", "123")
        ), FileSystemDump.dumpFileSystem(fs, WITH_CONTENTS));
    }
}
