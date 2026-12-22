package org.jenroth.engine.graphics;

import org.jenroth.engine.resources.ResourceManager;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.Palette;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lodformats.LodImage;

public final class Buff_LOD_Loader extends ImageLoader {
    public Buff_LOD_Loader(ResourceManager resources, String name) {
        super(resources, name);
    }

    @Override
    public RgbaImage loadRgba() {
        LodImage tex = resources().rawIcon(name());
        if (tex.image.isEmpty())
            tex.image = GrayscaleImage.solid(0, 1, 1); // Transparent, the palette is all zeros.

        // So, the way this works.
        //
        // Icons are made using a gradient of 64 different colors. E.g. for a feather (feather fall spell) the
        // gradient literally goes along the length of the feather. The border of the icon is single color.
        //
        // Then, we have a palette that has a colored gradient that's 64 colors long, from lighter to darker colors.
        // We extend this gradient by transposing it and adding it to itself, so we get a gradient 126 colors long.
        // Why 126 colors? Because we don't duplicate the starting & ending colors. The nice thing about the
        // resulting gradient is that it's looped.
        //
        // What we do next can be visualized like this:
        //
        // Color gradient: |-------------------------------------------------------------------------------|
        // Palette:                      |-------------------------------------|
        //
        // We just slide the palette mapping along the gradient, wrapping around as necessary. This results in a nice
        // animation.
        //
        // This used to be done on draw, we're just generating a texture atlas. Alternative is to do this in-shader,
        // but generating an atlas is easier to do.

        AtlasLayout layout = new AtlasLayout(new Sizei(16, 8), tex.image.size());
        RgbaImage result = RgbaImage.uninitialized(layout.geometry().size());

        for (int i = 0; i < 126; i++) {
            Palette palette = Palette.solid(new Color(0, 0, 0, 0));
            for (int index = 0; index <= 63; index++) {
                int remap = (index + i) % (2 * 63);
                if (remap >= 63)
                    remap = (2 * 63) - remap;
                palette.colors[index] = tex.palette.colors[remap];
            }

            Recti cell = layout.get(i);
            for (int y = 0; y < cell.h(); y++)
                for (int x = 0; x < cell.w(); x++)
                    result.set(x + cell.x(), y + cell.y(), palette.colors[tex.image.get(x, y)]);
        }

        return result;
    }

    @Override
    public Sizei loadSize() {
        Sizei iconSize = resources().iconSize(name());
        if (iconSize.isEmpty())
            iconSize = new Sizei(1, 1);
        return new AtlasLayout(new Sizei(16, 8), iconSize).geometry().size();
    }
}
