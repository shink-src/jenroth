package org.jenroth.engine.resources;

import static org.jenroth.engine.resources.EngineFileSystem.dfs;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.utility.math.FloatUtils.fuzzyEquals;

import org.jenroth.engine.data.MaskMode;
import org.jenroth.engine.data.ResourceMask;
import org.jenroth.engine.tables.ResourceMaskTable;
import org.jenroth.engine.tables.TileTable;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.ImageFunctions;
import org.jenroth.library.image.Palette;
import org.jenroth.library.image.Pcx;
import org.jenroth.library.image.Png;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.json.Json;
import org.jenroth.library.lod.LodReader;
import org.jenroth.library.lodformats.LodFont;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.lodformats.LodImage;
import org.jenroth.library.lodformats.LodSprite;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;

/**
 * This class provides access to everything in {@code /data} folder.
 */
public final class ResourceManager {
    private final LodReader _eventsLodReader = new LodReader();
    private final LodReader _iconsLodReader = new LodReader();
    private final LodReader _bitmapsLodReader = new LodReader();
    private final LodReader _spritesLodReader = new LodReader();
    private ResourceMaskTable _masks = new ResourceMaskTable();
    private float _saturation = 1.0f;
    private float _lightness = 1.0f;
    private final TileGenerator _tileGenerator = new TileGenerator(this);

    public void open() {
        open(1.0f, 1.0f);
    }

    /**
     * Opens the LODs in {@code data} and loads the mask table.
     *
     * @param saturation                    Saturation multiplier for the bitmaps and palettes this class returns.
     * @param lightness                     Lightness multiplier for the bitmaps and palettes this class returns.
     */
    public void open(float saturation, float lightness) {
        _saturation = saturation;
        _lightness = lightness;
        _eventsLodReader.open(dfs.read("data/events.lod"));
        _iconsLodReader.open(dfs.read("data/icons.lod"));
        _bitmapsLodReader.open(dfs.read("data/bitmaps.lod"));
        _spritesLodReader.open(dfs.read("data/sprites.lod"));
        _masks = Json.fromJson(Json.parse(dfs.read("data/resource_mask_table.json")), ResourceMaskTable.class);
        // TODO(captainurist):
        //  on exception:
        //      Error(localization->str(LSTR_MIGHT_AND_MAGIC_VII_IS_HAVING_TROUBLE), localization->str(LSTR_REINSTALL_NECESSARY));
        // but we can't use localization object here cause it's not yet initialized.
    }

    public Blob eventsData(String filename) {
        return LodFormats.decodeMaybeCompressed(_eventsLodReader.read(filename));
    }

    /**
     * @param filename                      Name of a text file in {@code events.lod}.
     * @return                              The file's contents up to the first DOS end-of-file byte (0x1A), or all of
     *                                      it if there is none.
     */
    public Blob eventsText(String filename) {
        Blob result = eventsData(filename);
        for (int i = 0; i < result.size(); i++)
            if (result.get(i) == 0x1A) // The Czech fan translation ends some of its text tables with a 0x1A.
                return result.subBlob(0, i);
        return result;
    }

    /**
     * @param filename                      Name of an image in {@code icons.lod}, case-insensitive.
     * @return                              The icon, or an empty image if there is no such icon.
     */
    public RgbaImage icon(String filename) {
        String name = Ascii.toLower(filename);
        if (!_iconsLodReader.exists(name)) {
            logMissing(_iconsLodReader, name);
            return new RgbaImage();
        }

        ResourceMask mask = _masks.icons.getOrDefault(name, new ResourceMask());
        if (name.endsWith(".pcx")) {
            RgbaImage result = Pcx.decode(LodFormats.decodeMaybeCompressed(_iconsLodReader.read(name)));
            if (mask.mode() == MaskMode.MASK_COLOR) {
                int[] pixels = result.pixels();
                for (int i = 0; i < pixels.length; i++)
                    if (pixels[i] == mask.color().c32())
                        pixels[i] = new Color().c32();
            }
            return result;
        }

        LodImage image = LodFormats.decodeImage(_iconsLodReader.read(name));
        return ImageFunctions.makeRgbaImage(image.image, maskedPalette(image, mask));
    }

    /**
     * @param filename                      Name of an image in {@code icons.lod}, case-insensitive.
     * @return                              The icon's size, read without decoding it, or an empty size if there is no
     *                                      such icon.
     */
    public Sizei iconSize(String filename) {
        String name = Ascii.toLower(filename);
        if (!_iconsLodReader.exists(name)) {
            logMissing(_iconsLodReader, name);
            return new Sizei();
        }

        if (name.endsWith(".pcx"))
            return Pcx.decodeSize(LodFormats.decodeMaybeCompressed(_iconsLodReader.read(name)));
        return LodFormats.decodeImageSize(_iconsLodReader.read(name));
    }

    /**
     * @param filename                      Name of an image in {@code bitmaps.lod}, case-insensitive.
     * @return                              The desaturated bitmap, or an empty image if there is no such bitmap.
     */
    public RgbaImage bitmap(String filename) {
        LodImage image = rawBitmap(filename);
        if (image.image.isEmpty())
            return new RgbaImage();

        String name = Ascii.toLower(filename);
        Palette palette = maskedPalette(image, _masks.bitmaps.getOrDefault(name, new ResourceMask()));
        desaturate(palette);
        boolean isOpaque = true;
        for (Color color : palette.colors)
            isOpaque &= color.a() != 0;
        if (isOpaque)
            return ImageFunctions.makeRgbaImage(image.image, palette);

        // Bitmaps are drawn with bilinear filtering, so transparent pixels take the color of their opaque neighbors
        // to keep the filter from bleeding the mask color into the edges.
        RgbaImage result = RgbaImage.uninitialized(image.image.width(), image.image.height());
        for (int y = 0; y < image.image.height(); y++) {
            for (int x = 0; x < image.image.width(); x++) {
                Color color = palette.colors[image.image.get(x, y)];
                if (color.a() == 0) {
                    result.set(x, y, processTransparentPixel(image.image, palette, x, y));
                } else {
                    result.set(x, y, color);
                }
            }
        }
        return result;
    }

    /**
     * @param filename                      Name of an image in {@code bitmaps.lod}, case-insensitive.
     * @return                              The bitmap's size, read without decoding it, or an empty size if there is no
     *                                      such bitmap.
     */
    public Sizei bitmapSize(String filename) {
        String name = Ascii.toLower(filename);
        if (!_bitmapsLodReader.exists(name)) {
            logMissing(_bitmapsLodReader, name);
            return new Sizei();
        }
        return LodFormats.decodeImageSize(_bitmapsLodReader.read(name));
    }

    /**
     * @param filename                      Name of a generated transition tile, as {@code addGeneratedTiles()} put it
     *                                      into the tile table. The tile is generated on first use.
     * @return                              The desaturated tile.
     */
    public RgbaImage generated(String filename) {
        _tileGenerator.ensureTile(filename);
        RgbaImage result = Png.decode(ufs.read(filename));
        int[] pixels = result.pixels();
        if (needsDesaturation())
            for (int i = 0; i < pixels.length; i++)
                pixels[i] = desaturate(Color.fromC32(pixels[i])).c32();
        return result;
    }

    /**
     * @return                              Size of the generated transition tiles, known without generating them.
     */
    public Sizei generatedSize() {
        return _tileGenerator.tileSize();
    }

    // TODO(captainurist): maybe return the generated tile data and let the caller add it to the table?
    /**
     * Adds the generated transition tiles to the tile table. Their images are only generated once {@code generated()}
     * asks for them.
     *
     * @param table                         Tile table to add the generated tiles to.
     */
    public void addGeneratedTiles(TileTable table) {
        _tileGenerator.fillTable(table);
    }

    /**
     * @param filename                      Name of an image in {@code icons.lod}, case-insensitive.
     * @return                              The icon as stored in the LOD, unmasked, or an empty image if there is no
     *                                      such icon.
     */
    public LodImage rawIcon(String filename) {
        String name = Ascii.toLower(filename);
        if (!_iconsLodReader.exists(name)) {
            logMissing(_iconsLodReader, name);
            return new LodImage();
        }
        return LodFormats.decodeImage(_iconsLodReader.read(name));
    }

    /**
     * @param filename                      Name of an image in {@code bitmaps.lod}, case-insensitive.
     * @return                              The bitmap as stored in the LOD, unmasked and not desaturated, or an empty
     *                                      image if there is no such bitmap.
     */
    public LodImage rawBitmap(String filename) {
        String name = Ascii.toLower(filename);
        if (!_bitmapsLodReader.exists(name)) {
            logMissing(_bitmapsLodReader, name);
            return new LodImage();
        }
        return LodFormats.decodeImage(_bitmapsLodReader.read(name));
    }

    /**
     * @param filename                      Name of a font in {@code icons.lod}, case-insensitive.
     * @return                              The font.
     * @throws RuntimeException             If there is no such font.
     */
    public LodFont font(String filename) {
        return LodFormats.decodeFont(LodFormats.decodeMaybeCompressed(_iconsLodReader.read(filename)));
    }

    /**
     * @param paletteId                     Palette id, the {@code NNN} in the {@code palNNN} image in
     *                                      {@code bitmaps.lod}.
     * @return                              The palette adjusted per {@code open()}, or a grayscale one if
     *                                      {@code bitmaps.lod} has no such palette. Most ids are unused, so a missing
     *                                      palette isn't logged.
     */
    public Palette palette(int paletteId) {
        String name = Format.format("pal{:03}", paletteId);
        if (!_bitmapsLodReader.exists(name))
            return Palette.grayscale();

        Palette result = LodFormats.decodePalette(_bitmapsLodReader.read(name));
        desaturate(result);
        return result;
    }

    /**
     * @param filename                      Name of a sprite in {@code sprites.lod}, case-insensitive.
     * @return                              The sprite with its palette indices in the red channel, or an empty image if
     *                                      there is no such sprite.
     */
    public RgbaImage sprite(String filename) {
        String name = Ascii.toLower(filename);
        if (!_spritesLodReader.exists(name)) {
            logMissing(_spritesLodReader, name);
            return new RgbaImage();
        }

        LodSprite sprite = LodFormats.decodeSprite(_spritesLodReader.read(name));
        RgbaImage result = RgbaImage.uninitialized(sprite.image.width(), sprite.image.height());
        byte[] srcPixels = sprite.image.pixels();
        int[] dstPixels = result.pixels();
        for (int i = 0; i < srcPixels.length; i++) {
            int index = srcPixels[i] & 0xFF;
            dstPixels[i] = new Color(index, 0, 0, index == 0 ? 0 : 255).c32();
        }
        return result;
    }

    /**
     * @param filename                      Name of a sprite in {@code sprites.lod}, case-insensitive.
     * @return                              The sprite's size, read without decoding it, or an empty size if there is no
     *                                      such sprite.
     */
    public Sizei spriteSize(String filename) {
        String name = Ascii.toLower(filename);
        if (!_spritesLodReader.exists(name)) {
            logMissing(_spritesLodReader, name);
            return new Sizei();
        }
        return LodFormats.decodeSpriteSize(_spritesLodReader.read(name));
    }

    private static void logMissing(LodReader reader, String name) {
        Logger.MM_ERROR("Trying to load non-existent LOD entry '{}'.", reader.displayPath(name));
    }

    private boolean needsDesaturation() {
        return !fuzzyEquals(_saturation, 1.0f) || !fuzzyEquals(_lightness, 1.0f);
    }

    private Color desaturate(Color color) {
        return color.toHsvColorf().adjusted(0, _saturation, _lightness).toColor();
    }

    private void desaturate(Palette palette) {
        if (!needsDesaturation())
            return;

        for (int i = 0; i < palette.colors.length; i++)
            palette.colors[i] = desaturate(palette.colors[i]);
    }

    private static Palette maskedPalette(LodImage image, ResourceMask mask) {
        Palette result = image.palette.copy();
        switch (mask.mode()) {
            case MASK_DEFAULT -> {
                if (image.zeroIsTransparent)
                    result.colors[0] = new Color();
            }
            case MASK_NONE -> {
            }
            case MASK_ZERO -> result.colors[0] = new Color();
            case MASK_COLOR -> {
                for (int i = 0; i < result.colors.length; i++)
                    if (result.colors[i].equals(mask.color()))
                        result.colors[i] = new Color();
            }
        }
        return result;
    }

    // TODO(captainurist): move the edge blending and the PCX color keying into Library/Image. Sprites and generated
    //                     tiles will need them too.
    private static Color processTransparentPixel(GrayscaleImage image, Palette palette, int x, int y) {
        int count = 0;
        int r = 0, g = 0, b = 0;

        for (int nx = Math.max(x - 1, 0), maxX = Math.min(x + 1, image.width() - 1); nx <= maxX; nx++) {
            for (int ny = Math.max(y - 1, 0), maxY = Math.min(y + 1, image.height() - 1); ny <= maxY; ny++) {
                if (nx == x && ny == y)
                    continue;

                Color color = palette.colors[image.get(nx, ny)];
                if (color.a() != 0) {
                    count++;
                    r += color.r();
                    g += color.g();
                    b += color.b();
                }
            }
        }

        if (count != 0) {
            r /= count;
            g /= count;
            b /= count;
        }

        return new Color(r, g, b, 0);
    }
}
