package org.jenroth.media;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.Pid;
import org.jenroth.engine.SpellFxBillboard;
import org.jenroth.engine.graphics.BillboardFlag;
import org.jenroth.engine.graphics.Decal;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Particle;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.renderer.Renderer;
import org.jenroth.engine.graphics.renderer.TextColors;
import org.jenroth.engine.graphics.renderer.TextureRenderId;
import org.jenroth.engine.objects.Actor;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;

/**
 * Renderer that records the 2D drawing of a test and fails on anything else.
 */
public class RecordingRenderer extends Renderer {
    public final List<int[]> images = new ArrayList<>();
    public final List<Recti> imageRects = new ArrayList<>();
    public final List<Recti> quads = new ArrayList<>(); // Source rectangles.
    public final List<Color> fills = new ArrayList<>();
    public int textures = 0;
    public int deletedTextures = 0;

    public RecordingRenderer() {
        super(null, null, null, null);
    }

    private static AssertionError unexpected() {
        return new AssertionError("Unexpected renderer call");
    }

    @Override
    public Sizei getRenderDimensions() {
        return new Sizei(640, 480);
    }

    @Override
    public Sizei getPresentDimensions() {
        return new Sizei(640, 480);
    }

    @Override
    public TextureRenderId createTexture(RgbaImage image) {
        return new TextureRenderId(++textures);
    }

    @Override
    public void deleteTexture(TextureRenderId id) {
        deletedTextures++;
    }

    @Override
    public void drawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask32) {
        images.add(image.rgba().pixels().clone());
        imageRects.add(rect);
    }

    @Override
    public void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        if (texture == solidFillTexture()) {
            fills.add(color);
        } else {
            quads.add(srcRect);
        }
    }

    @Override
    public void beginScene2D() {}

    @Override
    public void clearTarget() {}

    @Override
    public void present() {}

    @Override
    public void beginLines2D() {}

    @Override
    public void rasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {}

    @Override
    public void endLines2D() {}

    @Override
    public void initialize() {
        throw unexpected();
    }

    @Override
    public RgbaImage readScreenPixels() {
        throw unexpected();
    }

    @Override
    public void beginScene3D() {
        throw unexpected();
    }

    @Override
    public void makeParticleBillboardAndPush(Particle p) {
        throw unexpected();
    }

    @Override
    public void drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene() {
        throw unexpected();
    }

    @Override
    public void billboardSphereSpellFX(SpellFxBillboard a1, Color diffuse) {
        throw unexpected();
    }

    @Override
    public void transformBillboards() {
        throw unexpected();
    }

    @Override
    public boolean addBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id, int sector) {
        throw unexpected();
    }

    @Override
    public void drawProjectile(float srcX, float srcY, float a3, float a4, float dstX, float dstY, float a7, float a8,
            GraphicsImage texture) {
        throw unexpected();
    }

    @Override
    public void screenFade(Color color, float t) {
        throw unexpected();
    }

    @Override
    public void setUIClipRect(Recti rect) {
        throw unexpected();
    }

    @Override
    public void resetUIClipRect() {
        throw unexpected();
    }

    @Override
    public void blendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity) {
        throw unexpected();
    }

    @Override
    public void drawMonsterPortrait(Recti rc, SpriteFrame Portrait_Sprite, int Y_Offset) {
        throw unexpected();
    }

    @Override
    public void beginTextNew(GraphicsImage texture) {
        throw unexpected();
    }

    @Override
    public void endTextNew() {
        throw unexpected();
    }

    @Override
    public void drawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {
        throw unexpected();
    }

    @Override
    public void drawOutdoorBuildings() {
        throw unexpected();
    }

    @Override
    public void drawOutdoorSky() {
        throw unexpected();
    }

    @Override
    public void drawOutdoorTerrain() {
        throw unexpected();
    }

    @Override
    public RgbaImage makeViewportScreenshot(int width, int height) {
        throw unexpected();
    }

    @Override
    public RgbaImage makeFullScreenshot() {
        throw unexpected();
    }

    @Override
    public List<Actor> getActorsInViewport(int pDepth) {
        throw unexpected();
    }

    @Override
    public void beginDecals() {
        throw unexpected();
    }

    @Override
    public void endDecals() {
        throw unexpected();
    }

    @Override
    public void drawDecal(Decal pDecal, float z_bias) {
        throw unexpected();
    }

    @Override
    public void drawSpecialEffectsQuad(GraphicsImage texture, int palette) {
        throw unexpected();
    }

    @Override
    public void drawIndoorFaces() {
        throw unexpected();
    }

    @Override
    public void releaseTerrain() {
        throw unexpected();
    }

    @Override
    public void releaseBSP() {
        throw unexpected();
    }

    @Override
    public void drawTwodVerts() {
        throw unexpected();
    }

    @Override
    public Vec2i mapToRender(Vec2i position) {
        throw unexpected();
    }

    @Override
    public Vec2i mapToPresent(Vec2i position) {
        throw unexpected();
    }

    @Override
    public boolean reinitialize(boolean firstInit) {
        throw unexpected();
    }

    @Override
    public boolean reloadShaders() {
        throw unexpected();
    }

    @Override
    public void doRenderBillboardsD3d() {
        throw unexpected();
    }

    @Override
    public void flushAndScale() {
        throw unexpected();
    }

    @Override
    public void swapBuffers() {
        throw unexpected();
    }

    @Override
    public void beginOverlays() {
        throw unexpected();
    }

    @Override
    public void endOverlays() {
        throw unexpected();
    }
}
