package org.jenroth.library.image;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.utility.memory.Blob;

class PngTest {
    @Test
    void DecodeSize() {
        // decodeSize() reads the same size from the header that decode() produces.
        for (Sizei size : new Sizei[] {new Sizei(1, 1), new Sizei(3, 2), new Sizei(17, 64)}) {
            Blob data = Png.encode(RgbaImage.solid(new Color(10, 20, 30), size));
            assertEquals(size, Png.decodeSize(data));
            assertEquals(size, Png.decode(data).size());
        }
    }

    @Test
    void RoundTrip() {
        // Pixels survive encoding and decoding, including filtered rows and the multi-chunk zlib stream.
        RgbaImage image = RgbaImage.uninitialized(97, 131);
        for (int i = 0; i < image.pixels().length; i++)
            image.pixels()[i] = i * 0x9E3779B9 + (i / 7 << 8);
        assertEquals(image, Png.decode(Png.encode(image)));

        GrayscaleImage gray = GrayscaleImage.uninitialized(300, 200);
        for (int i = 0; i < gray.pixels().length; i++)
            gray.pixels()[i] = (byte) (i * 31 + i / 300);
        RgbaImage decoded = Png.decode(Png.encode(gray));
        assertEquals(gray.size(), decoded.size());
        for (int y = 0; y < gray.height(); y++)
            for (int x = 0; x < gray.width(); x++)
                assertEquals(new Color(gray.get(x, y), gray.get(x, y), gray.get(x, y)), decoded.get(x, y));
    }
}
