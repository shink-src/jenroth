package org.jenroth.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class SegmentTest {
    private enum Index implements IntEnum {
        AA, BB, CC;

        @Override
        public int value() {
            return ordinal();
        }
    }

    @Test
    void iteration() {
        int counter = 0;
        for (Index ignored : Segment.of(Index.AA, Index.CC))
            counter++;
        assertEquals(3, counter);

        counter = 0;
        for (Index ignored : Segment.of(Index.AA, Index.AA))
            counter++;
        assertEquals(1, counter);

        List<Integer> v = new ArrayList<>();
        for (int i : Segment.of(0, 99))
            v.add(i);
        assertEquals(IntStream.range(0, 100).boxed().toList(), v);
    }

    @Test
    void contains() {
        Segment<Integer> seg = Segment.of(0, 2);

        assertFalse(seg.contains(-1));
        assertTrue(seg.contains(0));
        assertTrue(seg.contains(1));
        assertTrue(seg.contains(2));
        assertFalse(seg.contains(3));
    }

    @Test
    void constexpr() {
        Segment<Integer> seg = Segment.of(0, 2);
        boolean b = seg.contains(1);

        assertTrue(b);
    }

    @Test
    void empty() {
        Segment<Integer> emptySegment = Segment.empty();

        assertFalse(emptySegment.contains(0));
        assertFalse(emptySegment.contains(1));
        for (Integer ignored : emptySegment)
            fail();
        assertEquals(0, emptySegment.size());
    }

    @Test
    void size() {
        Segment<Integer> segment = Segment.of(1, 3);
        assertEquals(3, segment.size());
    }
}
