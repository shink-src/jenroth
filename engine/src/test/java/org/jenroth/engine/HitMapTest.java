package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.ImageLoader;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;

class HitMapTest {
    private static GraphicsImage solid(Color color) {
        return GraphicsImage.create(new ImageLoader("test") {
            @Override
            public RgbaImage loadRgba() {
                return RgbaImage.solid(color, 2, 2);
            }

            @Override
            public Sizei loadSize() {
                return new Sizei(2, 2);
            }
        });
    }

    @Test
    void queryReturnsTopmostOpaqueImage() {
        HitMap<String> map = new HitMap<>();
        map.add(new Vec2i(0, 0), solid(new Color(255, 255, 255, 255)), "bottom");
        map.add(new Vec2i(1, 1), solid(new Color(255, 255, 255, 255)), "top");
        map.add(new Vec2i(0, 0), solid(new Color(0, 0, 0, 0)), "transparent");

        assertEquals("bottom", map.query(new Vec2i(0, 0)));
        assertEquals("top", map.query(new Vec2i(1, 1)));
        assertEquals("none", map.query(new Vec2i(5, 5), "none"));

        map.clear();
        assertNull(map.query(new Vec2i(0, 0)));
    }
}
