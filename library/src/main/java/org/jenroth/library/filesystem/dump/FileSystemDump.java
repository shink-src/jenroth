package org.jenroth.library.filesystem.dump;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.utility.Flags;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileType;
import org.jenroth.utility.system.OePath;

public final class FileSystemDump {
    public static List<FileSystemDumpEntry> dumpFileSystem(FileSystem fs) {
        return dumpFileSystem(fs, Flags.none());
    }

    public static List<FileSystemDumpEntry> dumpFileSystem(FileSystem fs, Flags<FileSystemDumpFlag> flags) {
        return dumpFileSystem(fs, flags, 1024 * 1024);
    }

    /**
     * Walks {@code fs} depth first in sorted order, starting with the root as {@code ""}.
     *
     * @param fs                            File system to dump.
     * @param flags                         What to include.
     * @param maxEntries                    Stop after this many entries, root included.
     * @return                              Dumped entries, with paths relative to the root.
     */
    public static List<FileSystemDumpEntry> dumpFileSystem(FileSystem fs, Flags<FileSystemDumpFlag> flags,
                                                           int maxEntries) {
        List<FileSystemDumpEntry> result = new ArrayList<>();
        if (maxEntries != 0)
            new Dumper(result, fs, flags, maxEntries).dump(OePath.EMPTY);
        return result;
    }

    private record Dumper(List<FileSystemDumpEntry> target, FileSystem fs, Flags<FileSystemDumpFlag> flags,
                          int maxEntries) {
        void dump(OePath path) {
            add(new FileSystemDumpEntry(path.str(), FileType.FILE_DIRECTORY));
            if (target.size() == maxEntries)
                return;

            List<DirectoryEntry> entries = fs.ls(path);
            entries.sort(null);

            for (DirectoryEntry entry : entries) {
                OePath entryPath = path.resolve(entry.name());

                if (entry.type() == FileType.FILE_REGULAR) {
                    writeOutFile(entryPath);
                } else {
                    assert entry.type() == FileType.FILE_DIRECTORY;
                    dump(entryPath);
                }

                if (target.size() == maxEntries)
                    return;
            }
        }

        private void writeOutFile(OePath path) {
            Blob content = new Blob();
            if (flags.has(FileSystemDumpFlag.FILE_SYSTEM_DUMP_WITH_CONTENTS))
                content = fs.read(path);

            add(new FileSystemDumpEntry(path.str(), FileType.FILE_REGULAR, content));
        }

        private void add(FileSystemDumpEntry entry) {
            target.add(entry);
            assert target.size() <= maxEntries;
        }
    }

    private FileSystemDump() {
    }
}
