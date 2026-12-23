package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.system.OePath;

class FormatTest {
    // Expected values are what fmt prints for the same format strings and arguments.

    @Test
    void replacementFields() {
        assertEquals("1 of 2", Format.format("{} of {}", 1, 2));
        assertEquals("b a", Format.format("{1} {0}", "a", "b"));
        assertEquals("{x}", Format.format("{{{}}}", "x"));
        assertEquals("a/b", Format.format("{::}", OePath.of("a/b")));
        assertEquals("[   a/b]", Format.format("[{:>6}]", OePath.of("a/b")));
    }

    @Test
    void malformedFormatStrings() {
        assertThrows(IllegalArgumentException.class, () -> Format.format("{}"));
        assertThrows(IllegalArgumentException.class, () -> Format.format("{", 1));
        assertThrows(IllegalArgumentException.class, () -> Format.format("}", 1));
        assertThrows(IllegalArgumentException.class, () -> Format.format("{:q}", 1));
    }

    @Test
    void integers() {
        assertEquals("05", Format.format("{:02}", 5));
        assertEquals("0A", Format.format("{:02X}", 10));
        assertEquals("-0005", Format.format("{:05}", -5));
        assertEquals("    5", Format.format("{:>05}", 5));
        assertEquals("0x00ff", Format.format("{:#06x}", 255));
        assertEquals("-ff", Format.format("{:x}", -255));
        assertEquals("+5", Format.format("{:+}", 5));
        assertEquals(" 5", Format.format("{: }", 5));
        assertEquals("5    |", Format.format("{:<5}|", 5));
        assertEquals("-9223372036854775808", Format.format("{}", Long.MIN_VALUE));
    }

    @Test
    void strings() {
        assertEquals("    a", Format.format("{:>5}", "a"));
        assertEquals("  a  ", Format.format("{:^5}", "a"));
        assertEquals("a----", Format.format("{:-<5}", "a"));
        assertEquals("ab", Format.format("{:.2}", "abc"));
        assertEquals("a", Format.format("{}", 'a'));
        assertEquals("97", Format.format("{:d}", 'a'));
        assertEquals("true", Format.format("{}", true));
        assertEquals("1", Format.format("{:d}", true));
    }

    @Test
    void shortestFloats() {
        assertEquals("1", Format.format("{}", 1.0f));
        assertEquals("0.1", Format.format("{}", 0.1f));
        assertEquals("100", Format.format("{}", 100.0));
        assertEquals("-0", Format.format("{}", -0.0));
        assertEquals("0.0001", Format.format("{}", 0.0001));
        assertEquals("1e-05", Format.format("{}", 0.00001));
        assertEquals("1000000000000000", Format.format("{}", 1e15));
        assertEquals("1e+16", Format.format("{}", 1e16));
        assertEquals("1.5e+20", Format.format("{}", 1.5e20f));
    }

    @Test
    void floatsWithPrecision() {
        assertEquals("1.00", Format.format("{:.2f}", 1.005));
        assertEquals("1.500000", Format.format("{:f}", 1.5f));
        assertEquals(" 1.5000", Format.format("{: .4f}", 1.5));
        assertEquals("3.142", Format.format("{:.4g}", 3.14159));
        assertEquals("1.2e-01", Format.format("{:.1e}", 0.125));
        assertEquals("1.250000E-01", Format.format("{:E}", 0.125));
        assertEquals("1.000000e+02", Format.format("{:e}", 100.0));
        assertEquals("-001.50", Format.format("{:07.2f}", -1.5));
    }

    @Test
    void nonFiniteFloats() {
        assertEquals("inf       ", Format.format("{:10}", Float.POSITIVE_INFINITY));
        assertEquals("       inf", Format.format("{:010}", Float.POSITIVE_INFINITY));
        assertEquals("  -inf", Format.format("{:>6}", Double.NEGATIVE_INFINITY));
        assertEquals("nan", Format.format("{}", Double.NaN));
        assertEquals("INF", Format.format("{:F}", Double.POSITIVE_INFINITY));
    }

    @Test
    void customFormatter() {
        Format.Custom custom = spec -> "<" + spec + ">";
        assertEquals("<> <:x>", Format.format("{} {::x}", custom, custom));
    }

    @Test
    void sprintf() {
        assertEquals("5 items, 100%", Format.sprintf("%d items, %lu%%", 5, 100L));
        assertEquals("ab   |   ab", Format.sprintf("%-5s|%5s", "ab", "ab"));
        assertEquals("-0005", Format.sprintf("%05d", -5));
        assertEquals("5    |", Format.sprintf("%-05d|", 5));
        assertEquals("+3", Format.sprintf("%+d", 3));
        assertEquals("ffffffff", Format.sprintf("%x", -1));
        assertEquals("4294967295", Format.sprintf("%u", -1));
        assertEquals("0 0xff", Format.sprintf("%#x %#x", 0, 255));
        assertEquals("005|  005", Format.sprintf("%.3d|%05.3d", 5, 5));
        assertEquals("A", Format.sprintf("%c", 65));
        assertEquals("1.50 7", Format.sprintf("%.2f %s", 1.5f, 7));
        assertEquals("1", Format.sprintf("%d", 1, 2));
    }

    @Test
    void sprintfErrors() {
        assertThrows(IllegalArgumentException.class, () -> Format.sprintf("%d"));
        assertThrows(IllegalArgumentException.class, () -> Format.sprintf("100%", 1));
        assertThrows(IllegalArgumentException.class, () -> Format.sprintf("%q", 1));
    }
}
