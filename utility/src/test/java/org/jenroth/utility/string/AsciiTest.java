package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AsciiTest {
    @Test
    void toLowerUpperString() {
        assertEquals("123", Ascii.toLower("123"));
        assertEquals("abcd", Ascii.toLower("ABCd"));
        assertEquals("z", Ascii.toLower("z"));
        assertEquals("123", Ascii.toUpper("123"));
        assertEquals("ABCD", Ascii.toUpper("ABCd"));
        assertEquals("Z", Ascii.toUpper("Z"));

        // toLower/toUpper should do nothing for non-ascii chars.
        for (int i = 128; i < 255; i++) {
            String string = String.valueOf((char) i);
            assertEquals(string, Ascii.toLower(string));
            assertEquals(string, Ascii.toUpper(string));
        }
    }

    @Test
    void noCaseEquals() {
        assertFalse(Ascii.noCaseEquals("abc", "abcd"));
        assertFalse(Ascii.noCaseEquals("abd", "abc"));
        assertTrue(Ascii.noCaseEquals("abc", "abc"));
        assertTrue(Ascii.noCaseEquals("ABC", "abc"));
        assertTrue(Ascii.noCaseEquals("Abc", "abC"));
        assertTrue(Ascii.noCaseEquals("123ab..?z", "123Ab..?Z"));
        assertTrue(Ascii.noCaseEquals("", ""));
        assertFalse(Ascii.noCaseEquals("", "Z"));
        assertFalse(Ascii.noCaseEquals("@", "`")); // \x40 vs \x60
    }

    @Test
    void noCaseCompare() {
        assertTrue(Ascii.noCaseCompare("A", "AB") < 0);
        assertTrue(Ascii.noCaseCompare("AB", "A") > 0);
        assertTrue(Ascii.noCaseCompare("a", "B") < 0);
        assertTrue(Ascii.noCaseCompare("B", "a") > 0);
        assertEquals(0, Ascii.noCaseCompare("b", "B"));
        assertEquals(0, Ascii.noCaseCompare("", ""));
        assertTrue(Ascii.noCaseCompare("@", "`") < 0);
    }

    @Test
    void noCaseLess() {
        assertTrue(Ascii.noCaseLess("A", "AB"));
        assertFalse(Ascii.noCaseLess("AB", "A"));
        assertTrue(Ascii.noCaseLess("a", "B"));
        assertFalse(Ascii.noCaseLess("B", "a"));
        assertFalse(Ascii.noCaseLess("b", "B"));
        assertFalse(Ascii.noCaseLess("B", "b"));
        assertTrue(Ascii.noCaseLess("@", "`"));
    }

    @Test
    void toPrintable() {
        assertEquals("123.", Ascii.toPrintable("123\u00FF", '.'));
    }
}
