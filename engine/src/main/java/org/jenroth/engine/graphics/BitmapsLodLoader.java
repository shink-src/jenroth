package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

public final class BitmapsLodLoader extends ImageLoader {
    public BitmapsLodLoader(ResourceManager resources, String name) {
        super(resources, name);
    }

    @Override
    public RgbaImage loadRgba() {
        RgbaImage result = resources().bitmap(name());
        if (result.isEmpty())
            result = resources().bitmap("pending");
        return result;
    }

    @Override
    public Sizei loadSize() {
        Sizei result = resources().bitmapSize(name());
        if (result.isEmpty())
            result = resources().bitmapSize("pending");
        return result;
    }
}
