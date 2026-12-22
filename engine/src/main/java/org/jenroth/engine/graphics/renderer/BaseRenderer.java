package org.jenroth.engine.graphics.renderer;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_TRACE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SpellFX_Billboard;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.BillboardFlag;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Lighting;
import org.jenroth.engine.graphics.Particle;
import org.jenroth.engine.graphics.ParticleFlag;
import org.jenroth.engine.graphics.RenderBillboard;
import org.jenroth.engine.graphics.RenderBillboardD3D;
import org.jenroth.engine.graphics.SpriteFrame;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.AIState;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Rectf;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.math.MathUtils;

public abstract class BaseRenderer extends Renderer {
    protected Sizei outputRender = new Sizei(0, 0);
    protected Sizei outputPresent = new Sizei(0, 0);

    public BaseRenderer(GameConfig config, DecalBuilder decal_builder, SpellFxRenderer spellfx, Vis vis) {
        super(config, decal_builder, spellfx, vis);
    }

    @Override
    public void Initialize() {
        updateRenderDimensions();
    }

    protected int NextBillboardIndex() {
        if (uNumBillboardsToDrawD3D >= MAX_BILLBOARDS_D3D)
            return 0;

        int index = uNumBillboardsToDrawD3D++;
        pSortedBillboardRenderListD3D[index] = pBillboardRenderListD3D[index];

        return index;
    }

    protected void SortBillboards() {
        // we need to loop over all billboards from farthest to nearest
        Arrays.sort(pSortedBillboardRenderListD3D, 0, uNumBillboardsToDrawD3D,
                Comparator.comparingInt((RenderBillboardD3D billboard) -> billboard.view_space_z));
    }

    @Override
    public void TransformBillboards() {
        for (int i = 0; i < Renderer.uNumBillboardsToDraw; ++i) {
            RenderBillboard p = pBillboardRenderList[i];
            if (p.sprite != null) {
                TransformBillboard(p, i);
            } else {
                MM_TRACE("Billboard with no sprite!");
            }
        }
    }

    static Color BlendColors(Color a1, Color a2) {
        int alpha = (a1.a() * a2.a() + 127) / 255;
        int blue = (a1.b() * a2.b() + 127) / 255;
        int green = (a1.g() * a2.g() + 127) / 255;
        int red = (a1.r() * a2.r() + 127) / 255;
        return new Color(red, green, blue, alpha);
    }

    protected void TransformBillboard(RenderBillboard pBillboard, int parent) {
        GraphicsImage sprite = pBillboard.sprite;
        assert sprite != null;

        int billboard_index = NextBillboardIndex();
        RenderBillboardD3D billboard = pBillboardRenderListD3D[billboard_index];

        float scr_proj_x = pBillboard.screenspace_projection_factor.x();
        float scr_proj_y = pBillboard.screenspace_projection_factor.y();

        int dimming_level = pBillboard.dimming_level;
        Color diffuse = GetActorTintColor(dimming_level, pBillboard);

        boolean opaquetest;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            opaquetest = pBillboard.sTintColor.a() != 0;
        } else {
            opaquetest = (dimming_level & 0xFF000000) != 0;
        }

        if (config.graphics.Tinting.value() && (pBillboard.sTintColor.c32() & 0x00FFFFFF) != 0) {
            diffuse = BlendColors(pBillboard.sTintColor, diffuse);
            if (opaquetest)
                diffuse = new Color(diffuse.r() / 2, diffuse.g() / 2, diffuse.b() / 2, 0);
        }

        if (opaquetest) {
            billboard.opacity = RenderBillboardD3D.OpacityType.Opaque_3;
        } else {
            billboard.opacity = RenderBillboardD3D.OpacityType.Transparent;
        }

        float point_x = sprite.width() / 2;
        float point_y = sprite.height();
        if (pBillboard.flags.has(BillboardFlag.BILLBOARD_MIRRORED))
            point_x *= -1.0f;
        Vec2f screenPos = pBillboard.screenPos;
        setQuadVertex(billboard, 0, diffuse, screenPos.x() - point_x * scr_proj_x,
                screenPos.y() - point_y * scr_proj_y, pBillboard.view_space_z, 0.0f, 0.0f);

        point_x = sprite.width() / 2;
        point_y = 0;
        if (pBillboard.flags.has(BillboardFlag.BILLBOARD_MIRRORED))
            point_x = point_x * -1.0f;
        setQuadVertex(billboard, 1, diffuse, screenPos.x() - point_x * scr_proj_x,
                screenPos.y() - point_y * scr_proj_y, pBillboard.view_space_z, 0.0f, 1.0f);

        point_x = sprite.width() / 2;
        point_y = 0;
        if (pBillboard.flags.has(BillboardFlag.BILLBOARD_MIRRORED))
            point_x *= -1.0f;
        setQuadVertex(billboard, 2, diffuse, screenPos.x() + point_x * scr_proj_x,
                screenPos.y() - point_y * scr_proj_y, pBillboard.view_space_z, 1.0f, 1.0f);

        point_x = sprite.width() / 2;
        point_y = sprite.height();
        if (pBillboard.flags.has(BillboardFlag.BILLBOARD_MIRRORED))
            point_x *= -1.0f;
        setQuadVertex(billboard, 3, diffuse, screenPos.x() + point_x * scr_proj_x,
                screenPos.y() - point_y * scr_proj_y, pBillboard.view_space_z, 1.0f, 0.0f);

        billboard.uNumVertices = 4;

        billboard.texture = sprite;
        billboard.view_space_z = pBillboard.view_space_z;
        billboard.view_space_L2 = pBillboard.view_space_L2;
        billboard.sParentBillboardID = parent;
        billboard.paletteId = pBillboard.uPaletteId;
    }

    @Override
    public boolean AddBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
            Flags<BillboardFlag> flags, Pid id, int sector) {
        assert sprite != null; // TODO(pskelton): replace with a warning and return false.

        if (Renderer.uNumBillboardsToDraw >= pBillboardRenderList.length)
            return false;

        ViewProjection view = projectToViewport(pos);
        if (view != null) {
            Vec3f viewspace = view.viewspace();
            Vec2f projected = view.projected();
            Vec2f billScale = new Vec2f(scale.x() * view.viewPlaneDistPixels() / viewspace.x(),
                    scale.y() * view.viewPlaneDistPixels() / viewspace.x());
            float billboardWidth = billScale.x() * sprite.width();
            float billboardHeight = billScale.y() * sprite.height();
            Rectf billboardRect = new Rectf(projected.x() - billboardWidth / 2, projected.y() - billboardHeight,
                    billboardWidth, billboardHeight);

            if (pViewport.intersects(billboardRect)) {
                RenderBillboard bill = pBillboardRenderList[Renderer.uNumBillboardsToDraw++];

                bill.sprite = sprite;
                bill.worldPos = pos;
                bill.screenPos = projected;
                bill.view_space_z = (int) viewspace.x();
                bill.view_space_L2 = viewspace.length();
                bill.screenspace_projection_factor = billScale;
                bill.uPaletteId = (short) palette;
                bill.flags = flags;
                bill.uIndoorSectorID = sector;
                bill.object_pid = id;
                bill.dimming_level = 0;
                bill.sTintColor = new Color();
                return true;
            }
        }
        return false;
    }

    @Override
    public void MakeParticleBillboardAndPush(Particle p) {
        int billboard_index = NextBillboardIndex();
        RenderBillboardD3D billboard = pBillboardRenderListD3D[billboard_index];

        billboard.opacity = RenderBillboardD3D.OpacityType.Opaque_1;
        billboard.view_space_z = p.view_space_z;
        billboard.view_space_L2 = p.view_space_L2;
        billboard.sParentBillboardID = -1;
        billboard.texture = p.type.has(ParticleFlag.ParticleType_Diffuse) ? null : p.texture;
        billboard.paletteId = p.paletteID;
        billboard.uNumVertices = 4;

        float acos = (float) Math.cos(p.angle); // TODO(captainurist): taking cos of an INT angle? WTF?
        float asin = (float) Math.sin(p.angle);

        setParticleVertex(billboard, 0, p, acos, asin, -12, -12, 0.0f, 0.0f);
        setParticleVertex(billboard, 1, p, acos, asin, -12, 12, 0.0f, 1.0f);
        setParticleVertex(billboard, 2, p, acos, asin, 12, 12, 1.0f, 1.0f);
        setParticleVertex(billboard, 3, p, acos, asin, 12, -12, 1.0f, 0.0f);
    }

    //----- (004A4CC9) ---------------------------------------
    @Override
    public void BillboardSphereSpellFX(SpellFX_Billboard a1, Color diffuse) {
        // fireball / implosion sphere
        // TODO(pskelton): could draw in 3d rather than convert to billboard for ogl

        if (a1.uNumVertices < 3)
            return;

        float depth = 1000000.0f;
        int index = 0;
        for (int i = 0; i < a1.uNumVertices; ++i) {
            if (a1.field_104[i].pos.z() < depth) {
                depth = a1.field_104[i].pos.z();
                index = i;
            }
        }
        float view_space_L2 = a1.field_104[index].pos.length();

        RenderBillboardD3D billboard = pBillboardRenderListD3D[NextBillboardIndex()];
        billboard.sParentBillboardID = -1;
        billboard.opacity = RenderBillboardD3D.OpacityType.Opaque_2;
        billboard.texture = null;
        billboard.uNumVertices = a1.uNumVertices;
        billboard.paletteId = 0;
        billboard.view_space_z = (int) depth;
        billboard.view_space_L2 = view_space_L2;

        billboard.pQuads[3].pos = new Vec3f(0.0f, 0.0f, 0.0f);

        for (int i = 0; i < a1.uNumVertices; ++i) {
            billboard.pQuads[i].pos = a1.field_104[i].pos;
            billboard.pQuads[i].diffuse = diffuse.a() != 0 ? a1.field_104[i].diffuse : diffuse;
            billboard.pQuads[i].texcoord = new Vec2f(0.5f, 0.5f);
        }
    }

    @Override
    public void DrawMonsterPortrait(Recti rc, SpriteFrame Portrait, int Y_Offset) {
        Recti rct = new Recti(rc.x() + 64 - Portrait.sprites[0].width() / 2, rc.y() + Y_Offset,
                Portrait.sprites[0].width(), Portrait.sprites[0].height());

        SetUIClipRect(rc);
        DrawImage(Portrait.sprites[0], rct, Portrait.paletteId);
        ResetUIClipRect();
    }

    @Override
    public void DrawSpecialEffectsQuad(GraphicsImage texture, int palette) {
        // TODO(captainurist): Old code used BR - TL (one less than actual width/height), preserving that behavior.
        Recti targetrect = new Recti(pViewport.x(), pViewport.y(), pViewport.w() - 1, pViewport.h() - 1);
        DrawImage(texture, targetrect, palette, colorTable.MediumGrey);
    }

    @Override
    public void DrawBillboards_And_MaybeRenderSpecialEffects_And_EndScene() {
        DoRenderBillboards_D3D();
        engine.draw_debug_outlines();
        spell_fx_renderer.RenderSpecialEffects();
    }

    // TODO: should this be combined / moved out of render
    @Override
    public List<Actor> getActorsInViewport(int pDepth) {
        List<Actor> foundActors = new ArrayList<>();

        for (int i = 0; i < uNumBillboardsToDrawD3D; i++) {
            int renderId = pSortedBillboardRenderListD3D[i].sParentBillboardID;
            if (renderId == -1)
                continue; // E.g. spell particle.

            Pid pid = pBillboardRenderList[renderId].object_pid;
            if (pid.type() == org.jenroth.engine.ObjectType.OBJECT_Actor) {
                if (pBillboardRenderList[renderId].view_space_z <= pDepth) {
                    Actor actor = pActors.get(pid.id());
                    if (actor.aiState != AIState.Dead
                            && actor.aiState != AIState.Dying
                            && actor.aiState != AIState.Removed
                            && actor.aiState != AIState.Disabled
                            && actor.aiState != AIState.Materializing) {
                        if (vis.DoesRayIntersectBillboard((float) pDepth, i))
                            foundActors.add(actor);
                    }
                }
            }
        }
        return foundActors;
    }

    @Override
    public boolean Reinitialize(boolean firstInit) {
        updateRenderDimensions();
        return true;
    }

    @Override
    public Sizei GetRenderDimensions() {
        return outputRender;
    }

    @Override
    public Sizei GetPresentDimensions() {
        return outputPresent;
    }

    @Override
    public Vec2i MapToRender(Vec2i position) {
        float renW = GetRenderDimensions().w();
        float renH = GetRenderDimensions().h();
        float prW = GetPresentDimensions().w();
        float prH = GetPresentDimensions().h();
        if (renW == prW && renH == prH)
            return position;

        float ratioCorrection = Math.min(prW / renW, prH / renH);
        float w = renW * ratioCorrection;
        float h = renH * ratioCorrection;
        return new Vec2i((int) MathUtils.round((position.x() - (prW / 2 - w / 2)) / ratioCorrection),
                (int) MathUtils.round((position.y() - (prH / 2 - h / 2)) / ratioCorrection));
    }

    @Override
    public Vec2i MapToPresent(Vec2i position) {
        float renW = GetRenderDimensions().w();
        float renH = GetRenderDimensions().h();
        float prW = GetPresentDimensions().w();
        float prH = GetPresentDimensions().h();
        if (renW == prW && renH == prH)
            return position;

        float ratioCorrection = Math.min(prW / renW, prH / renH);
        float w = renW * ratioCorrection;
        float h = renH * ratioCorrection;
        return new Vec2i((int) MathUtils.round(position.x() * ratioCorrection + (prW / 2 - w / 2)),
                (int) MathUtils.round(position.y() * ratioCorrection + (prH / 2 - h / 2)));
    }

    private void updateRenderDimensions() {
        outputPresent = window.size();

        if (config.graphics.RenderFilter.value() != 0) {
            outputRender = new Sizei(config.graphics.RenderWidth.value(), config.graphics.RenderHeight.value());
        } else {
            outputRender = outputPresent;
        }

        // Set viewport from config values (inclusive TL/BR coordinates).
        int tlX = config.graphics.ViewPortX1.value(); // 8 in vanilla
        int tlY = config.graphics.ViewPortY1.value(); // 8 in vanilla
        int brX = outputRender.w() - config.graphics.ViewPortX2.value(); // 468 in vanilla
        int brY = outputRender.h() - config.graphics.ViewPortY2.value(); // 352 in vanilla
        pViewport = new Recti(tlX, tlY, brX - tlX + 1, brY - tlY + 1);
    }

    private static void setQuadVertex(RenderBillboardD3D billboard, int i, Color diffuse, float x, float y, float z,
            float u, float v) {
        billboard.pQuads[i].diffuse = diffuse;
        billboard.pQuads[i].pos = new Vec3f(x, y, z);
        billboard.pQuads[i].texcoord = new Vec2f(u, v);
    }

    private static void setParticleVertex(RenderBillboardD3D billboard, int i, Particle p, float acos, float asin,
            float cornerX, float cornerY, float u, float v) {
        setQuadVertex(billboard, i, p.fadedColor,
                (acos * cornerX - asin * cornerY) * p.screenspace_scale + (float) p.uScreenSpaceX,
                (acos * cornerY + asin * cornerX - 12.0f) * p.screenspace_scale + (float) p.uScreenSpaceY,
                p.view_space_z, u, v);
    }

    private record ViewProjection(Vec3f viewspace, Vec2f projected, float viewPlaneDistPixels) {}

    /**
     * @return                              Camera projection of {@code pos}, or {@code null} if it is clipped.
     */
    private static ViewProjection projectToViewport(Vec3f pos) {
        Vec3f viewspace = pCamera3D.ViewClip(pos);
        if (viewspace == null)
            return null;
        return new ViewProjection(viewspace, pCamera3D.Project(viewspace), pCamera3D.ViewPlaneDistPixels);
    }

    private static Color GetActorTintColor(int dimming_level, RenderBillboard pBillboard) {
        return Lighting.GetActorTintColor(dimming_level, 0, pBillboard.view_space_z, 0, pBillboard);
    }
}
