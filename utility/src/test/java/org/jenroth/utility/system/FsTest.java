package org.jenroth.utility.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.jenroth.utility.OeException;

class FsTest {
    @TempDir
    Path tempDir;

    private OePath tmp(String path) {
        return OePath.fromNio(tempDir).resolve(path);
    }

    private OePath write(String path, String content) throws IOException {
        OePath result = tmp(path);
        Files.writeString(result.toNio(), content);
        return result;
    }

    @Test
    void existsStat() throws IOException {
        // Files and missing paths.
        write("tmp_fs_test.txt", "lol");

        assertTrue(Fs.exists(tmp("tmp_fs_test.txt")));
        assertEquals(new FileStat(FileType.FILE_REGULAR, 3), Fs.stat(tmp("tmp_fs_test.txt")));

        assertFalse(Fs.exists(tmp("tmp_fs_doesnt_exist")));
        assertEquals(FileStat.INVALID, Fs.stat(tmp("tmp_fs_doesnt_exist")));
    }

    private static void testWalk(OePath path, String head, String tail) {
        Fs.WalkResult result = Fs.walk(path);
        assertEquals(head, result.head().str(), "for '" + path + "'");
        assertEquals(tail, result.tail().str(), "for '" + path + "'");
    }

    @Test
    void walk() throws IOException {
        // walk stops at the first segment that doesn't exist, and a file in the middle of the path ends the prefix.
        Fs.mkdirs(tmp("tmp_fs_walk/a"));
        write("tmp_fs_walk/a/b.lod", "lol");

        testWalk(tmp("tmp_fs_walk/a/b.lod"), tmp("tmp_fs_walk/a/b.lod").str(), "");
        testWalk(tmp("tmp_fs_walk/a/b.lod/c/d"), tmp("tmp_fs_walk/a/b.lod").str(), "c/d");
        testWalk(tmp("tmp_fs_walk//a//x"), tmp("tmp_fs_walk//a").str(), "x");
        testWalk(tmp("tmp_fs_walk/a/"), tmp("tmp_fs_walk/a").str(), "");
        testWalk(tmp("tmp_fs_walk/a/b.lod/"), tmp("tmp_fs_walk/a/b.lod").str(), "");
        testWalk(OePath.of("tmp_fs_doesnt_exist/a"), "", "tmp_fs_doesnt_exist/a");
        testWalk(OePath.of("/tmp_fs_doesnt_exist/a"), "/", "tmp_fs_doesnt_exist/a");
        testWalk(OePath.EMPTY, "", "");
        if (OePath.IS_WINDOWS)
            testWalk(tmp("tmp_fs_walk\\a/b.lod\\c"), tmp("tmp_fs_walk\\a/b.lod").str(), "c");
    }

    @Test
    void lsRemoveMkdirs() throws IOException {
        // A directory tree gets created, listed and removed.
        Fs.mkdirs(tmp("tmp_fs_dir/a/b"));
        assertTrue(Fs.exists(tmp("tmp_fs_dir/a/b")));
        assertEquals(new FileStat(FileType.FILE_DIRECTORY, 0), Fs.stat(tmp("tmp_fs_dir/a/b")));
        Fs.mkdirs(tmp("tmp_fs_dir/a/b")); // Already exists.

        write("tmp_fs_dir/1.txt", "");
        List<DirectoryEntry> entries = Fs.ls(tmp("tmp_fs_dir")).stream().sorted().toList();
        assertEquals(List.of(new DirectoryEntry("1.txt", FileType.FILE_REGULAR),
                new DirectoryEntry("a", FileType.FILE_DIRECTORY)), entries);

        assertTrue(Fs.remove(tmp("tmp_fs_dir")));
        assertFalse(Fs.remove(tmp("tmp_fs_dir")));
        assertFalse(Fs.exists(tmp("tmp_fs_dir")));
    }

    @Test
    void lsNonAscii() throws IOException {
        // Non-ASCII names have to come back from ls unchanged.
        String name = "\u0444\u0430\u0439\u043b.txt";
        Fs.mkdirs(tmp("tmp_fs_non_ascii"));
        write("tmp_fs_non_ascii/" + name, "");

        assertEquals(List.of(new DirectoryEntry(name, FileType.FILE_REGULAR)), Fs.ls(tmp("tmp_fs_non_ascii")));
    }

    @Test
    void lsNotADirectory() throws IOException {
        // ls throws for a path that isn't a directory.
        OePath file = write("tmp_fs_not_a_dir.txt", "lol");

        OePath missing = tmp("tmp_fs_doesnt_exist");
        OeException e = assertThrows(OeException.class, () -> Fs.ls(missing));
        assertTrue(e.getMessage().contains("Couldn't list '" + missing.str() + "': "), e.getMessage());
        assertThrows(OeException.class, () -> Fs.ls(file));

        assertThrows(OeException.class, () -> Fs.mkdirs(file));

        Fs.mkdirs(tmp("tmp_fs_empty_dir"));
        assertTrue(Fs.ls(tmp("tmp_fs_empty_dir")).isEmpty());
    }

    @Test
    void absolute() {
        // A relative path resolves against the cwd, and an absolute path stays as it is.
        OePath cwd = Fs.cwd();
        // On Windows the OS spells the cwd with backslashes, and joins add "/".
        assertEquals(cwd.resolve("a").normalized(), Fs.absolute(OePath.of("a")).normalized());
        assertEquals(cwd, Fs.absolute(cwd));
    }

    @Test
    void emptyPath() {
        // An empty path is invalid, and behaves as a path that doesn't exist and can't be created.
        assertFalse(Fs.exists(OePath.EMPTY));
        assertEquals(FileStat.INVALID, Fs.stat(OePath.EMPTY));
        assertThrows(OeException.class, () -> Fs.ls(OePath.EMPTY));
        assertFalse(Fs.remove(OePath.EMPTY));
        assertThrows(OeException.class, () -> Fs.mkdirs(OePath.EMPTY));
        assertThrows(OeException.class, () -> Fs.absolute(OePath.EMPTY));
    }

    @Test
    void tmp() {
        // The temp directory exists.
        assertEquals(FileType.FILE_DIRECTORY, Fs.stat(Fs.tmp()).type());
    }

    @Test
    void removeReadOnlyFile() throws IOException {
        // Read-only files are removed too.
        OePath file = write("read_only.txt", "lol");
        assertTrue(file.toNio().toFile().setReadOnly());

        assertTrue(Fs.remove(file));
        assertFalse(Fs.exists(file));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void removeKeepsJunctionTargets() throws IOException, InterruptedException {
        // Removing a directory with a junction in it used to delete the files in the junction's target.
        Fs.mkdirs(tmp("target"));
        write("target/keep.txt", "lol");
        Fs.mkdirs(tmp("removed"));
        Process mklink = new ProcessBuilder("cmd", "/c", "mklink", "/J",
                tmp("removed/junction").toNio().toString(), tmp("target").toNio().toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        assertEquals(0, mklink.waitFor());
        assertTrue(Fs.exists(tmp("removed/junction/keep.txt")));

        assertTrue(Fs.remove(tmp("removed")));
        assertFalse(Fs.exists(tmp("removed")));
        assertTrue(Fs.exists(tmp("target/keep.txt")));
    }
}
