package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

public final class SpritesLodLoader extends ImageLoader {
    public SpritesLodLoader(ResourceManager resources, String name) {
        super(resources, name);
    }

    @Override
    public RgbaImage loadRgba() {
        return resources().sprite(name());
    }

    @Override
    public Sizei loadSize() {
        return resources().spriteSize(name());
    }
}
