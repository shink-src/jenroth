package org.jenroth.utility.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.string.Format;

class PathTest {
    private static OePath path(String str) {
        return OePath.of(str);
    }

    private static List<String> segments(String str) {
        return path(str).split().stream().map(OePath.Segment::value).toList();
    }

    private static OePath.Segment find(OePath path, String value) {
        for (OePath.Segment segment : path.split())
            if (segment.value().equals(value))
                return segment;
        return null;
    }

    private static void testJoin(String head, String tail, String result) {
        assertEquals(result, path(head).resolve(path(tail)).str(), "for '" + head + "' / '" + tail + "'");
    }

    private static void testExtension(String str, String extension, String result) {
        assertEquals(result, path(str).withExtension(extension).str(),
                "for '" + str + "' with '" + extension + "'");
    }

    @Test
    void NativeRoundTrip() {
        // Unpaired surrogates have to survive the conversion to a native path. POSIX file names are UTF-8 in Java, so
        // only Windows can represent them.
        List<String> paths = new ArrayList<>(List.of("\u043b\u043e\u043b.txt"));
        if (OePath.IS_WINDOWS)
            paths.add("lol\udc00kek.txt");
        for (String str : paths)
            assertEquals(str, OePath.fromNio(path(str).toNio()).str());
    }

    @Test
    void Composition() {
        // An empty head contributes nothing, while an empty tail leaves a trailing separator behind.
        testJoin("", "a", "a");
        testJoin("a", "", "a/");

        // Exactly one separator goes in, whether or not the head already ends with one or more.
        testJoin("a", "b", "a/b");
        testJoin("a/", "b", "a/b");
        testJoin("a//", "b", "a/b");
        testJoin("//", "x", "/x"); // A root directory stays one, it doesn't become the "//" of a UNC root on Windows.

        testJoin("a/b", "/c", "/c"); // A rooted tail replaces a head that has no root name.
        testJoin("a", "..", "a/.."); // Dot components are ordinary names here, nothing resolves them.
    }

    @Test
    void WithExtension() {
        testExtension("a/b.json", ".mm7", "a/b.mm7");
        testExtension("a/b", ".mm7", "a/b.mm7");
        testExtension("a/b.json", "", "a/b");
        testExtension("a/b.json", "mm7", "a/b.mm7"); // The leading dot is optional.
        testExtension("a.tar.gz", ".zip", "a.tar.zip"); // Only the last extension goes.
        testExtension("a/.bashrc", ".txt", "a/.bashrc.txt"); // A dotfile has no extension.
        testExtension("a.d/b", ".txt", "a.d/b.txt"); // Dots in directory names don't count.

        // A path with no file name gets the extension as its file name.
        testExtension("", ".x", ".x");
        testExtension("a/", ".x", "a/.x");

        // A name whose stem would be all dots has no extension, so that dropping the extension can't turn a file name
        // into a navigation token. The stem of "..." is "..", so "a/..." would otherwise become the parent of "a".
        testExtension("a/.", "", "a/.");
        testExtension("a/..", "", "a/..");
        testExtension("a/...", "", "a/...");
        testExtension("..a.txt", "", "..a"); // A stem that isn't all dots still splits normally.
    }

    private static void testNormalized(String str, String result) {
        OePath normal = path(str).normalized();
        assertEquals(result, normal.str(), "for '" + str + "'");
        assertTrue(normal.isNormalized(), "for '" + str + "'");
        assertEquals(normal, normal.normalized(), "for '" + str + "'");
        assertEquals(str.equals(result), path(str).isNormalized(), "for '" + str + "'");
    }

    @Test
    void Normalized() {
        // normalized() resolves separators, "." and ".." lexically, and its result is already normal.
        testNormalized("", "");
        testNormalized(".", ".");
        testNormalized("./", ".");
        testNormalized("a/..", ".");
        testNormalized("a/b", "a/b");
        testNormalized("a/b/", "a/b");
        testNormalized("a//b", "a/b");
        testNormalized("a/./b/.", "a/b");
        testNormalized("./a/b", "a/b");
        testNormalized("a/b/..", "a");
        testNormalized("a/../b", "b");
        testNormalized("a/b/../..", ".");
        testNormalized("..", "..");
        testNormalized("../..", "../..");
        testNormalized("../../", "../..");
        testNormalized("a/../../b", "../b");
        testNormalized("../a/b", "../a/b");
        testNormalized("a/.../b/...", "a/.../b/...");

        // A root directory stays, and nothing is above it.
        testNormalized("/", "/");
        testNormalized("/a//b/", "/a/b");
        testNormalized("/./a", "/a");
        testNormalized("/..", "/");
        testNormalized("/a/../..", "/");
        testNormalized("/../a", "/a");
        testNormalized("///a", "/a");

        if (OePath.IS_WINDOWS) {
            testNormalized("C:", "C:");
            testNormalized("C:/", "C:/");
            testNormalized("c:/./a", "c:/a");
            testNormalized("C:\\a\\..\\b", "C:/b");
            testNormalized("a\\b", "a/b"); // Normal form spells every separator as "/".
            testNormalized("a/b\\", "a/b");
            testNormalized("\\\\server\\share\\a", "//server/share/a");
            testNormalized("\\\\?\\C:\\a\\..\\b", "//?/C:/b");
            testNormalized("C:/a/../..", "C:/");
            testNormalized("C:..", "C:.."); // Drive relative, so the ".." climbs the current directory of drive C.
            testNormalized("C:a/../..", "C:..");
            testNormalized("//server/share", "//server/share");
            testNormalized("//server/share/a/..", "//server/share/");
            testNormalized("//server/share/..", "//server/share/");
            testNormalized("./C:/a", "C:/a"); // Dropping the "." leaves the drive letter leading.
            testNormalized("./C:.", "C:"); // The "." after the new drive goes too.
            testNormalized("./C:./a", "C:a");
            testNormalized("a/../C:/x", "C:/x"); // The drive ends up leading, so the result is absolute.
            testNormalized("//a/b", "//a/b"); // A UNC root.
            testNormalized("//?/UNC//share/a", "//?/UNC//share/a"); // An empty server, which the root keeps.
            testNormalized("//?/UNC//share/..", "//?/UNC//share/");
            testNormalized("//server//x/a", "//server/x/a"); // Win32 reads this as share "x" on "server".
            testNormalized("//server///x", "//server/x");
        } else {
            testNormalized("//a/b", "/a/b");
        }
    }

    private static void testDecomposition(String str, String parent, String name, String stem, String extension) {
        OePath p = path(str);
        assertEquals(parent, p.parent().str(), "for '" + str + "'");
        assertEquals(name, p.name(), "for '" + str + "'");
        assertEquals(stem, p.stem(), "for '" + str + "'");
        assertEquals(extension, p.extension(), "for '" + str + "'");
    }

    @Test
    void Decomposition() {
        // parent, name, stem and extension split a path lexically.
        testDecomposition("", "", "", "", "");
        testDecomposition(".", ".", ".", ".", "");
        testDecomposition("b", ".", "b", "b", "");
        testDecomposition("b.c", ".", "b.c", "b", ".c");
        testDecomposition("a/b", "a", "b", "b", "");
        testDecomposition("a/b.c", "a", "b.c", "b", ".c");
        testDecomposition("a/", "a", "", "", "");
        testDecomposition("1/2/3/xyz.txt", "1/2/3", "xyz.txt", "xyz", ".txt");
        testDecomposition("x.y/z.f/a.b.c.d", "x.y/z.f", "a.b.c.d", "a.b.c", ".d");
        testDecomposition("x/y/z/some.", "x/y/z", "some.", "some", ".");
        testDecomposition(".hidden", ".", ".hidden", ".hidden", "");
        testDecomposition("..", ".", "..", "..", "");
        testDecomposition("../..", "..", "..", "..", "");
        testDecomposition("..wat", ".", "..wat", "..wat", ""); // The stem would be ".", all dots, so no extension.
        testDecomposition("a/...", "a", "...", "...", "");

        // The parent keeps the root.
        testDecomposition("/", "/", "", "", "");
        testDecomposition("/a", "/", "a", "a", "");
        testDecomposition("/a/b", "/a", "b", "b", "");
        if (OePath.IS_WINDOWS) {
            testDecomposition("C:", "C:", "", "", "");
            testDecomposition("C:/", "C:/", "", "", "");
            testDecomposition("C:/a.txt", "C:/", "a.txt", "a", ".txt");
            testDecomposition("C:a", "C:", "a", "a", "");
            testDecomposition("//server/share/a", "//server/share/", "a", "a", "");
            testDecomposition("//?/UNC//share/a", "//?/UNC//share/", "a", "a", "");
        }
    }

    private static void testRoot(String str, String root) {
        assertEquals(root, path(str).root(), "for '" + str + "'");
    }

    @Test
    void Root() {
        // root() is the root name and root directory a path starts with.
        testRoot("", "");
        testRoot("a/b", "");
        testRoot("/", "/");
        testRoot("/a", "/");
        if (OePath.IS_WINDOWS) {
            testRoot("C:", "C:");
            testRoot("C:a", "C:");
            testRoot("C:/a", "C:/");
            testRoot("//server/share/a", "//server/share/");
            testRoot("//?/UNC//share/a", "//?/UNC//share/");
            testRoot("\\\\server\\share\\a", "\\\\server\\share\\");
            testRoot("C:\\a", "C:\\");
        }
    }

    @Test
    void Split() {
        // split() yields the segments after the root, with no empty ones.
        assertTrue(segments("").isEmpty());
        assertTrue(OePath.EMPTY.split().isEmpty());
        assertTrue(segments("/").isEmpty());
        assertTrue(segments("///").isEmpty());
        assertEquals(List.of("a", "b"), segments("a//b/"));
        assertEquals(List.of("a", "b"), segments("/a//b//"));
        assertEquals(List.of("a"), segments("a"));
        assertEquals(List.of("..", "a", "b"), segments("../a/b"));
        assertEquals(List.of("a", "b"), segments("/a/b")); // The root isn't a segment.
        if (OePath.IS_WINDOWS) {
            assertEquals(List.of("a"), segments("C:/a"));
            assertEquals(List.of("a"), segments("C:a"));
            assertTrue(segments("//server/share").isEmpty()); // The share is part of the root.
        }

        OePath path = path("a/b/c");
        assertEquals("b/c", path.tailAt(find(path, "b")).str());
    }

    // tailAt and tailAfter of the segment with the given text.
    private static List<String> tails(String str, String at) {
        OePath path = path(str);
        OePath.Segment segment = find(path, at);
        if (segment == null)
            return List.of("", "");
        return List.of(path.tailAt(segment).str(), path.tailAfter(segment).str());
    }

    @Test
    void Tails() {
        // tailAt starts at a segment, tailAfter starts after it and its separators.
        assertEquals(List.of("a/b/c", "b/c"), tails("a/b/c", "a"));
        assertEquals(List.of("b/c", "c"), tails("a/b/c", "b"));
        assertEquals(List.of("c", ""), tails("a/b/c", "c"));
        assertEquals(List.of("a/b", "b"), tails("/a/b", "a")); // The root isn't part of a tail.
        assertEquals(List.of("a//b//", "b//"), tails("a//b//", "a")); // tailAfter drops the whole run of separators.
        assertEquals(List.of("b//", ""), tails("a//b//", "b")); // tailAt keeps what follows, separators included.
        if (OePath.IS_WINDOWS) {
            assertEquals(List.of("a/b", "b"), tails("C:/a/b", "a"));
            assertEquals(List.of("b/\\c", "c"), tails("a\\b/\\c", "b"));
            assertEquals("c:", path(tails("a/c:b", "a").get(1)).root()); // A segment can be a drive.
        }

        // A null segment gives everything after the root.
        assertEquals("a/b/c", path("a/b/c").tailAfter(null).str());
        assertEquals("a/b", path("/a/b").tailAfter(null).str());
    }

    // headAt and headBefore of the segment with the given text.
    private static List<String> heads(String str, String at) {
        OePath path = path(str);
        OePath.Segment segment = find(path, at);
        if (segment == null)
            return List.of("", "");
        return List.of(path.headAt(segment).str(), path.headBefore(segment).str());
    }

    @Test
    void Heads() {
        // headAt ends at a segment, headBefore ends before it and its separators, but keeps the root.
        assertEquals(List.of("a", ""), heads("a/b/c", "a"));
        assertEquals(List.of("a/b", "a"), heads("a/b/c", "b"));
        assertEquals(List.of("a/b/c", "a/b"), heads("a/b/c", "c"));
        assertEquals(List.of("/a", "/"), heads("/a/b", "a")); // The root is part of a head.
        assertEquals(List.of("a//b", "a"), heads("a//b//", "b")); // headBefore drops the whole run of separators.

        // A null segment gives just the root.
        assertEquals("", path("a/b").headAt(null).str());
        assertEquals("/", path("/a/b").headAt(null).str());
        if (OePath.IS_WINDOWS) {
            assertEquals(List.of("C:/a", "C:/"), heads("C:/a/b", "a"));
            assertEquals(List.of("C:a", "C:"), heads("C:a", "a"));
            assertEquals(List.of("a\\/b", "a"), heads("a\\/b", "b"));
        }
    }

    private static void expectRejoins(OePath path, OePath head, OePath tail) {
        String str = path.str();
        assertTrue(str.startsWith(head.str()) && str.endsWith(tail.str())
                && head.str().length() + tail.str().length() <= str.length(), str);
        String gap = str.substring(head.str().length(), str.length() - tail.str().length());
        assertTrue(gap.chars().allMatch(c -> OePath.isPathSeparator((char) c)),
                "path '" + str + "', gap '" + gap + "'");
    }

    @Test
    void HeadsAndTailsRejoin() {
        // A head and a tail split at the same place give back the whole path, with only separators between them.
        List<String> paths = new ArrayList<>(List.of("", "a", "a/b/c", "/", "/a/b", "a//b//", "/a/"));
        if (OePath.IS_WINDOWS)
            paths.addAll(List.of("C:/a/b", "C:a/b", "C:", "a\\b/\\c", "//server/share/a"));
        for (String str : paths) {
            OePath path = path(str);
            expectRejoins(path, path.headAt(null), path.tailAfter(null));
            for (OePath.Segment segment : path.split()) {
                expectRejoins(path, path.headBefore(segment), path.tailAt(segment));
                expectRejoins(path, path.headAt(segment), path.tailAfter(segment));
            }
        }
    }

    private static void testAppend(String head, String tail, String result) {
        assertEquals(result, path(head).resolve(tail).str(), "for '" + head + "' and '" + tail + "'");
        assertEquals(result, path(head).resolve(path(tail)).str(), "for '" + head + "' and '" + tail + "'");
    }

    @Test
    void Append() {
        testAppend("", "a", "a");
        testAppend("a", "", "a/");
        testAppend("a", "b/c", "a/b/c");
        testAppend("a/", "b", "a/b");
        testAppend("/", "a", "/a");
        testAppend("a", "/b", "/b");
        if (OePath.IS_WINDOWS) {
            testAppend("C:", "a", "C:/a");
            testAppend("a\\", "b", "a\\b");
            testAppend("C:\\a", "b", "C:\\a/b");
            testAppend("C:/a", "D:b", "D:b");
            testAppend("C:/a", "c:b", "C:/a/b");
        }

        String longName = "x".repeat(40);
        OePath self = path(longName);
        assertEquals(longName + "/" + longName, self.resolve(self).str());

        String otherName = "y".repeat(40);
        OePath tailed = path(longName + "/" + otherName);
        assertEquals(longName + "/" + otherName + "/" + otherName,
                tailed.resolve(tailed.tailAt(tailed.split().get(1))).str());

        assertEquals("a/b", path("a").resolve("b").str());
        assertEquals("a/a/a/b", path("a").resolve("a").resolve("a").resolve("b").str());
        assertEquals(path("a/b/c"), path("a").resolve(path("b/c")));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void WindowsRoots() {
        assertEquals("a\\b", path("a\\b").str()); // Kept as given, though both slashes separate components on Windows.
        assertEquals("b", path("a\\b").name());
        assertEquals("a", path("a\\b").parent().str());
        assertEquals(List.of("a", "b", "c"), segments("a\\b/c"));

        testExtension("a", ".b\\c", "a.b\\c");

        testJoin("a/\\", "b", "a/b"); // A run of separators keeps its first one, spelled as given.
        testJoin("a\\/", "b", "a\\b");
        testJoin("C:/a", "D:/b", "D:/b"); // Another drive replaces everything.
        testJoin("C:/a", "/b", "C:/b"); // A rooted tail keeps our drive.
        testJoin("C:/a", "D:b", "D:b"); // Another drive replaces, even a relative one.

        // Drive letters are case-insensitive, so a tail in the other case names the same drive.
        testJoin("C:/a", "c:b", "C:/a/b");
        testJoin("C:", "c:b", "C:/b");

        // A drive letter is an ASCII letter of either case followed by a colon, and nothing else is one.
        testJoin("c:/a", "/b", "c:/b");
        testJoin("Ab", "c", "Ab/c");
        testJoin("1:/a", "/b", "/b");
        testJoin("C:/a", "///b", "C:///b"); // Three slashes start no UNC root.

        // A bare drive letter takes a separator like any other root name. Drive-relative "C:x" has to be spelled out.
        testJoin("C:", "b", "C:/b");

        // A bare server name is already absolute. So a separator goes in after it, and as a tail it replaces the head.
        testJoin("//server", "share", "//server/share");
        testJoin("//server/share", "//server", "//server");

        // The share is part of the root name, so a rooted tail stays on the share rather than climbing to the server.
        testJoin("//server/share/a", "/b", "//server/share/b");

        // Extended-length root names are "//?/C:" and "//?/UNC/server/share", and a rooted tail keeps them too.
        testJoin("//?/UNC/server/share/a", "/b", "//?/UNC/server/share/b");
        testJoin("//?/C:/Games", "/anims", "//?/C:/anims");

        // Win32 opens a share after "//./" too, and reads "UNC" in any case, so a rooted tail stays on the share there.
        testJoin("//?/unc/server/share/a", "/b", "//?/unc/server/share/b");
        testJoin("//./UNC/server/share/a", "/b", "//./UNC/server/share/b");
        testJoin("//?/uNc/server/share/a", "/b", "//?/uNc/server/share/b");
        testJoin("//?/UNCx/server/share/a", "/b", "//?/UNCx/b"); // Not "UNC".
        testJoin("//./C:/Games", "/anims", "//./C:/anims");

        // Win32 collapses doubled separators in a plain UNC root, so "//server//x" is share "x" on "server". After
        // "//?/" it doesn't, and a missing component ends the root name early.
        testJoin("//server//x", "/b", "//server//x/b");
        testJoin("//server///x", "/b", "//server///x/b");
        testJoin("//server//", "/b", "//server/b");
        testJoin("//?/UNC/", "/b", "//?/UNC/b");
        testJoin("//?/UNC//share/a", "/b", "//?/UNC//share/b"); // An empty component after "//?/" is still one.

        // Extended-length and device paths go to Win32 with backslashes. Java drops "\\?\" from a parsed path, and adds
        // it back itself for paths over MAX_PATH.
        testNative("//?/C:/Games", "C:\\Games");
        testNative("//./UNC/server/share/f", "\\\\.\\UNC\\server\\share\\f");
        testNative("C:/Games/MM7", "C:\\Games\\MM7"); // Java spells every separator of a native path as "\".
        assertEquals("C:\\a\\b", OePath.fromNio(Path.of("C:\\a\\b")).str());
        testNative("\\\\?\\C:/Games", "C:\\Games"); // Either spelling of the prefix.

        // A root name is never a file name, so a dot inside one doesn't start an extension.
        testExtension("//ser.ver/sh.are", "", "//ser.ver/sh.are");
        testExtension("//ser.ver/sh.are/a.txt", "", "//ser.ver/sh.are/a");

        // A UNC root name has no file name, so an extension starts one under it rather than renaming the share.
        testExtension("//server/share", ".x", "//server/share/.x");
    }

    private static void testNative(String str, String result) {
        assertEquals(result, path(str).toNio().toString(), "for '" + str + "'");
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void ExtendedLengthReachesWin32() {
        // Win32 only honors a literal "\\?\". With forward slashes a path over MAX_PATH fails to open. Java drops the
        // prefix and adds it back only for long paths, so a trailing dot gets stripped off the file name either way.

        // A single component is capped at 255 characters, so it takes two to get over MAX_PATH wherever temp is.
        OePath dir = Fs.tmp().resolve("oe_" + "d".repeat(150));
        OePath prefixed = path("//?/" + dir.str());
        Fs.mkdirs(dir);
        try {
            String name = "oe_" + "x".repeat(150) + ".txt";
            new FileOutputStream(prefixed.resolve(name)).close();

            // Not exists(), which would look the name up the same way the write did. A listing shows the name on disk.
            assertEquals(List.of(new DirectoryEntry(name, FileType.FILE_REGULAR)), Fs.ls(prefixed), name);
            assertTrue(Fs.remove(prefixed.resolve(name)), name);
        } finally {
            Fs.remove(prefixed);
        }
    }

    @Test
    void DisplayString() {
        assertEquals("a/b/\u043b\u043e\u043b.txt", path("a/b/\u043b\u043e\u043b.txt").displayString());

        // Unpaired surrogates come out as replacement characters.
        String display = path("lol\udc00kek.txt").displayString();
        assertTrue(display.startsWith("lol"));
        assertTrue(display.endsWith("kek.txt"));
        assertTrue(display.contains("\ufffd"));
        assertFalse(display.contains("\udc00"));
    }

    @Test
    void Comparison() {
        // Paths compare as their stored strings, so a trailing or doubled separator or a backslash makes a different
        // path, and "a/b" sorts after "a.b".
        assertNotEquals(path("a"), path("a/"));
        assertNotEquals(path("a\\b"), path("a/b"));
        assertTrue(path("a").compareTo(path("b")) < 0);
        assertTrue(path("a/b").compareTo(path("a.b")) > 0);
        assertEquals(path("a/b"), path("a/b"));
        assertTrue(path("a/b").compareTo(path("b")) < 0);
        assertTrue(path("b").compareTo(path("a/b")) > 0);
    }

    @Test
    void Hash() {
        OePath path = path("a/b");
        assertEquals(path("a/b").hashCode(), path.hashCode());
        assertEquals(path("a").hashCode(), path.parent().hashCode());

        Set<OePath> paths = new HashSet<>(Set.of(path("a/b")));
        assertTrue(paths.contains(path.parent().resolve("b")));
        assertTrue(paths.contains(path));
    }

    @Test
    void IsEmpty() {
        assertTrue(OePath.EMPTY.isEmpty());
        assertTrue(new OePath("").isEmpty());
        assertFalse(path("a").isEmpty());
    }

    @Test
    void Format() {
        assertEquals("[   a/b]", Format.format("[{:>6}]", path("a/b")));
        assertEquals("[     a]", Format.format("[{:>6}]", path("a/b").parent()));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void PosixSyntax() {
        // Backslashes and Windows roots are ordinary text on POSIX, where the only separator is a forward slash.
        assertEquals("a\\b", path("a\\b").str());
        assertEquals("", path("C:/a").root());
        assertEquals(".", path("C:a").parent().str());
        testExtension("a.b\\c", "", "a"); // One file name, so ".b\c" is its extension.
        testExtension("C:", ".x", "C:.x");
        testExtension("//a.b", "", "//a");
    }
}
