package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.library.logger.Logger.mmTrace;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.jenroth.engine.graphics.BitmapsGenLoader;
import org.jenroth.engine.graphics.BitmapsLodLoader;
import org.jenroth.engine.graphics.BuffLodLoader;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.IconLodLoader;
import org.jenroth.engine.graphics.ImageLoader;
import org.jenroth.engine.graphics.SpritesLodLoader;
import org.jenroth.gui.GUIFont;
import org.jenroth.utility.string.Ascii;

public class AssetsManager {
    public static AssetsManager assets = new AssetsManager();

    private final Cache bitmaps = new Cache();
    private final Cache sprites = new Cache();
    private final Cache images = new Cache();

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
        mmTrace("Render - Releasing Textures.");
        // clears any textures from gpu
        images.releaseRenderIds();
        bitmaps.releaseRenderIds();
        sprites.releaseRenderIds();

        reloadFonts();
    }

    private void reloadFonts() {
        for (GUIFont font : new GUIFont[] {pFontBookOnlyShadow, pFontBookLloyds, pFontArrus, pFontLucida,
                pFontBookTitle, pFontBookCalendar, pFontCreate, pFontCChar, pFontComic, pFontSmallnum})
            if (font != null)
                font.createFontTex();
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

        if (!images.evict(image) && !bitmaps.evict(image))
            sprites.evict(image);
    }

    public GraphicsImage getIcon(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = images.find(filename);
        if (result == null)
            result = images.add(filename, GraphicsImage.create(createIconLoader(filename)));

        return result;
    }

    public GraphicsImage getImageBuff(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = images.find(filename);
        if (result == null)
            result = images.add(filename, GraphicsImage.create(createBuffLoader(filename)));

        return result;
    }

    public GraphicsImage getBitmap(String name) {
        return getBitmap(name, false);
    }

    public GraphicsImage getBitmap(String name, boolean generated) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = bitmaps.find(filename);
        if (result == null)
            result = bitmaps.add(filename, GraphicsImage.create(createBitmapLoader(filename, generated)));

        return result;
    }

    /**
     * @param name                          Name of a sprite in {@code sprites.lod}, case-insensitive.
     * @return                              The sprite, or null if there is no such sprite.
     */
    public GraphicsImage getSprite(String name) {
        String filename = Ascii.toLower(name);

        GraphicsImage result = sprites.find(filename);
        if (result == null) {
            GraphicsImage image = GraphicsImage.create(createSpriteLoader(filename));
            if (image.size().isEmpty())
                return null;
            result = sprites.add(filename, image);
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
        images.releaseExcept(Set.of());
        bitmaps.releaseExcept(bitmapNamesToKeep);
        sprites.releaseExcept(spriteNamesToKeep);
    }

    protected ImageLoader createIconLoader(String filename) {
        return new IconLodLoader(engine.resources(), filename);
    }

    protected ImageLoader createBuffLoader(String filename) {
        return new BuffLodLoader(engine.resources(), filename);
    }

    protected ImageLoader createBitmapLoader(String filename, boolean generated) {
        if (generated)
            return new BitmapsGenLoader(engine.resources(), filename);
        return new BitmapsLodLoader(engine.resources(), filename);
    }

    protected ImageLoader createSpriteLoader(String filename) {
        return new SpritesLodLoader(engine.resources(), filename);
    }

    // Java has no use counts. A released image leaves a weak reference behind, so that an image that somebody still
    // holds is found again under its name.
    private static final class Cache {
        private final Map<String, GraphicsImage> cached = new HashMap<>();
        private final Map<String, WeakReference<GraphicsImage>> released = new HashMap<>();

        GraphicsImage find(String name) {
            GraphicsImage result = cached.get(name);
            if (result != null)
                return result;

            WeakReference<GraphicsImage> reference = released.remove(name);
            result = reference == null ? null : reference.get();
            return result == null ? null : add(name, result);
        }

        GraphicsImage add(String name, GraphicsImage image) {
            cached.put(name, image);
            return image;
        }

        boolean evict(GraphicsImage image) {
            if (cached.get(image.name()) != image)
                return false;

            release(image.name(), cached.remove(image.name()));
            return true;
        }

        void releaseExcept(Set<String> namesToKeep) {
            assert namesToKeep.stream().allMatch(name -> name.equals(Ascii.toLower(name)));
            cached.entrySet().removeIf(entry -> {
                if (namesToKeep.contains(entry.getKey()))
                    return false;

                release(entry.getKey(), entry.getValue());
                return true;
            });
        }

        void releaseRenderIds() {
            cached.values().forEach(GraphicsImage::releaseRenderId);
            for (WeakReference<GraphicsImage> reference : released.values()) {
                GraphicsImage image = reference.get();
                if (image != null)
                    image.releaseRenderId();
            }
        }

        private void release(String name, GraphicsImage image) {
            image.releaseRenderId();
            released.put(name, new WeakReference<>(image));
        }
    }
}
