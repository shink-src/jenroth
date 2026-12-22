package org.jenroth.engine.graphics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.lodformats.LodImage;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class ImageLoaderTest {
    private final MemoryFileSystem _dfs = new MemoryFileSystem("dfs");
    private final ResourceManager _resources = new ResourceManager();

    @BeforeEach
    void setUp() {
        EngineFileSystem.dfs = _dfs;
        EngineFileSystem.ufs = new MemoryFileSystem("ufs");

        writeLod("data/events.lod", Map.of());
        writeLod("data/icons.lod", Map.of("buff", gradientIcon(), "pending", gradientIcon()));
        writeLod("data/bitmaps.lod", Map.of());
        writeLod("data/sprites.lod", Map.of());
        _dfs.write("data/resource_mask_table.json", Blob.fromString("{}"));

        _resources.open();
    }

    @AfterEach
    void tearDown() {
        EngineFileSystem.dfs = null;
        EngineFileSystem.ufs = null;
    }

    @Test
    void buffAtlasSlidesALoopedGradientAlongTheIcon() {
        Buff_LOD_Loader loader = new Buff_LOD_Loader(_resources, "buff");

        RgbaImage atlas = loader.loadRgba();

        assertEquals(new Sizei(16, 16), atlas.size());
        assertEquals(loader.loadSize(), atlas.size());
        assertEquals(gradient(0), atlas.get(0, 0)); // Frame 0.
        assertEquals(gradient(1), atlas.get(0, 1));
        assertEquals(gradient(63), atlas.get(15, 6)); // Frame 63, where the gradient turns back.
        assertEquals(gradient(62), atlas.get(15, 7));
        assertEquals(gradient(1), atlas.get(13, 14)); // Frame 125, one step before frame 0 again.
        assertEquals(gradient(0), atlas.get(13, 15));
    }

    @Test
    void missingIconShowsThePendingIcon() {
        Icon_LOD_Loader loader = new Icon_LOD_Loader(_resources, "nothing");

        assertEquals(new Sizei(1, 2), loader.loadSize());
        assertEquals(_resources.icon("pending"), loader.loadRgba());
    }

    private static Color gradient(int index) {
        return new Color(index, 255 - index, 7);
    }

    // A one pixel wide, two pixel tall MM6 image that uses the first two palette colors.
    private static Blob gradientIcon() {
        LodImage result = new LodImage();
        result.image = GrayscaleImage.uninitialized(1, 2);
        result.image.set(0, 0, 0);
        result.image.set(0, 1, 1);
        for (int i = 0; i < 64; i++)
            result.palette.colors[i] = gradient(i);
        return LodFormats.encodeImageMm6(result);
    }

    private void writeLod(String path, Map<String, Blob> entries) {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "data";
        try (BlobOutputStream stream = new BlobOutputStream(blob -> _dfs.write(path, blob), path);
                LodWriter writer = new LodWriter(stream, info)) {
            entries.forEach(writer::write);
        }
    }
}
