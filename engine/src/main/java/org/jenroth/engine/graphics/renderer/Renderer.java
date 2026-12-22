package org.jenroth.engine.graphics.renderer;

import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.Arrays;
import java.util.List;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.Pid;
import org.jenroth.engine.graphics.BillboardFlag;
import org.jenroth.engine.graphics.Decal;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Particle;
import org.jenroth.engine.graphics.RenderBillboard;
import org.jenroth.engine.graphics.RenderBillboardD3D;
import org.jenroth.engine.SpellFX_Billboard;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.objects.Actor;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

public abstract class Renderer implements AutoCloseable {
    public static final int MAX_BILLBOARDS_D3D = 5000;

    public static Renderer render;

    public static final RenderBillboard[] pBillboardRenderList = new RenderBillboard[500];
    public static int uNumBillboardsToDraw = 0;

    public static final SkyBillboardStruct SkyBillboard = new SkyBillboardStruct();

    static {
        Arrays.setAll(pBillboardRenderList, i -> new RenderBillboard());
    }

    public GameConfig config = null;

    public final RenderBillboardD3D[] pBillboardRenderListD3D = new RenderBillboardD3D[MAX_BILLBOARDS_D3D];
    public final RenderBillboardD3D[] pSortedBillboardRenderListD3D = new RenderBillboardD3D[MAX_BILLBOARDS_D3D];
    public int uNumBillboardsToDrawD3D = 0; // TODO(captainurist): this is not properly cleared if BeginScene3D is not
                                            //                     called, resulting in dangling textures in
                                            //                     pBillboardRenderListD3D.

    public int drawcalls = 0;

    protected DecalBuilder decal_builder = null;
    protected SpellFxRenderer spell_fx_renderer = null;
    protected Vis vis = null;

    private GraphicsImage _solidFillTexture;

    public Renderer(GameConfig config, DecalBuilder decal_builder, SpellFxRenderer spellfx, Vis vis) {
        this.config = config;
        this.decal_builder = decal_builder;
        this.spell_fx_renderer = spellfx;
        this.vis = vis;

        for (int i = 0; i < pBillboardRenderListD3D.length; i++) {
            RenderBillboardD3D billboard = new RenderBillboardD3D();
            billboard.uNumVertices = 0;
            billboard.sParentBillboardID = 0;
            pBillboardRenderListD3D[i] = billboard;
        }
    }

    @Override
    public void close() {
        assert _solidFillTexture == null;
    }

    public abstract void Initialize();

    public abstract RgbaImage ReadScreenPixels();

    public abstract void ClearTarget();

    public abstract void Present();

    public abstract void BeginLines2D();

    public abstract void EndLines2D();

    public abstract void RasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor);

    public final void RasterLine2D(Vec2i a, Vec2i b, Color color) {
        RasterLine2D(a, b, color, color);
    }

    public abstract void BeginScene3D();

    public abstract void MakeParticleBillboardAndPush(Particle p);

    public abstract void DrawBillboards_And_MaybeRenderSpecialEffects_And_EndScene();

    public abstract void BillboardSphereSpellFX(SpellFX_Billboard a1, Color diffuse);

    public abstract void TransformBillboards();

    public abstract boolean AddBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id, int sector);

    public final boolean AddBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id) {
        return AddBillboardIfVisible(sprite, palette, pos, scale, flags, id, 0);
    }

    public abstract void DrawProjectile(float srcX, float srcY, float a3, float a4,
            float dstX, float dstY, float a7, float a8,
            GraphicsImage texture);

    public abstract TextureRenderId CreateTexture(RgbaImage image);

    public abstract void DeleteTexture(TextureRenderId id);

    public abstract void BeginScene2D();

    public abstract void ScreenFade(Color color, float t);

    public abstract void SetUIClipRect(Recti rect);

    public abstract void ResetUIClipRect();

    /**
     * Core 2D quad drawing function. All other 2D texture drawing functions (except {@code DrawImage}) delegate to this
     * one.
     *
     * @param texture                   The texture to draw.
     * @param srcRect                   Source rectangle in texture pixel coordinates.
     * @param dstRect                   Destination rectangle in screen pixels.
     * @param color                     Multiplicative color mask applied to the texture. Use {@code colorTable.White}
     *                                  for no tinting. RGB components scale the texture colors, alpha controls
     *                                  transparency.
     */
    public abstract void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color);

    public final void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect) {
        DrawQuad2D(texture, srcRect, dstRect, colorTable.White);
    }

    public final void DrawQuad2D(GraphicsImage texture, Recti srcRect, Vec2i dstPoint, Color color) {
        Recti dstRect = new Recti(dstPoint.x(), dstPoint.y(), srcRect.w(), srcRect.h());
        DrawQuad2D(texture, srcRect, dstRect, color);
    }

    public final void DrawQuad2D(GraphicsImage texture, Recti srcRect, Vec2i dstPoint) {
        DrawQuad2D(texture, srcRect, dstPoint, colorTable.White);
    }

    public final void DrawQuad2D(GraphicsImage texture, Vec2i dstPoint, Color color) {
        assert texture != null;
        Sizei size = texture.size();
        DrawQuad2D(texture, new Recti(new Vec2i(), size), new Recti(dstPoint, size), color);
    }

    public final void DrawQuad2D(GraphicsImage texture, Vec2i dstPoint) {
        DrawQuad2D(texture, dstPoint, colorTable.White);
    }

    public final void FillRect(Recti rect, Color color) {
        Recti srcRect = new Recti(0, 0, 1, 1);
        DrawQuad2D(solidFillTexture(), srcRect, rect, color);
    }

    // TODO(captainurist): DrawImage uses palette, should be refactored to use a separate palette shader.
    public abstract void DrawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask32);

    public final void DrawImage(GraphicsImage image, Recti rect, int paletteid) {
        DrawImage(image, rect, paletteid, colorTable.White);
    }

    public final void DrawImage(GraphicsImage image, Recti rect) {
        DrawImage(image, rect, 0, colorTable.White);
    }

    public abstract void BlendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity);

    public abstract void DrawMonsterPortrait(Recti rc, SpriteFrame Portrait_Sprite, int Y_Offset);

    public abstract void BeginTextNew(GraphicsImage texture);

    public abstract void EndTextNew();

    public abstract void DrawTextNew(Recti srcRect, Recti dstRect, TextColors colors);

    public abstract void DrawOutdoorBuildings();

    public abstract void DrawOutdoorSky();

    public abstract void DrawOutdoorTerrain();

    /**
     * Takes a screenshot of the game viewport, w/o the UI elements.
     *
     * @param width                     Required width
     * @param height                    Required height.
     * @return                          Taken screenshot image.
     */
    public abstract RgbaImage MakeViewportScreenshot(int width, int height);

    public abstract RgbaImage MakeFullScreenshot();

    public abstract List<Actor> getActorsInViewport(int pDepth);

    public abstract void BeginDecals();

    public abstract void EndDecals();

    public abstract void DrawDecal(Decal pDecal, float z_bias);

    public abstract void DrawSpecialEffectsQuad(GraphicsImage texture, int palette);

    public abstract void DrawIndoorFaces();

    public abstract void ReleaseTerrain();

    public abstract void ReleaseBSP();

    public abstract void DrawTwodVerts();

    public abstract Sizei GetRenderDimensions();

    public abstract Sizei GetPresentDimensions();

    public abstract Vec2i MapToRender(Vec2i position);

    public abstract Vec2i MapToPresent(Vec2i position);

    public abstract boolean Reinitialize(boolean firstInit);

    public final boolean Reinitialize() {
        return Reinitialize(false);
    }

    public abstract boolean ReloadShaders();

    public abstract void DoRenderBillboards_D3D();

    public abstract void flushAndScale();

    public abstract void swapBuffers();

    public abstract void beginOverlays();

    public abstract void endOverlays();

    /**
     * @return                          1x1 white texture for solid color fills. Initialized lazily on first use.
     */
    public final GraphicsImage solidFillTexture() {
        if (_solidFillTexture == null)
            _solidFillTexture = GraphicsImage.Create(RgbaImage.solid(colorTable.White, 1, 1));
        return _solidFillTexture;
    }

    protected final void releaseSolidFillTexture() {
        if (_solidFillTexture != null) {
            _solidFillTexture.close();
            _solidFillTexture = null;
        }
    }
}
