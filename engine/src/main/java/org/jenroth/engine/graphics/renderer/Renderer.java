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
import org.jenroth.engine.SpellFxBillboard;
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

    private GraphicsImage solidFillTexture;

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
        assert solidFillTexture == null;
    }

    public abstract void initialize();

    public abstract RgbaImage readScreenPixels();

    public abstract void clearTarget();

    public abstract void present();

    public abstract void beginLines2D();

    public abstract void endLines2D();

    public abstract void rasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor);

    public final void rasterLine2D(Vec2i a, Vec2i b, Color color) {
        rasterLine2D(a, b, color, color);
    }

    public abstract void beginScene3D();

    public abstract void makeParticleBillboardAndPush(Particle p);

    public abstract void drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene();

    public abstract void billboardSphereSpellFX(SpellFxBillboard a1, Color diffuse);

    public abstract void transformBillboards();

    public abstract boolean addBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id, int sector);

    public final boolean addBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id) {
        return addBillboardIfVisible(sprite, palette, pos, scale, flags, id, 0);
    }

    public abstract void drawProjectile(float srcX, float srcY, float a3, float a4,
            float dstX, float dstY, float a7, float a8,
            GraphicsImage texture);

    public abstract TextureRenderId createTexture(RgbaImage image);

    public TextureRenderId createAssetTexture(RgbaImage image) {
        return createTexture(image);
    }

    public abstract void deleteTexture(TextureRenderId id);

    public abstract void beginScene2D();

    public abstract void screenFade(Color color, float t);

    public abstract void setUIClipRect(Recti rect);

    public abstract void resetUIClipRect();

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
    public abstract void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color);

    public final void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect) {
        drawQuad2D(texture, srcRect, dstRect, colorTable.White);
    }

    public final void drawQuad2D(GraphicsImage texture, Recti srcRect, Vec2i dstPoint, Color color) {
        Recti dstRect = new Recti(dstPoint.x(), dstPoint.y(), srcRect.w(), srcRect.h());
        drawQuad2D(texture, srcRect, dstRect, color);
    }

    public final void drawQuad2D(GraphicsImage texture, Recti srcRect, Vec2i dstPoint) {
        drawQuad2D(texture, srcRect, dstPoint, colorTable.White);
    }

    public final void drawQuad2D(GraphicsImage texture, Vec2i dstPoint, Color color) {
        assert texture != null;
        Sizei size = texture.size();
        drawQuad2D(texture, new Recti(new Vec2i(), size), new Recti(dstPoint, size), color);
    }

    public final void drawQuad2D(GraphicsImage texture, Vec2i dstPoint) {
        drawQuad2D(texture, dstPoint, colorTable.White);
    }

    public final void fillRect(Recti rect, Color color) {
        Recti srcRect = new Recti(0, 0, 1, 1);
        drawQuad2D(solidFillTexture(), srcRect, rect, color);
    }

    // TODO(captainurist): DrawImage uses palette, should be refactored to use a separate palette shader.
    public abstract void drawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask32);

    public final void drawImage(GraphicsImage image, Recti rect, int paletteid) {
        drawImage(image, rect, paletteid, colorTable.White);
    }

    public final void drawImage(GraphicsImage image, Recti rect) {
        drawImage(image, rect, 0, colorTable.White);
    }

    public abstract void blendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity);

    public abstract void drawMonsterPortrait(Recti rc, SpriteFrame Portrait_Sprite, int Y_Offset);

    public abstract void beginTextNew(GraphicsImage texture);

    public abstract void endTextNew();

    public abstract void drawTextNew(Recti srcRect, Recti dstRect, TextColors colors);

    public abstract void drawOutdoorBuildings();

    public abstract void drawOutdoorSky();

    public abstract void drawOutdoorTerrain();

    /**
     * Takes a screenshot of the game viewport, w/o the UI elements.
     *
     * @param width                     Required width
     * @param height                    Required height.
     * @return                          Taken screenshot image.
     */
    public abstract RgbaImage makeViewportScreenshot(int width, int height);

    public abstract RgbaImage makeFullScreenshot();

    public abstract List<Actor> getActorsInViewport(int pDepth);

    public abstract void beginDecals();

    public abstract void endDecals();

    public abstract void drawDecal(Decal pDecal, float z_bias);

    public abstract void drawSpecialEffectsQuad(GraphicsImage texture, int palette);

    public abstract void drawIndoorFaces();

    public abstract void releaseTerrain();

    public abstract void releaseBSP();

    public abstract void drawTwodVerts();

    public abstract Sizei getRenderDimensions();

    public abstract Sizei getPresentDimensions();

    public Sizei getUiDimensions() {
        return getRenderDimensions();
    }

    public Sizei getClassicDimensions() {
        return getRenderDimensions();
    }

    public Recti getClassicViewport() {
        return org.jenroth.engine.graphics.Viewport.pViewport;
    }

    public void syncViewport() {}

    public int activeUiOffsetX() {
        return 0;
    }

    public boolean isWidescreenActive() {
        return false;
    }

    public HudLayout hudLayout() {
        return HudLayout.CLASSIC;
    }

    public abstract Vec2i mapToRender(Vec2i position);

    public abstract Vec2i mapToPresent(Vec2i position);

    public abstract boolean reinitialize(boolean firstInit);

    public final boolean reinitialize() {
        return reinitialize(false);
    }

    public abstract boolean reloadShaders();

    public abstract void doRenderBillboardsD3d();

    public abstract void flushAndScale();

    public abstract void swapBuffers();

    public abstract void beginOverlays();

    public abstract void endOverlays();

    /**
     * @return                          1x1 white texture for solid color fills. Initialized lazily on first use.
     */
    public final GraphicsImage solidFillTexture() {
        if (solidFillTexture == null)
            solidFillTexture = GraphicsImage.create(RgbaImage.solid(colorTable.White, 1, 1));
        return solidFillTexture;
    }

    protected final void releaseSolidFillTexture() {
        if (solidFillTexture != null) {
            solidFillTexture.close();
            solidFillTexture = null;
        }
    }
}
