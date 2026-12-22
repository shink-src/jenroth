package org.jenroth.utility.string;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

class JoinTest {
    @Test
    void joinVararg() {
        assertEquals("/123321", Join.join("", '/', "123", new StringBuilder("321")));
    }

    @Test
    void joinContainer() {
        List<String> v1 = List.of("1", "2");
        assertEquals("1/2", Join.join(v1, '/'));

        List<String> v2 = List.of();
        assertEquals("", Join.join(v2, '/'));

        List<CharSequence> v3 = List.of("1", "2");
        assertEquals("1/2", Join.join(v3, '/'));

        Set<String> v4 = new TreeSet<>(List.of("4", "1", "99"));
        assertEquals("1/4/99", Join.join(v4, '/'));
    }

    @Test
    void joinRange() {
        List<String> v1 = List.of("1", "2", "3");

        Iterable<String> filtered = v1.stream().filter(s -> !s.equals("2"))::iterator;
        assertEquals("1:3", Join.join(filtered, ':'));
    }
}
