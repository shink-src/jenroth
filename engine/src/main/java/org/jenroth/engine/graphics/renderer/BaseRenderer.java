package org.jenroth.engine.graphics.renderer;

import static org.jenroth.arcomage.Arcomage.pArcomageGame;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmTrace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jenroth.application.GameConfig;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SpellFxBillboard;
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
import org.jenroth.gui.GUIProgressBar;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Rectf;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.media.MPlayer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.math.MathUtils;

public abstract class BaseRenderer extends Renderer {
    static final int CLASSIC_WIDTH = 640;
    static final int CLASSIC_HEIGHT = 480;

    protected Sizei outputRender = new Sizei(0, 0);
    protected Sizei outputPresent = new Sizei(0, 0);

    private record PalettedSpriteKey(long baseTexId, int paletteId) {}

    private final Map<PalettedSpriteKey, TextureRenderId> upscaledPalettedSprites = new HashMap<>();
    private final Set<PalettedSpriteKey> pendingPalettedSprites = ConcurrentHashMap.newKeySet();
    private final Map<PalettedSpriteKey, RgbaImage> readyPalettedSprites = new ConcurrentHashMap<>();
    private JscylTextureUpscaler jscylUpscaler;
    private boolean drawingUpscaleProgress = false;
    private long lastUpscaleProgressDrawMs = 0L;

    public BaseRenderer(GameConfig config, DecalBuilder decal_builder, SpellFxRenderer spellfx, Vis vis) {
        super(config, decal_builder, spellfx, vis);
    }

    @Override
    public void initialize() {
        updateRenderDimensions();
    }

    protected boolean isGpuTextureUpscalingActive() {
        return config != null && (config.graphics.TextureUpscaling.value().isGpu()
                || config.graphics.TextureUpscaling.value().isJscyl());
    }

    protected boolean isJscylUpscalingActive() {
        return config != null && config.graphics.TextureUpscaling.value().isJscyl();
    }

    protected synchronized JscylTextureUpscaler jscylUpscaler() {
        if (jscylUpscaler == null && config != null) {
            // Avoid running a second ncnn Vulkan compute instance concurrently with VulkanRenderer,
            // which starves the GPU during 3D gameplay; offline pre-upscaling (UpscaleTool) uses Vulkan.
            boolean useVulkan = config.graphics.JscylVulkan.value()
                    && config.graphics.Renderer.value() != RendererType.RENDERER_VULKAN;
            jscylUpscaler = new JscylTextureUpscaler(
                    useVulkan,
                    config.graphics.JscylModel.value());
        }
        return jscylUpscaler;
    }

    protected RgbaImage maybeUpscaleNamedBitmap(String bitmapName, boolean generated, RgbaImage fallbackDesaturated) {
        if (drawingUpscaleProgress || !isJscylUpscalingActive() || fallbackDesaturated == null
                || fallbackDesaturated.isEmpty()) {
            return fallbackDesaturated;
        }
        JscylTextureUpscaler u = jscylUpscaler();
        if (u == null)
            return fallbackDesaturated;
        if (!generated && bitmapName != null && !bitmapName.isEmpty()
                && engine != null && engine.resources() != null) {
            RgbaImage raw = engine.resources().undesaturatedBitmap(bitmapName);
            if (raw != null && !raw.isEmpty()) {
                RgbaImage cached = u.getCached(raw);
                if (cached != null)
                    return engine.resources().applyColorAdjustments(cached);
                RgbaImage upscaled = u.upscale(raw);
                return engine.resources().applyColorAdjustments(upscaled);
            }
        }
        return u.upscale(fallbackDesaturated);
    }

    protected boolean isNamedBitmapCached(String bitmapName, boolean generated, RgbaImage fallbackDesaturated) {
        if (!isJscylUpscalingActive())
            return true;
        JscylTextureUpscaler u = jscylUpscaler();
        if (u == null)
            return true;
        if (!generated && bitmapName != null && !bitmapName.isEmpty()
                && engine != null && engine.resources() != null) {
            RgbaImage raw = engine.resources().undesaturatedBitmap(bitmapName);
            if (raw != null && !raw.isEmpty())
                return u.isCached(raw);
        }
        return u.isCached(fallbackDesaturated);
    }

    protected RgbaImage maybeUpscaleTexture(RgbaImage image) {
        if (drawingUpscaleProgress || !isJscylUpscalingActive() || image == null || image.isEmpty())
            return image;
        JscylTextureUpscaler u = jscylUpscaler();
        return u != null ? u.upscale(image) : image;
    }

    protected boolean isFrameRecording() {
        return false;
    }

    protected void beginUpscaleProgressBatch() {
        lastUpscaleProgressDrawMs = 0L;
    }

    protected void reportUpscaleProgress(int completed, int total) {
        if (drawingUpscaleProgress || isFrameRecording() || total <= 0
                || GUIProgressBar.pGameLoadingUI_ProgressBar == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (completed > 0 && completed < total && now - lastUpscaleProgressDrawMs < 80L)
            return;
        lastUpscaleProgressDrawMs = now;
        drawingUpscaleProgress = true;
        try {
            GUIProgressBar.pGameLoadingUI_ProgressBar.drawUpscalingProgress(completed, total);
        } finally {
            drawingUpscaleProgress = false;
        }
    }

    @Override
    public TextureRenderId createAssetTexture(RgbaImage image) {
        return createTexture(maybeUpscaleTexture(image));
    }

    protected long resolvePalettedSpriteTexture(GraphicsImage sprite, int paletteId) {
        if (drawingUpscaleProgress || !isJscylUpscalingActive() || paletteId <= 0 || sprite == null
                || engine == null || engine.resources() == null) {
            return -1L;
        }
        JscylTextureUpscaler u = jscylUpscaler();
        if (u == null)
            return -1L;

        long baseId = sprite.renderId().value();
        PalettedSpriteKey key = new PalettedSpriteKey(baseId, paletteId);
        TextureRenderId existing = upscaledPalettedSprites.get(key);
        if (existing != null && existing.isValid())
            return existing.value();

        // Check if an async upscale finished and is ready to upload.
        RgbaImage ready = readyPalettedSprites.remove(key);
        if (ready != null) {
            pendingPalettedSprites.remove(key);
            TextureRenderId created = createTexture(engine.resources().applyColorAdjustments(ready));
            upscaledPalettedSprites.put(key, created);
            return created.value();
        }

        // Already queued in background: skip per-frame decode / SHA-256 / disk stat!
        if (pendingPalettedSprites.contains(key))
            return -1L;

        var rawPal = engine.resources().rawPalette(paletteId);
        if (rawPal == null || rawPal.colors == null)
            return -1L;

        // First check pre-upscaled cache using un-desaturated palette (matches UpscaleTool cache keys).
        RgbaImage decodedRaw = JscylTextureUpscaler.decodePalettedSprite(sprite.rgba(), rawPal.colors);
        RgbaImage cached = u.getCached(decodedRaw);
        if (cached != null) {
            TextureRenderId created = createTexture(engine.resources().applyColorAdjustments(cached));
            upscaledPalettedSprites.put(key, created);
            return created.value();
        }

        // Not in pre-upscaled cache: schedule once in background without blocking 3D rendering.
        if (pendingPalettedSprites.add(key)) {
            u.submitAsync(decodedRaw, result -> {
                if (result != null)
                    readyPalettedSprites.put(key, result);
                else
                    pendingPalettedSprites.remove(key);
            });
        }
        return -1L;
    }

    protected void onTextureDeleted(TextureRenderId id) {
        if (id == null || !id.isValid())
            return;
        long baseId = id.value();
        pendingPalettedSprites.removeIf(k -> k.baseTexId() == baseId);
        readyPalettedSprites.keySet().removeIf(k -> k.baseTexId() == baseId);
        if (upscaledPalettedSprites.isEmpty())
            return;
        Iterator<Map.Entry<PalettedSpriteKey, TextureRenderId>> it = upscaledPalettedSprites.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<PalettedSpriteKey, TextureRenderId> entry = it.next();
            if (entry.getKey().baseTexId() == baseId) {
                it.remove();
                deleteTexture(entry.getValue());
            }
        }
    }

    protected void releaseUpscaledPalettedSprites() {
        pendingPalettedSprites.clear();
        readyPalettedSprites.clear();
        if (upscaledPalettedSprites.isEmpty())
            return;
        List<TextureRenderId> toDelete = new ArrayList<>(upscaledPalettedSprites.values());
        upscaledPalettedSprites.clear();
        for (TextureRenderId tid : toDelete)
            deleteTexture(tid);
    }

    protected synchronized void closeJscylUpscaler() {
        if (jscylUpscaler != null) {
            jscylUpscaler.close();
            jscylUpscaler = null;
        }
    }

    protected int nextBillboardIndex() {
        if (uNumBillboardsToDrawD3D >= MAX_BILLBOARDS_D3D)
            return 0;

        int index = uNumBillboardsToDrawD3D++;
        pSortedBillboardRenderListD3D[index] = pBillboardRenderListD3D[index];

        return index;
    }

    protected void sortBillboards() {
        // we need to loop over all billboards from farthest to nearest
        Arrays.sort(pSortedBillboardRenderListD3D, 0, uNumBillboardsToDrawD3D,
                Comparator.comparingInt((RenderBillboardD3D billboard) -> billboard.view_space_z));
    }

    @Override
    public void transformBillboards() {
        for (int i = 0; i < Renderer.uNumBillboardsToDraw; ++i) {
            RenderBillboard p = pBillboardRenderList[i];
            if (p.sprite != null) {
                transformBillboard(p, i);
            } else {
                mmTrace("Billboard with no sprite!");
            }
        }
    }

    static Color blendColors(Color a1, Color a2) {
        int alpha = (a1.a() * a2.a() + 127) / 255;
        int blue = (a1.b() * a2.b() + 127) / 255;
        int green = (a1.g() * a2.g() + 127) / 255;
        int red = (a1.r() * a2.r() + 127) / 255;
        return new Color(red, green, blue, alpha);
    }

    protected void transformBillboard(RenderBillboard pBillboard, int parent) {
        GraphicsImage sprite = pBillboard.sprite;
        assert sprite != null;

        int billboard_index = nextBillboardIndex();
        RenderBillboardD3D billboard = pBillboardRenderListD3D[billboard_index];

        float scr_proj_x = pBillboard.screenspace_projection_factor.x();
        float scr_proj_y = pBillboard.screenspace_projection_factor.y();

        int dimming_level = pBillboard.dimming_level;
        Color diffuse = getActorTintColor(dimming_level, pBillboard);

        boolean opaquetest;
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            opaquetest = pBillboard.sTintColor.a() != 0;
        } else {
            opaquetest = (dimming_level & 0xFF000000) != 0;
        }

        if (config.graphics.Tinting.value() && (pBillboard.sTintColor.c32() & 0x00FFFFFF) != 0) {
            diffuse = blendColors(pBillboard.sTintColor, diffuse);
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
    public boolean addBillboardIfVisible(GraphicsImage sprite, int palette, Vec3f pos, Vec2f scale,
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
    public void makeParticleBillboardAndPush(Particle p) {
        int billboard_index = nextBillboardIndex();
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
    public void billboardSphereSpellFX(SpellFxBillboard a1, Color diffuse) {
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

        RenderBillboardD3D billboard = pBillboardRenderListD3D[nextBillboardIndex()];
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
    public void drawMonsterPortrait(Recti rc, SpriteFrame Portrait, int Y_Offset) {
        Recti rct = new Recti(rc.x() + 64 - Portrait.sprites[0].width() / 2, rc.y() + Y_Offset,
                Portrait.sprites[0].width(), Portrait.sprites[0].height());

        setUIClipRect(rc);
        drawImage(Portrait.sprites[0], rct, Portrait.paletteId);
        resetUIClipRect();
    }

    @Override
    public void drawSpecialEffectsQuad(GraphicsImage texture, int palette) {
        // TODO(captainurist): Old code used BR - TL (one less than actual width/height), preserving that behavior.
        Recti targetrect = new Recti(pViewport.x(), pViewport.y(), pViewport.w() - 1, pViewport.h() - 1);
        drawImage(texture, targetrect, palette, colorTable.MediumGrey);
    }

    @Override
    public void drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene() {
        doRenderBillboardsD3d();
        engine.drawDebugOutlines();
        spell_fx_renderer.renderSpecialEffects();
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
                        if (vis.doesRayIntersectBillboard((float) pDepth, i))
                            foundActors.add(actor);
                    }
                }
            }
        }
        return foundActors;
    }

    @Override
    public boolean reinitialize(boolean firstInit) {
        updateRenderDimensions();
        return true;
    }

    @Override
    public Sizei getRenderDimensions() {
        return outputRender;
    }

    @Override
    public Sizei getPresentDimensions() {
        return outputPresent;
    }

    @Override
    public boolean isWidescreenActive() {
        return config != null
                && config.graphics.WidescreenMode.value() != WidescreenMode.WIDESCREEN_CLASSIC_4_3
                && outputRender.w() > 640;
    }

    protected boolean isCentered43UiActive() {
        if (!isWidescreenActive())
            return false;
        if (MPlayer.pMovie_Track != null)
            return true;
        if (GUIProgressBar.pGameLoadingUI_ProgressBar != null
                && GUIProgressBar.pGameLoadingUI_ProgressBar.isFullscreenActive())
            return true;
        if (engine != null && org.jenroth.engine.Engine.uGameState == GameState.GAME_STATE_FINAL_WINDOW)
            return true;
        if (pArcomageGame != null && pArcomageGame._gameInProgress)
            return true;
        if (GUIWindow.getCurrentMenuID() != MenuType.MENU_NONE)
            return true;
        return GUIWindow.current_screen_type != ScreenType.SCREEN_GAME;
    }

    @Override
    public int activeUiOffsetX() {
        return isCentered43UiActive() ? (outputRender.w() - 640) / 2 : 0;
    }

    @Override
    public Sizei getUiDimensions() {
        return isCentered43UiActive() ? getClassicDimensions() : outputRender;
    }

    @Override
    public Sizei getClassicDimensions() {
        if (config != null && config.graphics.RenderFilter.value() == 0)
            return outputRender;
        return new Sizei(CLASSIC_WIDTH, CLASSIC_HEIGHT);
    }

    @Override
    public Recti getClassicViewport() {
        if (config == null)
            return pViewport;
        return computeViewport(getClassicDimensions(), WidescreenMode.WIDESCREEN_CLASSIC_4_3,
                config.graphics.ViewPortX1.value(), config.graphics.ViewPortY1.value(),
                config.graphics.ViewPortX2.value(), config.graphics.ViewPortY2.value());
    }

    @Override
    public void syncViewport() {
        if (config == null)
            return;
        if (isCentered43UiActive()) {
            pViewport = getClassicViewport();
        } else {
            pViewport = computeViewport(outputRender, config.graphics.WidescreenMode.value(),
                    config.graphics.ViewPortX1.value(), config.graphics.ViewPortY1.value(),
                    config.graphics.ViewPortX2.value(), config.graphics.ViewPortY2.value());
        }
    }

    protected Recti screenViewport() {
        int ox = activeUiOffsetX();
        return ox == 0 ? pViewport : new Recti(pViewport.x() + ox, pViewport.y(), pViewport.w(), pViewport.h());
    }

    @Override
    public HudLayout hudLayout() {
        if (!isWidescreenActive() || isCentered43UiActive())
            return HudLayout.CLASSIC;
        return computeHudLayout(outputRender, config.graphics.WidescreenMode.value());
    }

    @Override
    public Vec2i mapToRender(Vec2i position) {
        float renW = getRenderDimensions().w();
        float renH = getRenderDimensions().h();
        float prW = getPresentDimensions().w();
        float prH = getPresentDimensions().h();
        int offsetX = activeUiOffsetX();
        if (renW == prW && renH == prH)
            return new Vec2i(position.x() - offsetX, position.y());

        float ratioCorrection = Math.min(prW / renW, prH / renH);
        float w = renW * ratioCorrection;
        float h = renH * ratioCorrection;
        return new Vec2i((int) MathUtils.round((position.x() - (prW / 2 - w / 2)) / ratioCorrection) - offsetX,
                (int) MathUtils.round((position.y() - (prH / 2 - h / 2)) / ratioCorrection));
    }

    @Override
    public Vec2i mapToPresent(Vec2i position) {
        float renW = getRenderDimensions().w();
        float renH = getRenderDimensions().h();
        float prW = getPresentDimensions().w();
        float prH = getPresentDimensions().h();
        int offsetX = activeUiOffsetX();
        int shiftedX = position.x() + offsetX;
        if (renW == prW && renH == prH)
            return new Vec2i(shiftedX, position.y());

        float ratioCorrection = Math.min(prW / renW, prH / renH);
        float w = renW * ratioCorrection;
        float h = renH * ratioCorrection;
        return new Vec2i((int) MathUtils.round(shiftedX * ratioCorrection + (prW / 2 - w / 2)),
                (int) MathUtils.round(position.y() * ratioCorrection + (prH / 2 - h / 2)));
    }

    static Sizei computeLogicalRenderSize(Sizei present, int baseW, int baseH, int renderFilter, WidescreenMode mode) {
        if (renderFilter == 0)
            return present;
        if (mode == WidescreenMode.WIDESCREEN_CLASSIC_4_3 || present.w() <= 0 || present.h() <= 0)
            return new Sizei(baseW, baseH);
        int logicalH = baseH;
        int logicalW = Math.max(baseW, (int) MathUtils.round((double) logicalH * present.w() / present.h()));
        return new Sizei(logicalW, logicalH);
    }

    static Recti computeViewport(Sizei renderDims, WidescreenMode mode, int vpX1, int vpY1, int vpX2, int vpY2) {
        if (mode == WidescreenMode.WIDESCREEN_FLOATING_HUD && renderDims.w() > 640)
            return new Recti(0, 0, renderDims.w(), renderDims.h());
        int tlX = vpX1; // 8 in vanilla
        int tlY = vpY1; // 8 in vanilla
        int brX = renderDims.w() - vpX2; // 468 in vanilla
        int brY = renderDims.h() - vpY2; // 352 in vanilla
        return new Recti(tlX, tlY, Math.max(1, brX - tlX + 1), Math.max(1, brY - tlY + 1));
    }

    static HudLayout computeHudLayout(Sizei renderDims, WidescreenMode mode) {
        if (mode == WidescreenMode.WIDESCREEN_CLASSIC_4_3 || renderDims.w() <= 640)
            return HudLayout.CLASSIC;
        boolean floating = mode == WidescreenMode.WIDESCREEN_FLOATING_HUD;
        int rightShiftX = renderDims.w() - 640;
        int bottomShiftX = rightShiftX / 2;
        return new HudLayout(true, floating, rightShiftX, bottomShiftX, 468 + rightShiftX);
    }

    private void updateRenderDimensions() {
        outputPresent = window.size();

        WidescreenMode mode = config.graphics.WidescreenMode.value();
        // Keep logical UI/2D coordinates anchored to classic 480p height (640x480 in 4:3,
        // Hor+ width x 480 in widescreen); RenderWidth/RenderHeight control the internal
        // pixel framebuffer resolution in framebufferSize().
        outputRender = computeLogicalRenderSize(outputPresent, CLASSIC_WIDTH, CLASSIC_HEIGHT,
                config.graphics.RenderFilter.value(), mode);

        syncViewport();

        if (GUIWindow.pPrimaryWindow != null)
            GUIWindow.syncPrimaryWindowLayout();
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
        Vec3f viewspace = pCamera3D.viewClip(pos);
        if (viewspace == null)
            return null;
        return new ViewProjection(viewspace, pCamera3D.project(viewspace), pCamera3D.ViewPlaneDistPixels);
    }

    private static Color getActorTintColor(int dimming_level, RenderBillboard pBillboard) {
        return Lighting.getActorTintColor(dimming_level, 0, pBillboard.view_space_z, 0, pBillboard);
    }
}
