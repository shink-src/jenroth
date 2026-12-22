package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.library.logger.Logger.MM_TRACE;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.jenroth.engine.graphics.Bitmaps_GEN_Loader;
import org.jenroth.engine.graphics.Bitmaps_LOD_Loader;
import org.jenroth.engine.graphics.Buff_LOD_Loader;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Icon_LOD_Loader;
import org.jenroth.engine.graphics.ImageLoader;
import org.jenroth.engine.graphics.Sprites_LOD_Loader;
import org.jenroth.gui.GUIFont;
import org.jenroth.utility.string.Ascii;

public class AssetsManager {
    public static AssetsManager assets = new AssetsManager();

    private final Cache _bitmaps = new Cache();
    private final Cache _sprites = new Cache();
    private final Cache _images = new Cache();

    public GUIFont pFontBookOnlyShadow;
    public GUIFont pFontBookLloyds;
    public GUIFont pFontArrus;
    public GUIFont pFontLucida;
    public GUIFont pFontBookTitle;
    public GUIFont pFontBookCalendar;
    public GUIFont pFontCreate;
    public GUIFont pFontCChar;
    public GUIFont pFontComic;
    public GUIFont pFontSmallnum;

    public void releaseAllTextures() {
        MM_TRACE("Render - Releasing Textures.");
        // clears any textures from gpu
        _images.releaseRenderIds();
        _bitmaps.releaseRenderIds();
        _sprites.releaseRenderIds();

        reloadFonts();
    }

    private void reloadFonts() {
        for (GUIFont font : new GUIFont[] {pFontBookOnlyShadow, pFontBookLloyds, pFontArrus, pFontLucida,
                pFontBookTitle, pFontBookCalendar, pFontCreate, pFontCChar, pFontComic, pFontSmallnum})
            if (font != null)
                font.CreateFontTex();
    }

    /**
     * Removes an image from the cache and releases its texture. An image that somebody still holds is returned again
     * by the getter that returned it, and creates a new texture when it's next drawn.
     *
     * @param image                         Image returned by one of the getters below. Can be null, and can be an
     *                                      image that's not in the cache, then this function does nothing.
     */
    public void evict(GraphicsImage image) {
        if (image == null)
            return;

        if (!_images.evict(image) && !_bitmaps.evict(image))
            _sprites.evict(image);
    }

    public GraphicsImage getIcon(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = _images.find(filename);
        if (result == null)
            result = _images.add(filename, GraphicsImage.Create(createIconLoader(filename)));

        return result;
    }

    public GraphicsImage getImage_Buff(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = _images.find(filename);
        if (result == null)
            result = _images.add(filename, GraphicsImage.Create(createBuffLoader(filename)));

        return result;
    }

    public GraphicsImage getBitmap(String name) {
        return getBitmap(name, false);
    }

    public GraphicsImage getBitmap(String name, boolean generated) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = _bitmaps.find(filename);
        if (result == null)
            result = _bitmaps.add(filename, GraphicsImage.Create(createBitmapLoader(filename, generated)));

        return result;
    }

    /**
     * @param name                          Name of a sprite in {@code sprites.lod}, case-insensitive.
     * @return                              The sprite, or null if there is no such sprite.
     */
    public GraphicsImage getSprite(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = _sprites.find(filename);
        if (result == null) {
            GraphicsImage image = GraphicsImage.Create(createSpriteLoader(filename));
            if (image.size().isEmpty())
                return null;
            result = _sprites.add(filename, image);
        }

        return result;
    }

    /**
     * Removes all images from the cache and releases their textures, apart from the ones named. An image that somebody
     * still holds is returned again by the getter that returned it, and creates a new texture when it's next drawn.
     *
     * @param bitmapNamesToKeep             Names as passed to {@link #getBitmap}, in lower case.
     * @param spriteNamesToKeep             Names as passed to {@link #getSprite}, in lower case.
     */
    public void releaseUnusedImagesExcept(Set<String> bitmapNamesToKeep, Set<String> spriteNamesToKeep) {
        _images.releaseExcept(Set.of());
        _bitmaps.releaseExcept(bitmapNamesToKeep);
        _sprites.releaseExcept(spriteNamesToKeep);
    }

    protected ImageLoader createIconLoader(String filename) {
        return new Icon_LOD_Loader(engine.resources(), filename);
    }

    protected ImageLoader createBuffLoader(String filename) {
        return new Buff_LOD_Loader(engine.resources(), filename);
    }

    protected ImageLoader createBitmapLoader(String filename, boolean generated) {
        if (generated)
            return new Bitmaps_GEN_Loader(engine.resources(), filename);
        return new Bitmaps_LOD_Loader(engine.resources(), filename);
    }

    protected ImageLoader createSpriteLoader(String filename) {
        return new Sprites_LOD_Loader(engine.resources(), filename);
    }

    // Java has no use counts. A released image leaves a weak reference behind, so that an image that somebody still
    // holds is found again under its name.
    private static final class Cache {
        private final Map<String, GraphicsImage> _cached = new HashMap<>();
        private final Map<String, WeakReference<GraphicsImage>> _released = new HashMap<>();

        GraphicsImage find(String name) {
            GraphicsImage result = _cached.get(name);
            if (result != null)
                return result;

            WeakReference<GraphicsImage> reference = _released.remove(name);
            result = reference == null ? null : reference.get();
            return result == null ? null : add(name, result);
        }

        GraphicsImage add(String name, GraphicsImage image) {
            _cached.put(name, image);
            return image;
        }

        boolean evict(GraphicsImage image) {
            if (_cached.get(image.name()) != image)
                return false;

            release(image.name(), _cached.remove(image.name()));
            return true;
        }

        void releaseExcept(Set<String> namesToKeep) {
            assert namesToKeep.stream().allMatch(name -> name.equals(Ascii.toLower(name)));
            _cached.entrySet().removeIf(entry -> {
                if (namesToKeep.contains(entry.getKey()))
                    return false;

                release(entry.getKey(), entry.getValue());
                return true;
            });
        }

        void releaseRenderIds() {
            _cached.values().forEach(GraphicsImage::releaseRenderId);
            for (WeakReference<GraphicsImage> reference : _released.values()) {
                GraphicsImage image = reference.get();
                if (image != null)
                    image.releaseRenderId();
            }
        }

        private void release(String name, GraphicsImage image) {
            image.releaseRenderId();
            _released.put(name, new WeakReference<>(image));
        }
    }
}
