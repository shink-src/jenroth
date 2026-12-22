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
    private String _name = "";
    private ImageLoader _loader;
    private Sizei _size; // From the loader's loadSize() or from the loaded image, whichever comes first.
    private RgbaImage _rgba; // Empty image if the loader failed.
    private TextureRenderId _renderId = new TextureRenderId();

    private GraphicsImage() {}

    /**
     * @param image                         Pixels, the result takes ownership of them.
     * @return                              Image with a texture already created.
     */
    public static GraphicsImage Create(RgbaImage image) {
        GraphicsImage result = new GraphicsImage();
        result._size = image.size();
        result._rgba = image;
        result._renderId = render.CreateTexture(result._rgba);
        return result;
    }

    public static GraphicsImage Create(int width, int height) {
        assert width > 0 && height > 0;
        return Create(RgbaImage.solid(new Color(), width, height));
    }

    public static GraphicsImage Create(Sizei size) {
        return Create(size.w(), size.h());
    }

    public static GraphicsImage Create(ImageLoader loader) {
        GraphicsImage result = new GraphicsImage();
        result._name = loader.name();
        result._loader = loader;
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
        if (_size == null)
            _size = _loader.loadSize();
        return _size;
    }

    public RgbaImage rgba() {
        if (_rgba == null) {
            _rgba = _loader.loadRgba();
            assert _size == null || _rgba.size().equals(_size);
            _size = _rgba.size();
        }
        return _rgba;
    }

    public String name() {
        return _name;
    }

    public TextureRenderId renderId() {
        if (!_renderId.isValid())
            _renderId = render.CreateTexture(rgba());

        return _renderId;
    }

    public void releaseRenderId() {
        if (!_renderId.isValid())
            return;

        render.DeleteTexture(_renderId);
        _renderId = new TextureRenderId();
    }
}
