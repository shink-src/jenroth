package org.jenroth.engine;

import java.util.ArrayList;

import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;

/**
 * A canvas-like container that allows adding images with associated values, then querying pixels to get the value of
 * the topmost non-transparent image at that position.
 *
 * @param <T>                           The type of values associated with images.
 */
public class HitMap<T> {
    private record Entry<T>(Vec2i position, GraphicsImage image, T value) {}

    private final ArrayList<Entry<T>> _entries = new ArrayList<>();
    private Recti _bounds = new Recti(); // Bounding rectangle of all images.

    /**
     * Add an image with associated value to the canvas.
     *
     * @param position                  Top-left position where the image should be placed.
     * @param image                     The graphics image.
     * @param value                     Value to associate with this image.
     */
    public void add(Vec2i position, GraphicsImage image, T value) {
        assert image != null;

        Recti imageRect = new Recti(position, image.size());
        _entries.add(new Entry<>(position, image, value));

        if (_entries.size() == 1) {
            _bounds = imageRect;
        } else {
            _bounds = _bounds.or(imageRect);
        }
    }

    /**
     * Clear all images from the canvas.
     */
    public void clear() {
        _entries.clear();
        _bounds = new Recti();
    }

    /**
     * @param point                     Position to query.
     * @return                          Same as {@link #query(Vec2i, Object)} with a null default value.
     */
    public T query(Vec2i point) {
        return query(point, null);
    }

    /**
     * Query a pixel position to get the value from the topmost non-transparent image.
     *
     * @param point                     Position to query.
     * @param defaultValue              Value to return if no non-transparent image is found at the position.
     * @return                          Value associated with the topmost non-transparent image at the given position,
     *                                  or {@code defaultValue} if no such image exists.
     */
    public T query(Vec2i point, T defaultValue) {
        if (!_bounds.contains(point))
            return defaultValue;

        // Iterate entries in reverse order (topmost first).
        for (int i = _entries.size() - 1; i >= 0; i--) {
            Entry<T> entry = _entries.get(i);

            Vec2i relativePos = point.minus(entry.position());
            if (entry.image().rgba().geometry().contains(relativePos)) {
                if (entry.image().rgba().get(relativePos).a() > 0)
                    return entry.value();
            }
        }

        return defaultValue;
    }
}
