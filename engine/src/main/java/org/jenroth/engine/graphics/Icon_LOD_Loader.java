package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

public final class Icon_LOD_Loader extends ImageLoader {
    public Icon_LOD_Loader(ResourceManager resources, String name) {
        super(resources, name);
    }

    @Override
    public RgbaImage loadRgba() {
        RgbaImage result = resources().icon(name());
        if (result.isEmpty())
            result = resources().icon("pending");
        return result;
    }

    @Override
    public Sizei loadSize() {
        Sizei result = resources().iconSize(name());
        if (result.isEmpty())
            result = resources().iconSize("pending");
        return result;
    }
}
