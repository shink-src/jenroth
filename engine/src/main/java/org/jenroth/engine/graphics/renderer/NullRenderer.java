package org.jenroth.engine.graphics.renderer;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.application;
import static org.jenroth.engine.EngineGlobals.openGLContext;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.Decal;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.platform.PlatformOpenGLOptions;

/**
 * Renderer that draws nothing, used by headless runs.
 */
public class NullRenderer extends BaseRenderer {
    public NullRenderer(GameConfig config, DecalBuilder decal_builder, SpellFxRenderer spellfx, Vis vis) {
        super(config, decal_builder, spellfx, vis);
    }

    @Override
    public void close() {
        releaseSolidFillTexture();
        super.close();
    }

    @Override
    public void initialize() {
        application.initializeOpenGLContext(new PlatformOpenGLOptions());
        super.initialize();
    }

    @Override
    public RgbaImage readScreenPixels() {
        return RgbaImage.solid(new Color(), 640, 480);
    }

    @Override
    public void clearTarget() {}

    @Override
    public void present() {
        swapBuffers();
    }

    @Override
    public void beginLines2D() {}

    @Override
    public void endLines2D() {}

    @Override
    public void rasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {}

    @Override
    public void beginScene3D() {
        // TODO(captainurist): doesn't belong here.
        uNumBillboardsToDrawD3D = 0;
    }

    @Override
    public void drawProjectile(float srcX, float srcY, float a3, float a4,
            float dstX, float dstY, float a7, float a8,
            GraphicsImage texture) {}

    @Override
    public TextureRenderId createTexture(RgbaImage image) {
        return new TextureRenderId(1);
    }

    @Override
    public void deleteTexture(TextureRenderId id) {}

    @Override
    public void beginScene2D() {}

    @Override
    public void screenFade(Color color, float t) {}

    @Override
    public void setUIClipRect(Recti rect) {}

    @Override
    public void resetUIClipRect() {}

    @Override
    public void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        assert texture != null;
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_2D_TEXTURE, texture.name());
    }

    @Override
    public void drawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask) {}

    @Override
    public void blendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity) {}

    @Override
    public void beginTextNew(GraphicsImage texture) {}

    @Override
    public void endTextNew() {}

    @Override
    public void drawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {}

    @Override
    public void drawOutdoorBuildings() {}

    @Override
    public void drawOutdoorSky() {}

    @Override
    public void drawOutdoorTerrain() {}

    @Override
    public RgbaImage makeViewportScreenshot(int width, int height) {
        return RgbaImage.solid(new Color(), width, height);
    }

    @Override
    public RgbaImage makeFullScreenshot() {
        return RgbaImage.solid(new Color(), 640, 480);
    }

    @Override
    public void beginDecals() {}

    @Override
    public void endDecals() {}

    @Override
    public void drawDecal(Decal pDecal, float z_bias) {}

    @Override
    public void drawIndoorFaces() {}

    @Override
    public void releaseTerrain() {}

    @Override
    public void releaseBSP() {}

    @Override
    public void drawTwodVerts() {}

    @Override
    public boolean reloadShaders() {
        return true;
    }

    @Override
    public void doRenderBillboardsD3d() {
        sortBillboards();
    }

    @Override
    public void beginOverlays() {}

    @Override
    public void endOverlays() {}

    @Override
    public void flushAndScale() {}

    @Override
    public void swapBuffers() {
        openGLContext.swapBuffers();
    }
}
