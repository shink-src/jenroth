package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

public final class Bitmaps_GEN_Loader extends ImageLoader {
    public Bitmaps_GEN_Loader(ResourceManager resources, String name) {
        super(resources, name);
    }

    @Override
    public RgbaImage loadRgba() {
        return resources().generated(name());
    }

    @Override
    public Sizei loadSize() {
        return resources().generatedSize();
    }
}
