package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.jenroth.engine.data.FrameFlag.FRAME_FIRST;
import static org.jenroth.engine.data.FrameFlag.FRAME_HAS_MORE;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.data.FrameFlag;
import org.jenroth.engine.data.TextureFrameData;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.ImageLoader;
import org.jenroth.engine.tables.TextureFrameTable;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

public class AssetsManagerTest {
    // Every image is 1x1, apart from the ones named "missing", which don't exist.
    private static final class FakeAssetsManager extends AssetsManager {
        final List<String> loaders = new ArrayList<>();

        private ImageLoader loader(String kind, String filename) {
            loaders.add(kind + " " + filename);
            return new ImageLoader(filename) {
                @Override
                public RgbaImage loadRgba() {
                    throw new AssertionError("Pixels aren't needed here");
                }

                @Override
                public Sizei loadSize() {
                    return filename.equals("missing") ? new Sizei() : new Sizei(1, 1);
                }
            };
        }

        @Override
        protected ImageLoader createIconLoader(String filename) {
            return loader("icon", filename);
        }

        @Override
        protected ImageLoader createBitmapLoader(String filename, boolean generated) {
            return loader(generated ? "generated" : "bitmap", filename);
        }

        @Override
        protected ImageLoader createSpriteLoader(String filename) {
            return loader("sprite", filename);
        }
    }

    private final FakeAssetsManager fake = new FakeAssetsManager();
    private AssetsManager oldAssets;

    @BeforeEach
    public void setUp() {
        oldAssets = AssetsManager.assets;
        AssetsManager.assets = fake;
    }

    @AfterEach
    public void tearDown() {
        AssetsManager.assets = oldAssets;
    }

    @Test
    public void cachesByLowerCaseName() {
        GraphicsImage icon = fake.getIcon("Icon");
        assertSame(icon, fake.getIcon("ICON"));
        assertNotSame(icon, fake.getBitmap("icon"));
        assertEquals(List.of("icon icon", "bitmap icon"), fake.loaders);
    }

    @Test
    public void missingSpriteIsNotCached() {
        assertNull(fake.getSprite("missing"));
        assertNull(fake.getSprite("missing"));
        assertEquals(List.of("sprite missing", "sprite missing"), fake.loaders);
    }

    @Test
    public void heldImagesAreFoundAgain() {
        GraphicsImage evicted = fake.getIcon("a");
        GraphicsImage released = fake.getBitmap("b");
        GraphicsImage kept = fake.getSprite("c");

        fake.evict(evicted);
        fake.releaseUnusedImagesExcept(Set.of(), Set.of("c"));

        assertSame(evicted, fake.getIcon("a"));
        assertSame(released, fake.getBitmap("b"));
        assertSame(kept, fake.getSprite("c"));
        assertEquals(3, fake.loaders.size());
    }

    @Test
    public void textureFrames() {
        TextureFrameTable table = new TextureFrameTable(List.of(
                frame("water1", 2, 3, FRAME_FIRST, FRAME_HAS_MORE),
                frame("water2", 1, 0),
                frame("wall", 1, 0, FRAME_FIRST)));

        assertEquals("water1", table.animationFrame(0, Duration.fromTicks(1)).name());
        assertEquals("water2", table.animationFrame(0, Duration.fromTicks(2)).name());
        assertEquals("water1", table.animationFrame(0, Duration.fromTicks(3)).name());
        assertEquals("wall", table.animationFrame(2, Duration.fromTicks(100)).name());
    }

    private static TextureFrameData frame(String name, int length, int animationLength, FrameFlag... flags) {
        TextureFrameData result = new TextureFrameData();
        result.textureName = name;
        result.frameLength = Duration.fromTicks(length);
        result.animationLength = Duration.fromTicks(animationLength);
        result.flags = Flags.of(flags);
        return result;
    }
}
