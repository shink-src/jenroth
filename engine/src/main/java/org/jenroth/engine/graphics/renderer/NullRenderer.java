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
    public void Initialize() {
        application.initializeOpenGLContext(new PlatformOpenGLOptions());
        super.Initialize();
    }

    @Override
    public RgbaImage ReadScreenPixels() {
        return RgbaImage.solid(new Color(), 640, 480);
    }

    @Override
    public void ClearTarget() {}

    @Override
    public void Present() {
        swapBuffers();
    }

    @Override
    public void BeginLines2D() {}

    @Override
    public void EndLines2D() {}

    @Override
    public void RasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {}

    @Override
    public void BeginScene3D() {
        // TODO(captainurist): doesn't belong here.
        uNumBillboardsToDrawD3D = 0;
    }

    @Override
    public void DrawProjectile(float srcX, float srcY, float a3, float a4,
            float dstX, float dstY, float a7, float a8,
            GraphicsImage texture) {}

    @Override
    public TextureRenderId CreateTexture(RgbaImage image) {
        return new TextureRenderId(1);
    }

    @Override
    public void DeleteTexture(TextureRenderId id) {}

    @Override
    public void BeginScene2D() {}

    @Override
    public void ScreenFade(Color color, float t) {}

    @Override
    public void SetUIClipRect(Recti rect) {}

    @Override
    public void ResetUIClipRect() {}

    @Override
    public void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        assert texture != null;
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_2D_TEXTURE, texture.name());
    }

    @Override
    public void DrawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask) {}

    @Override
    public void BlendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity) {}

    @Override
    public void BeginTextNew(GraphicsImage texture) {}

    @Override
    public void EndTextNew() {}

    @Override
    public void DrawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {}

    @Override
    public void DrawOutdoorBuildings() {}

    @Override
    public void DrawOutdoorSky() {}

    @Override
    public void DrawOutdoorTerrain() {}

    @Override
    public RgbaImage MakeViewportScreenshot(int width, int height) {
        return RgbaImage.solid(new Color(), width, height);
    }

    @Override
    public RgbaImage MakeFullScreenshot() {
        return RgbaImage.solid(new Color(), 640, 480);
    }

    @Override
    public void BeginDecals() {}

    @Override
    public void EndDecals() {}

    @Override
    public void DrawDecal(Decal pDecal, float z_bias) {}

    @Override
    public void DrawIndoorFaces() {}

    @Override
    public void ReleaseTerrain() {}

    @Override
    public void ReleaseBSP() {}

    @Override
    public void DrawTwodVerts() {}

    @Override
    public boolean ReloadShaders() {
        return true;
    }

    @Override
    public void DoRenderBillboards_D3D() {
        SortBillboards();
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
