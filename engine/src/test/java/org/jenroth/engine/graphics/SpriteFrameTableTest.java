package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.jenroth.engine.graphics.SpriteFrameFlag.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.core.time.Duration;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

class SpriteFrameTableTest {
    @Test
    void spritesAreFoundByNameIgnoringCase() {
        SpriteFrameTable table = new SpriteFrameTable();
        for (String name : List.of("null", "spell11", "arrow")) {
            SpriteFrame frame = new SpriteFrame();
            frame.spriteName = name;
            table.pSpriteSFrames.add(frame);
        }
        table.pSpriteEFrames.addAll(List.of(2, 0, 1));

        assertEquals(2, table.fastFindSprite("ARROW"));
        assertEquals(1, table.fastFindSprite("Spell11"));
        assertEquals(0, table.fastFindSprite("bow"));
        assertEquals(0, table.fastFindSprite("zombie"));
    }

    @Test
    void mirroredOctantsShowTheCounterpartImage() {
        SpriteFrameTable table = new SpriteFrameTable();
        SpriteFrame first = new SpriteFrame();
        first.textureName = "orc";
        first.flags = Flags.of(SPRITE_FRAME_HAS_MORE, SPRITE_FRAME_MIRROR_5, SPRITE_FRAME_MIRROR_6,
                SPRITE_FRAME_MIRROR_7);
        SpriteFrame last = new SpriteFrame();
        last.textureName = "die";
        last.flags = Flags.of(SPRITE_FRAME_IMAGE1);
        table.pSpriteSFrames.add(first);
        table.pSpriteSFrames.add(last);

        assertEquals(List.of("orc0", "orc1", "orc2", "orc3", "orc4", "orc3", "orc2", "orc1",
                "die", "die", "die", "die", "die", "die", "die", "die"), table.imageNames(0));
        assertEquals(List.of(), table.imageNames(2));
    }

    @Test
    void animationFramesFollowTime() {
        SpriteFrameTable table = new SpriteFrameTable();
        for (int i = 0; i < 3; i++) {
            SpriteFrame frame = new SpriteFrame();
            frame.flags = Flags.of(SPRITE_FRAME_LOADED).with(SPRITE_FRAME_HAS_MORE, i < 2);
            frame.frameLength = Duration.fromTicks(10);
            frame.sprites[0] = image();
            table.pSpriteSFrames.add(frame);
        }
        table.pSpriteSFrames.get(0).animationLength = Duration.fromTicks(30);
        SpriteFrame a = table.pSpriteSFrames.get(0);
        SpriteFrame b = table.pSpriteSFrames.get(1);
        SpriteFrame c = table.pSpriteSFrames.get(2);

        assertSame(a, table.getFrame(0, Duration.fromTicks(9)));
        assertSame(b, table.getFrame(0, Duration.fromTicks(10)));
        assertSame(c, table.getFrame(0, Duration.fromTicks(29)));
        assertSame(a, table.getFrame(0, Duration.fromTicks(30)));
        assertSame(c, table.getFrameReversed(0, Duration.fromTicks(1)));
        assertSame(a, table.getFrameReversed(0, Duration.fromTicks(25)));

        c.sprites[0] = null;
        assertSame(b, table.getFrame(0, Duration.fromTicks(29)));
    }

    private static GraphicsImage image() {
        return GraphicsImage.create(new ImageLoader("test") {
            @Override
            public RgbaImage loadRgba() {
                throw new AssertionError();
            }

            @Override
            public Sizei loadSize() {
                throw new AssertionError();
            }
        });
    }
}
