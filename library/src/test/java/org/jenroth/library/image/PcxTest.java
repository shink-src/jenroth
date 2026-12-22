package org.jenroth.library.image;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.utility.memory.Blob;

class PcxTest {
    @Test
    void DecodeSize() {
        // decodeSize() reads the same size from the header that decode() produces.
        for (Sizei size : new Sizei[] {new Sizei(1, 1), new Sizei(3, 2), new Sizei(17, 64)}) {
            Blob data = Pcx.encode(RgbaImage.solid(new Color(10, 20, 30), size));
            assertEquals(size, Pcx.decodeSize(data));
            assertEquals(size, Pcx.decode(data).size());
        }
    }
}
