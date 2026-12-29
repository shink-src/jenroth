package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.renderer.Renderer.render;

import org.jenroth.engine.graphics.renderer.TextureRenderId;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;

/**
 * An image with a GPU texture, created either from pixels or from a loader that reads them on first use.
 */
public class GraphicsImage implements AutoCloseable {
    private String name = "";
    private ImageLoader loader;
    private Sizei size; // From the loader's loadSize() or from the loaded image, whichever comes first.
    private RgbaImage rgba; // Empty image if the loader failed.
    private TextureRenderId renderId = new TextureRenderId();

    private GraphicsImage() {}

    /**
     * @param image                         Pixels, the result takes ownership of them.
     * @return                              Image with a texture already created.
     */
    public static GraphicsImage create(RgbaImage image) {
        GraphicsImage result = new GraphicsImage();
        result.size = image.size();
        result.rgba = image;
        result.renderId = render.createTexture(result.rgba);
        return result;
    }

    public static GraphicsImage create(int width, int height) {
        assert width > 0 && height > 0;
        return create(RgbaImage.solid(new Color(), width, height));
    }

    public static GraphicsImage create(Sizei size) {
        return create(size.w(), size.h());
    }

    public static GraphicsImage create(ImageLoader loader) {
        GraphicsImage result = new GraphicsImage();
        result.name = loader.name();
        result.loader = loader;
        return result;
    }

    @Override
    public void close() {
        if (render != null) // GPU textures go away with the GL context once the renderer is shut down.
            releaseRenderId();
    }

    public int width() {
        return size().w();
    }

    public int height() {
        return size().h();
    }

    public Sizei size() {
        if (size == null)
            size = loader.loadSize();
        return size;
    }

    public RgbaImage rgba() {
        if (rgba == null) {
            rgba = loader.loadRgba();
            assert size == null || rgba.size().equals(size);
            size = rgba.size();
        }
        return rgba;
    }

    public String name() {
        return name;
    }

    public boolean isUpscalableAsset() {
        return loader != null && !(loader instanceof SpritesLodLoader);
    }

    public TextureRenderId renderId() {
        if (!renderId.isValid())
            renderId = isUpscalableAsset() ? render.createAssetTexture(rgba()) : render.createTexture(rgba());

        return renderId;
    }

    public void releaseRenderId() {
        if (!renderId.isValid())
            return;

        render.deleteTexture(renderId);
        renderId = new TextureRenderId();
    }
}
