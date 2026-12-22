package org.jenroth.media;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.Pid;
import org.jenroth.engine.SpellFX_Billboard;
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
    public Sizei GetRenderDimensions() {
        return new Sizei(640, 480);
    }

    @Override
    public Sizei GetPresentDimensions() {
        return new Sizei(640, 480);
    }

    @Override
    public TextureRenderId CreateTexture(RgbaImage image) {
        return new TextureRenderId(++textures);
    }

    @Override
    public void DeleteTexture(TextureRenderId id) {
        deletedTextures++;
    }

    @Override
    public void DrawImage(GraphicsImage image, Recti rect, int paletteid, Color colourmask32) {
        images.add(image.rgba().pixels().clone());
        imageRects.add(rect);
    }

    @Override
    public void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        if (texture == solidFillTexture()) {
            fills.add(color);
        } else {
            quads.add(srcRect);
        }
    }

    @Override
    public void BeginScene2D() {}

    @Override
    public void ClearTarget() {}

    @Override
    public void Present() {}

    @Override
    public void BeginLines2D() {}

    @Override
    public void RasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {}

    @Override
    public void EndLines2D() {}

    @Override
    public void Initialize() {
        throw unexpected();
    }

    @Override
    public RgbaImage ReadScreenPixels() {
        throw unexpected();
    }

    @Override
    public void BeginScene3D() {
        throw unexpected();
    }

    @Override
    public void MakeParticleBillboardAndPush(Particle p) {
        throw unexpected();
    }

    @Override
    public void DrawBillboards_And_MaybeRenderSpecialEffects_And_EndScene() {
        throw unexpected();
    }

    @Override
    public void BillboardSphereSpellFX(SpellFX_Billboard a1, Color diffuse) {
        throw unexpected();
    }

    @Override
    public void TransformBillboards() {
        throw unexpected();
    }

    @Override
    public boolean AddBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id, int sector) {
        throw unexpected();
    }

    @Override
    public void DrawProjectile(float srcX, float srcY, float a3, float a4, float dstX, float dstY, float a7, float a8,
            GraphicsImage texture) {
        throw unexpected();
    }

    @Override
    public void ScreenFade(Color color, float t) {
        throw unexpected();
    }

    @Override
    public void SetUIClipRect(Recti rect) {
        throw unexpected();
    }

    @Override
    public void ResetUIClipRect() {
        throw unexpected();
    }

    @Override
    public void BlendTextures(int a2, int a3, GraphicsImage a4, GraphicsImage a5, int t, int start_opacity,
            int end_opacity) {
        throw unexpected();
    }

    @Override
    public void DrawMonsterPortrait(Recti rc, SpriteFrame Portrait_Sprite, int Y_Offset) {
        throw unexpected();
    }

    @Override
    public void BeginTextNew(GraphicsImage texture) {
        throw unexpected();
    }

    @Override
    public void EndTextNew() {
        throw unexpected();
    }

    @Override
    public void DrawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {
        throw unexpected();
    }

    @Override
    public void DrawOutdoorBuildings() {
        throw unexpected();
    }

    @Override
    public void DrawOutdoorSky() {
        throw unexpected();
    }

    @Override
    public void DrawOutdoorTerrain() {
        throw unexpected();
    }

    @Override
    public RgbaImage MakeViewportScreenshot(int width, int height) {
        throw unexpected();
    }

    @Override
    public RgbaImage MakeFullScreenshot() {
        throw unexpected();
    }

    @Override
    public List<Actor> getActorsInViewport(int pDepth) {
        throw unexpected();
    }

    @Override
    public void BeginDecals() {
        throw unexpected();
    }

    @Override
    public void EndDecals() {
        throw unexpected();
    }

    @Override
    public void DrawDecal(Decal pDecal, float z_bias) {
        throw unexpected();
    }

    @Override
    public void DrawSpecialEffectsQuad(GraphicsImage texture, int palette) {
        throw unexpected();
    }

    @Override
    public void DrawIndoorFaces() {
        throw unexpected();
    }

    @Override
    public void ReleaseTerrain() {
        throw unexpected();
    }

    @Override
    public void ReleaseBSP() {
        throw unexpected();
    }

    @Override
    public void DrawTwodVerts() {
        throw unexpected();
    }

    @Override
    public Vec2i MapToRender(Vec2i position) {
        throw unexpected();
    }

    @Override
    public Vec2i MapToPresent(Vec2i position) {
        throw unexpected();
    }

    @Override
    public boolean Reinitialize(boolean firstInit) {
        throw unexpected();
    }

    @Override
    public boolean ReloadShaders() {
        throw unexpected();
    }

    @Override
    public void DoRenderBillboards_D3D() {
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
