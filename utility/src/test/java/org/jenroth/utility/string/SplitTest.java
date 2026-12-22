package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

class SplitTest {
    @Test
    void SplitToVector() {
        assertEquals(List.of("aa", "bb", "cc"), Split.by("aa;bb;cc", ';'));
        assertEquals(List.of("ABC"), Split.by("ABC", ';'));
        assertEquals(List.of("A", ""), Split.by("AB", 'B'));
        assertEquals(List.of("", ""), Split.by(";", ';'));
        assertEquals(List.of(""), Split.by("", ';'));
    }

    @Test
    void ConverToContainer() {
        String s = "1;2;3";

        assertEquals(List.of("1", "2", "3"), Split.by(s, ';'));
        assertEquals(new TreeSet<>(List.of("1", "2", "3")), new TreeSet<>(Split.by(s, ';')));
        assertEquals(Set.of("1", "2", "3"), new HashSet<>(Split.by(s, ';')));
    }

    @Test
    void NonNullTerminated() {
        String sv = "1,2,3,4,5,6,7,8,9,10".substring(0, 9);

        assertEquals(List.of("1", "2", "3", "4", "5"), Split.by(sv, ','));
    }

    @Test
    void AssignToVector() {
        // Test that assignment to vector works (not just initialization).
        List<String> v;
        v = Split.by("a,b,c", ',');
        assertEquals(List.of("a", "b", "c"), v);

        v = Split.by("x.y", '.');
        assertEquals(List.of("x", "y"), v);
    }

    @Test
    void SplitToStringVector() {
        assertEquals(List.of("aa", "bb", "cc"), Split.by("aa;bb;cc", ';'));
        assertEquals(List.of("ABC"), Split.by("ABC", ';'));
        assertEquals(List.of(""), Split.by("", ';'));
    }

    @Test
    void StringSeparator() {
        // Basic \r\n splitting.
        assertEquals(List.of("line1", "line2", "line3"), Split.by("line1\r\nline2\r\nline3", "\r\n"));

        // Lone \n is NOT a separator.
        assertEquals(List.of("line1\nline2", "line3"), Split.by("line1\nline2\r\nline3", "\r\n"));

        // Lone \r is NOT a separator.
        assertEquals(List.of("line1\rline2", "line3"), Split.by("line1\rline2\r\nline3", "\r\n"));

        // Empty string.
        assertEquals(List.of(""), Split.by("", "\r\n"));

        // Single \r\n.
        assertEquals(List.of("", ""), Split.by("\r\n", "\r\n"));

        // Trailing \r\n.
        assertEquals(List.of("line1", "line2", ""), Split.by("line1\r\nline2\r\n", "\r\n"));

        // Multiple consecutive \r\n.
        assertEquals(List.of("line1", "", "line2"), Split.by("line1\r\n\r\nline2", "\r\n"));

        // No separator found.
        assertEquals(List.of("single line"), Split.by("single line", "\r\n"));

        // Multi-char separator other than \r\n.
        assertEquals(List.of("a", "b", "c"), Split.by("a::b::c", "::"));

        // Separator at start.
        assertEquals(List.of("", "a", "b"), Split.by("::a::b", "::"));

        // Separator longer than 2 chars.
        assertEquals(List.of("a", "b", "c"), Split.by("a<=>b<=>c", "<=>"));

        // Partial match of separator.
        assertEquals(List.of("a<=b", "c"), Split.by("a<=b<=>c", "<=>"));
    }

    @Test
    void ViewInterfaceMethods() {
        List<String> chunks = Split.by("header;a;b;c", ';');
        assertEquals(List.of("a", "b", "c"), chunks.subList(1, chunks.size()));
    }
}
