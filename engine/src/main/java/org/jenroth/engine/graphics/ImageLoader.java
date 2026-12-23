package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

public abstract class ImageLoader {
    private final ResourceManager resources;
    private final String name;

    protected ImageLoader(ResourceManager resources, String name) {
        this.resources = resources;
        this.name = name;
    }

    protected ImageLoader(String name) {
        this(null, name);
    }

    public String name() {
        return name;
    }

    protected ResourceManager resources() {
        return resources;
    }

    /**
     * @return                          Loaded image, or an empty image if loading failed.
     */
    public abstract RgbaImage loadRgba();

    /**
     * @return                          Size of the image {@link #loadRgba} returns, read without loading it. Empty
     *                                  exactly when {@link #loadRgba} fails.
     */
    public abstract Sizei loadSize();
}
