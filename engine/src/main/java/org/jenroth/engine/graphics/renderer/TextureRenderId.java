package org.jenroth.engine.graphics.renderer;

/**
 * Texture id, as used by {@code Renderer} API.
 *
 * <p>We only have an OpenGL implementation right now, so this is essentially a wrapper atop a {@code GLuint} that
 * removes all the integer operations.
 */
public record TextureRenderId(long value) {
    public TextureRenderId() {
        this(-1);
    }

    public boolean isValid() {
        return value != -1;
    }
}
