package org.jenroth.testing.extensions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collection;

import org.junit.jupiter.api.function.Executable;

/**
 * Containment assertions for strings and collections, tapes included.
 */
public final class ExpectExtensions {
    private ExpectExtensions() {}

    public static void expectContains(String haystack, CharSequence needle) {
        assertTrue(haystack.contains(needle), () -> "'" + haystack + "' doesn't contain '" + needle + "'");
    }

    public static void expectContains(Collection<?> haystack, Object needle) {
        assertTrue(haystack.contains(needle), () -> haystack + " doesn't contain " + needle);
    }

    public static void expectMisses(String haystack, CharSequence needle) {
        assertFalse(haystack.contains(needle), () -> "'" + haystack + "' contains '" + needle + "'");
    }

    public static void expectMisses(Collection<?> haystack, Object needle) {
        assertFalse(haystack.contains(needle), () -> haystack + " contains " + needle);
    }

    public static void expectContainsAll(Collection<?> haystack, Iterable<?> needles) {
        for (Object needle : needles)
            expectContains(haystack, needle);
    }

    public static void expectContainsAll(Collection<?> haystack, Object... needles) {
        expectContainsAll(haystack, Arrays.asList(needles));
    }

    public static void expectContainsAny(Collection<?> haystack, Collection<?> needles) {
        assertTrue(needles.stream().anyMatch(haystack::contains), () -> haystack + " contains none of " + needles);
    }

    public static void expectContainsAny(Collection<?> haystack, Object... needles) {
        expectContainsAny(haystack, Arrays.asList(needles));
    }

    public static void expectMissesAll(Collection<?> haystack, Iterable<?> needles) {
        for (Object needle : needles)
            expectMisses(haystack, needle);
    }

    public static void expectMissesAll(Collection<?> haystack, Object... needles) {
        expectMissesAll(haystack, Arrays.asList(needles));
    }

    public static void expectThrowMessage(Executable statement, String message) {
        Exception e = assertThrows(Exception.class, statement);
        expectContains(String.valueOf(e.getMessage()), message);
    }
}
