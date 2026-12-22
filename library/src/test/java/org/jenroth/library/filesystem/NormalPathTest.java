package org.jenroth.library.filesystem;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.system.OePath;

class NormalPathTest {
    @Test
    void Normalizes() {
        // NormalPath brings a path to normal form, with a backslash as a separator on every platform.
        testNormalizes("", "");
        testNormalizes(".", "");
        testNormalizes("./", "");
        testNormalizes("a/..", "");
        testNormalizes("a/b", "a/b");
        testNormalizes("a\\b", "a/b");
        testNormalizes("./a//b/", "a/b");
        testNormalizes("/a/..", "/");
    }

    @Test
    void DotDotStopsAtRoot() {
        // ".." with nothing left to climb out of stays at the root.
        testNormalizes("..", "");
        testNormalizes("../..", "");
        testNormalizes("a/../..", "");
        testNormalizes("../a", "a");
        testNormalizes("..\\a", "a");
        testNormalizes("a/../../b/c", "b/c");
        testNormalizes("./..", "");
        testNormalizes("../.", "");
        if (OePath.IS_WINDOWS)
            testNormalizes("../C:.", "C:"); // Dropping the ".." exposes a drive, and the result is still normalized.
    }

    @Test
    void IsAccessible() {
        // A file system can act on a path that has no root, and on Windows has no segment starting with a drive.
        testAccessible("", true);
        testAccessible("a", true);
        testAccessible("a/b", true);
        testAccessible("/", false);
        testAccessible("/a", false);
        testAccessible("\\a", false);
        if (OePath.IS_WINDOWS) {
            testAccessible("C:/a", false);
            testAccessible("C:a", false);
            testAccessible("./C:/a", false);
            testAccessible("a/c:b", false); // The tail at "c:b" has a root of its own.
            testAccessible("a/C:", false);
            testAccessible("C:", false);
            testAccessible("//server/share/a", false);
            testAccessible("C:..", false);
            testAccessible("../C:a", false);
            testAccessible("a/b:c", false);
            testAccessible("a/bc:d", true);
        } else {
            testAccessible("C:/a", true);
            testAccessible("a/c:b", true);
        }
    }

    @Test
    void Join() {
        // Joining accessible paths gives a normal path, and an empty side adds no separator.
        testJoin("", "", "");
        testJoin("", "b", "b");
        testJoin("a", "", "a");
        testJoin("a", "b", "a/b");
        testJoin("a/b", "c/d", "a/b/c/d");
    }

    private static void testNormalizes(String path, String result) {
        assertEquals(result, new NormalPath(path).str(), "for '" + path + "'");
    }

    private static void testAccessible(String path, boolean result) {
        assertEquals(result, new NormalPath(path).isAccessible(), "for '" + path + "'");
    }

    private static void testJoin(String head, String tail, String result) {
        assertEquals(result, new NormalPath(head).resolve(new NormalPath(tail)).str(),
                "for '" + head + "' and '" + tail + "'");
    }
}
