package org.jenroth.engine.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_BASE1;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_TRANSITION_N;
import static org.jenroth.engine.data.TileVariant.TILE_VARIANT_TRANSITION_S;
import static org.jenroth.engine.data.Tileset.TILESET_DIRT;
import static org.jenroth.engine.data.Tileset.TILESET_GRASS;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;
import org.jenroth.engine.tables.TileTable;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Png;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.lodformats.LodImage;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class ResourceManagerTest {
    private static final Color DIRT = new Color(120, 80, 40);
    private static final Color GRASS = new Color(30, 160, 30);
    private static final Color PINK = new Color(255, 0, 255);

    private final MemoryFileSystem _dfs = new MemoryFileSystem("dfs");
    private final MemoryFileSystem _ufs = new MemoryFileSystem("ufs");
    private final ResourceManager _resources = new ResourceManager();

    @BeforeEach
    void setUp() {
        EngineFileSystem.dfs = _dfs;
        EngineFileSystem.ufs = _ufs;

        writeLod("data/events.lod", Map.of("a.txt", Blob.fromString("abc\u001Axyz")));
        Map<String, Blob> icons = new LinkedHashMap<>();
        icons.put("flagged", image(true, new int[] {0, 1}, PINK, GRASS));
        icons.put("masked", image(false, new int[] {0, 1}, GRASS, PINK));
        writeLod("data/icons.lod", icons);
        Map<String, Blob> bitmaps = new LinkedHashMap<>();
        bitmaps.put("holes", image(false, new int[] {0, 1, 2, 2}, PINK, DIRT, GRASS));
        bitmaps.put("dirt", image(false, new int[] {0, 0, 0, 0}, DIRT));
        bitmaps.put("grass", image(false, new int[] {0, 0, 0, 0}, GRASS));
        bitmaps.put("grassn", image(false, new int[] {1, 0, 0, 0}, GRASS, DIRT));
        bitmaps.put("grasss", image(false, new int[] {0, 0, 0, 1}, GRASS, DIRT));
        writeLod("data/bitmaps.lod", bitmaps);
        writeLod("data/sprites.lod", Map.of());
        _dfs.write("data/resource_mask_table.json", Blob.fromString("""
                {"bitmaps": {"holes": "zero"}, "icons": {"masked": "#ff00ff"}}
                """));

        _resources.open();
    }

    @AfterEach
    void tearDown() {
        EngineFileSystem.dfs = null;
        EngineFileSystem.ufs = null;
        TileTable.pTileTable = null;
    }

    @Test
    void eventsTextStopsAtDosEndOfFile() {
        assertEquals("abc", new String(_resources.eventsText("a.txt").toByteArray(), StandardCharsets.ISO_8859_1));
    }

    @Test
    void iconMasksPickTheTransparentColor() {
        RgbaImage flagged = _resources.icon("FLAGGED");
        assertEquals(new Color(), flagged.get(0, 0));
        assertEquals(GRASS, flagged.get(0, 1));

        RgbaImage masked = _resources.icon("masked");
        assertEquals(GRASS, masked.get(0, 0));
        assertEquals(new Color(), masked.get(0, 1));
    }

    @Test
    void transparentBitmapPixelsTakeNeighborColors() {
        RgbaImage holes = _resources.bitmap("holes");

        assertEquals(new Color(DIRT.r(), DIRT.g(), DIRT.b(), 0), holes.get(0, 0));
        assertEquals(DIRT, holes.get(0, 1));
    }

    @Test
    void generatesMissingTransitionTile() {
        TileTable table = new TileTable();
        table.addTile(tile("dirt", TILESET_DIRT, TILE_VARIANT_BASE1));
        table.addTile(tile("grass", TILESET_GRASS, TILE_VARIANT_BASE1));
        table.addTile(tile("grassn", TILESET_GRASS, TILE_VARIANT_TRANSITION_N));
        table.addTile(tile("grasss", TILESET_GRASS, TILE_VARIANT_TRANSITION_S));
        TileTable.pTileTable = table;
        _resources.addGeneratedTiles(table);

        RgbaImage tile = _resources.generated("generated/tiles/grass_transition_n_s.png");

        assertEquals(DIRT, tile.get(0, 0));
        assertEquals(GRASS, tile.get(0, 1));
        assertEquals(GRASS, tile.get(0, 2));
        assertEquals(DIRT, tile.get(0, 3));
        assertEquals(tile, Png.decode(_ufs.read("generated/tiles/grass_transition_n_s.png")));
    }

    private static TileData tile(String textureName, Tileset tileset, TileVariant variant) {
        TileData result = new TileData();
        result.textureName = textureName;
        result.tileset = tileset;
        result.variant = variant;
        return result;
    }

    // A one pixel wide MM6 image, with `colors` as the start of its palette.
    private static Blob image(boolean zeroIsTransparent, int[] pixels, Color... colors) {
        LodImage result = new LodImage();
        result.image = GrayscaleImage.uninitialized(1, pixels.length);
        for (int i = 0; i < pixels.length; i++)
            result.image.set(0, i, pixels[i]);
        System.arraycopy(colors, 0, result.palette.colors, 0, colors.length);
        result.zeroIsTransparent = zeroIsTransparent;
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
