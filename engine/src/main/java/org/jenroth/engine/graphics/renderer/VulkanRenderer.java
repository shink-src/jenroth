package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.vulkan.KHRAccelerationStructure.VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR;
import static org.lwjgl.vulkan.KHRSwapchain.VK_ERROR_OUT_OF_DATE_KHR;
import static org.lwjgl.vulkan.KHRSwapchain.VK_SUBOPTIMAL_KHR;
import static org.lwjgl.vulkan.KHRSwapchain.vkAcquireNextImageKHR;
import static org.lwjgl.vulkan.KHRSwapchain.vkQueuePresentKHR;
import static org.lwjgl.vulkan.VK10.*;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.OpenGLRenderer.*;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.library.logger.Logger.mmTrace;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkClearColorValue;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageMemoryBarrier;
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.lwjgl.vulkan.VkWriteDescriptorSetAccelerationStructureKHR;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.data.TileData;
import org.jenroth.engine.data.TileFlag;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVSector;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.Bloodsplat;
import org.jenroth.engine.graphics.Decal;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.FrameLimiter;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.LocationFlag;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.OutdoorTerrain;
import org.jenroth.engine.graphics.PolygonType;
import org.jenroth.engine.graphics.RenderBillboardD3D;
import org.jenroth.engine.graphics.RenderVertexD3D3;
import org.jenroth.engine.graphics.RenderVertexSoft;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.library.color.Color;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.geometry.BBoxf;
import org.jenroth.library.geometry.Planef;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.image.ImageFunctions;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.math.MathUtils;

import imgui.ImGui;

/**
 * Vulkan 1.1+ renderer with full 4:3 offscreen resolution, precompiled SPIR-V pipelines,
 * Vulkan ImGui overlay support, and FSR 3 Native AA (Halton jitter + depth-reprojected TAA + RCAS sharpening).
 */
public class VulkanRenderer extends BaseRenderer {
    private static final int PALETTE_COUNT = 1000;
    private static final int DEFAULT_AMBIENT_LIGHT_LEVEL = 0;

    private record DeferredDelete(long frameNumber, VulkanContext.AllocatedImage image) {}

    private VulkanContext ctx;
    private VulkanSwapchain swapchain;
    private VulkanOffscreenTarget offscreen;
    private VulkanPipelines pipelines;
    private VulkanImGui imgui;
    private VulkanRayTracing rayTracing;
    private int prevLightingMode = 0; // 0 = raster, 1 = ray tracing, 2 = path tracing
    private boolean prevPtDenoise = true;
    private WidescreenMode prevWidescreenMode;
    private int prevUiOffsetX = 0;
    private boolean warnedUnsupportedRt = false;
    private boolean inPtGeomRenderPass = false;
    private boolean ptGeometryDirty = false;
    private final Matrix4f ptPrevViewProj = new Matrix4f();
    private boolean ptHasPrevViewProj = false;
    private final VulkanDynamicArena[] arenas = new VulkanDynamicArena[VulkanSwapchain.MAX_FRAMES_IN_FLIGHT];

    private int frameIndex = 0;
    private long frameNumber = 0;
    private boolean frameRecording = false;
    private boolean inMainRenderPass = false;
    private boolean swapchainAcquired = false;
    private int acquiredImageIndex = -1;
    private boolean overlayRenderedThisFrame = false;

    private Sizei outputFramebuffer = new Sizei(0, 0);
    private Recti clipRect = new Recti();
    private final FrameLimiter frameLimiter = new FrameLimiter();

    // Matrices & FSR 3 Native AA temporal state.
    private final Matrix4f projmat = new Matrix4f();
    private final Matrix4f viewmat = new Matrix4f();
    private final Matrix4f unjitteredViewProj = new Matrix4f();
    private final Matrix4f prevViewProj = new Matrix4f();
    private boolean hasPrevViewProj = false;
    private boolean rendered3dThisFrame = false;
    private boolean suppressJitter = false;
    private float jitterPxX = 0.0f;
    private float jitterPxY = 0.0f;
    private int jitterFrameIndex = 0;
    private Vec3f prevCameraPos = new Vec3f();
    private LevelType prevLevelType = LevelType.LEVEL_NULL;

    // Scene state.
    private final OpenGLShaderParams.FogUniforms fog = new OpenGLShaderParams.FogUniforms();
    private float gamma = 1.0f;

    // Textures.
    private long nextTextureId = 1;
    private final Map<Long, VulkanContext.AllocatedImage> textures = new HashMap<>();
    private final Deque<DeferredDelete> deferredDeletes = new ArrayDeque<>();
    private VulkanContext.AllocatedImage paletteTexture;

    // Terrain / Outdoor Buildings / BSP resources.
    private boolean terrainBuilt = false;
    private OpenGLShaderParams.ShaderVertex[] terrainVertices;
    private VulkanContext.AllocatedBuffer terrainBuffer;
    private int terrainVertexCount = 0;
    private final Map<String, Integer> terrainTexMap = new HashMap<>();
    private final int[] terrainTexSizes = new int[8];
    private final int[] terrainTexLoaded = new int[8];
    private final VulkanContext.AllocatedImage[] terrainTextures = new VulkanContext.AllocatedImage[8];

    private boolean outbuildBuilt = false;
    private final Map<String, Integer> outbuildTexMap = new HashMap<>();
    private final int[] outbuildTexWidths = new int[16];
    private final int[] outbuildTexHeights = new int[16];
    private final int[] outbuildTexLoaded = new int[16];
    private final VulkanContext.AllocatedImage[] outbuildTextures = new VulkanContext.AllocatedImage[16];
    private final List<List<OpenGLShaderParams.ShaderVertex>> outbuildVertices = vertexLists(16);

    private boolean bspBuilt = false;
    private final Map<String, Integer> bspTexMap = new HashMap<>();
    private final int[] bspTexWidths = new int[16];
    private final int[] bspTexHeights = new int[16];
    private final int[] bspTexLoaded = new int[16];
    private final VulkanContext.AllocatedImage[] bspTextures = new VulkanContext.AllocatedImage[16];
    private final List<List<OpenGLShaderParams.ShaderVertex>> bspVertices = vertexLists(16);

    // Dynamic batch lists.
    private final RenderVertexSoft[] vertexRenderList = vertexArray(50);
    private final RenderVertexSoft[] buildingSplatScratch = vertexArray(50);
    private final List<OpenGLShaderParams.LineVertex> lineVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.DecalVertex> decalVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.ForcePerVertex> forcePerVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.BillboardVertex> billboardVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.TwoDVertex> twodVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.TextVertex> textVertices = new ArrayList<>();
    private long textTextureId = 0;
    private Sizei textAtlasSize = new Sizei(0, 0);

    public VulkanRenderer(GameConfig config, DecalBuilder decalBuilder, SpellFxRenderer spellFx, Vis vis) {
        super(config, decalBuilder, spellFx, vis);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (window == null)
            throw new OeException("Cannot initialize the Vulkan renderer without a window");

        ctx = new VulkanContext(window.nativeHandle());
        Sizei winSize = window.size();
        swapchain = new VulkanSwapchain(ctx, Math.max(1, winSize.w()), Math.max(1, winSize.h()),
                config.graphics.VSync.value());
        for (int i = 0; i < arenas.length; i++)
            arenas[i] = new VulkanDynamicArena(ctx);

        super.reinitialize(true);
        outputFramebuffer = framebufferSize(outputPresent, outputRender,
                config.graphics.RenderWidth.value(), config.graphics.RenderHeight.value());
        offscreen = new VulkanOffscreenTarget(ctx, outputFramebuffer.w(), outputFramebuffer.h());
        pipelines = new VulkanPipelines(ctx, offscreen.mainRenderPass(), offscreen.postRenderPass(),
                swapchain.overlayRenderPass(), offscreen.ptGeomRenderPass(),
                offscreen.svgfTemporalRenderPass(), offscreen.svgfAtrousRenderPass());
        imgui = new VulkanImGui(ctx, pipelines);
        if (ctx.supportsRayTracing())
            rayTracing = new VulkanRayTracing(ctx);
        prevLightingMode = currentLightingMode();
        prevPtDenoise = config.graphics.PathTracingDenoise.value();
        prevWidescreenMode = config.graphics.WidescreenMode.value();
        clipRect = null;

        mmInfo("Vulkan renderer initialized (FSR 3 Native AA: {}, sharpness: {}, texture upscaling: {}, "
                + "ray tracing: {}, path tracing: {} (bounces: {}, denoise: {}) [supported: {}]).",
                config.graphics.Fsr3NativeAA.value(), config.graphics.Fsr3Sharpness.value(),
                config.graphics.TextureUpscaling.value(), config.graphics.RayTracing.value(),
                config.graphics.PathTracing.value(), config.graphics.PathTracingBounces.value(),
                config.graphics.PathTracingDenoise.value(), ctx.supportsRayTracing());
    }

    @Override
    public void close() {
        mmInfo("RenderVk - Destructor");
        releaseUpscaledPalettedSprites();
        closeJscylUpscaler();
        releaseSolidFillTexture();
        if (ctx != null) {
            vkDeviceWaitIdle(ctx.device());
            releaseTerrain();
            releaseBSP();
            if (rayTracing != null) {
                rayTracing.close();
                rayTracing = null;
            }
            if (paletteTexture != null) {
                ctx.destroyImage(paletteTexture);
                paletteTexture = null;
            }
            for (DeferredDelete d : deferredDeletes)
                ctx.destroyImage(d.image);
            deferredDeletes.clear();
            for (VulkanContext.AllocatedImage img : textures.values())
                ctx.destroyImage(img);
            textures.clear();

            if (imgui != null) {
                imgui.close();
                imgui = null;
            }
            if (pipelines != null) {
                pipelines.close();
                pipelines = null;
            }
            if (offscreen != null) {
                offscreen.close();
                offscreen = null;
            }
            for (int i = 0; i < arenas.length; i++) {
                if (arenas[i] != null) {
                    arenas[i].close();
                    arenas[i] = null;
                }
            }
            if (swapchain != null) {
                swapchain.close();
                swapchain = null;
            }
            ctx.close();
            ctx = null;
        }
        super.close();
    }

    @Override
    public boolean reinitialize(boolean firstInit) {
        if (ctx == null)
            return false;

        vkDeviceWaitIdle(ctx.device());
        finishFrameIfNeeded();

        super.reinitialize(firstInit);
        outputFramebuffer = framebufferSize(outputPresent, outputRender,
                config.graphics.RenderWidth.value(), config.graphics.RenderHeight.value());
        offscreen.recreate(outputFramebuffer.w(), outputFramebuffer.h());
        swapchain.recreate(Math.max(1, outputPresent.w()), Math.max(1, outputPresent.h()),
                config.graphics.VSync.value());
        clipRect = null;
        prevWidescreenMode = config.graphics.WidescreenMode.value();
        hasPrevViewProj = false;
        ptHasPrevViewProj = false;

        if (config.window.ReloadTex.value()) {
            assets.releaseAllTextures();
            releaseTerrain();
            releaseBSP();
            if (rayTracing != null)
                rayTracing.flushDeferredDeletes(frameNumber, true);
        }
        return true;
    }

    @Override
    public boolean reloadShaders() {
        if (ctx == null)
            return false;
        vkDeviceWaitIdle(ctx.device());
        pipelines.close();
        pipelines = new VulkanPipelines(ctx, offscreen.mainRenderPass(), offscreen.postRenderPass(),
                swapchain.overlayRenderPass(), offscreen.ptGeomRenderPass(),
                offscreen.svgfTemporalRenderPass(), offscreen.svgfAtrousRenderPass());
        return true;
    }

    // --- Frame / command buffer lifecycle ---

    private VkCommandBuffer currentCmd() {
        if (!frameRecording) {
            try (MemoryStack stack = stackPush()) {
                vkWaitForFences(ctx.device(), stack.longs(swapchain.inFlightFence(frameIndex)), true,
                        Long.MAX_VALUE);
                vkResetFences(ctx.device(), stack.longs(swapchain.inFlightFence(frameIndex)));
                arenas[frameIndex].reset();
                flushDeferredDeletes(false);
                if (rayTracing != null)
                    rayTracing.flushDeferredDeletes(frameNumber, false);

                VkCommandBuffer cmd = swapchain.commandBuffer(frameIndex);
                vkResetCommandBuffer(cmd, 0);
                VkCommandBufferBeginInfo begin = VkCommandBufferBeginInfo.calloc(stack)
                        .sType$Default()
                        .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
                VulkanCheck.vkCheck(vkBeginCommandBuffer(cmd, begin), "vkBeginCommandBuffer");
                frameRecording = true;
                inMainRenderPass = false;
                inPtGeomRenderPass = false;
                ptGeometryDirty = false;
                swapchainAcquired = false;
                overlayRenderedThisFrame = false;
                rendered3dThisFrame = false;
            }
        }
        return swapchain.commandBuffer(frameIndex);
    }

    private void ensureMainRenderPass() {
        VkCommandBuffer cmd = currentCmd();
        if (inMainRenderPass)
            return;
        endPtGeomRenderPass();

        VulkanContext.transitionImageLayout(cmd, offscreen.color().image, offscreen.color().format,
                offscreen.color().layout, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1,
                VK_IMAGE_ASPECT_COLOR_BIT);
        offscreen.color().layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, offscreen.depth().image, offscreen.depth().format,
                offscreen.depth().layout, VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1,
                offscreen.depthAspectMask());
        offscreen.depth().layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        try (MemoryStack stack = stackPush()) {
            VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(offscreen.mainRenderPass())
                    .framebuffer(offscreen.mainFramebuffer());
            begin.renderArea().offset().set(0, 0);
            begin.renderArea().extent().set(outputFramebuffer.w(), outputFramebuffer.h());
            vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);
            inMainRenderPass = true;
        }
    }

    private void endMainRenderPass() {
        if (inMainRenderPass) {
            vkCmdEndRenderPass(swapchain.commandBuffer(frameIndex));
            inMainRenderPass = false;
        }
    }

    private void ensurePtGeomRenderPass() {
        VkCommandBuffer cmd = currentCmd();
        if (inPtGeomRenderPass)
            return;
        endMainRenderPass();

        VulkanContext.AllocatedImage irr = offscreen.ptIrradiance();
        VulkanContext.AllocatedImage alb = offscreen.ptAlbedo();
        VulkanContext.AllocatedImage nrm = offscreen.ptNormalWrite();
        VulkanContext.AllocatedImage depth = offscreen.depth();

        transitionColorLayout(cmd, irr, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        transitionColorLayout(cmd, alb, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        transitionColorLayout(cmd, nrm, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        try (MemoryStack stack = stackPush()) {
            VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(offscreen.ptGeomRenderPass())
                    .framebuffer(offscreen.ptGeomWriteFramebuffer());
            begin.renderArea().offset().set(0, 0);
            begin.renderArea().extent().set(outputFramebuffer.w(), outputFramebuffer.h());
            vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);
            inPtGeomRenderPass = true;
        }
    }

    private void endPtGeomRenderPass() {
        if (inPtGeomRenderPass) {
            vkCmdEndRenderPass(swapchain.commandBuffer(frameIndex));
            inPtGeomRenderPass = false;
        }
    }

    private void endActiveRenderPass() {
        endMainRenderPass();
        endPtGeomRenderPass();
    }

    private void clearPtBuffers() {
        VkCommandBuffer cmd = currentCmd();
        endMainRenderPass();
        endPtGeomRenderPass();
        try (MemoryStack stack = stackPush()) {
            VkClearColorValue zero = VkClearColorValue.calloc(stack)
                    .float32(0, 0.0f).float32(1, 0.0f).float32(2, 0.0f).float32(3, 0.0f);
            VkImageSubresourceRange range = VkImageSubresourceRange.calloc(stack)
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1);
            for (VulkanContext.AllocatedImage img : new VulkanContext.AllocatedImage[] {
                    offscreen.ptIrradiance(), offscreen.ptAlbedo(), offscreen.ptNormalWrite()}) {
                transitionColorLayout(cmd, img, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);
                vkCmdClearColorImage(cmd, img.image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, zero, range);
                transitionColorLayout(cmd, img, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            }
        }
    }

    private void finishFrameIfNeeded() {
        if (!frameRecording)
            return;
        endPtGeomRenderPass();
        endMainRenderPass();
        VkCommandBuffer cmd = swapchain.commandBuffer(frameIndex);
        VulkanCheck.vkCheck(vkEndCommandBuffer(cmd), "vkEndCommandBuffer");
        try (MemoryStack stack = stackPush()) {
            VkSubmitInfo submit = VkSubmitInfo.calloc(stack)
                    .sType$Default()
                    .pCommandBuffers(stack.pointers(cmd));
            VulkanCheck.vkCheck(vkQueueSubmit(ctx.graphicsQueue(), submit, swapchain.inFlightFence(frameIndex)),
                    "vkQueueSubmit");
            vkWaitForFences(ctx.device(), stack.longs(swapchain.inFlightFence(frameIndex)), true, Long.MAX_VALUE);
        }
        frameRecording = false;
        swapchainAcquired = false;
        overlayRenderedThisFrame = false;
        rendered3dThisFrame = false;
    }

    private void submitOffscreenAndWait() {
        if (!frameRecording)
            return;
        drawTwodVerts();
        endLines2D();
        endTextNew();
        endMainRenderPass();
        finishFrameIfNeeded();
    }

    // --- Viewport / scissor / projection helpers ---

    private void setNegativeViewport(VkCommandBuffer cmd, Recti topDownRect) {
        try (MemoryStack stack = stackPush()) {
            VkViewport.Buffer viewport = VkViewport.calloc(1, stack)
                    .x((float) topDownRect.x())
                    .y((float) (topDownRect.y() + topDownRect.h()))
                    .width((float) topDownRect.w())
                    .height((float) -topDownRect.h())
                    .minDepth(0.0f)
                    .maxDepth(1.0f);
            vkCmdSetViewport(cmd, 0, viewport);
        }
    }

    private void setLogicalScissor(VkCommandBuffer cmd, Recti logicalRect) {
        if (logicalRect == null) {
            try (MemoryStack stack = stackPush()) {
                VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
                scissor.offset().set(0, 0);
                scissor.extent().set(outputFramebuffer.w(), outputFramebuffer.h());
                vkCmdSetScissor(cmd, 0, scissor);
            }
            return;
        }
        int ox = activeUiOffsetX();
        Recti shifted = ox == 0 ? logicalRect
                : new Recti(logicalRect.x() + ox, logicalRect.y(), logicalRect.w(), logicalRect.h());
        setLogicalScissorRaw(cmd, shifted);
    }

    private void setLogicalScissorRaw(VkCommandBuffer cmd, Recti logicalRect) {
        Recti sc = scaleToTopDownRect(logicalRect, outputRender, outputFramebuffer);
        int x0 = Math.clamp(sc.x(), 0, outputFramebuffer.w());
        int y0 = Math.clamp(sc.y(), 0, outputFramebuffer.h());
        int x1 = Math.clamp(sc.x() + sc.w(), x0, outputFramebuffer.w());
        int y1 = Math.clamp(sc.y() + sc.h(), y0, outputFramebuffer.h());
        try (MemoryStack stack = stackPush()) {
            VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
            scissor.offset().set(x0, y0);
            scissor.extent().set(Math.max(0, x1 - x0), Math.max(0, y1 - y0));
            vkCmdSetScissor(cmd, 0, scissor);
        }
    }

    public boolean isRayTracingSupported() {
        return ctx != null && ctx.supportsRayTracing();
    }

    boolean isPathTracingActive() {
        return isRayTracingSupported() && config.graphics.PathTracing.value();
    }

    boolean isRayTracingActive() {
        return isRayTracingSupported() && config.graphics.RayTracing.value() && !config.graphics.PathTracing.value();
    }

    private int currentLightingMode() {
        return isPathTracingActive() ? 2 : (isRayTracingActive() ? 1 : 0);
    }

    VulkanRayTracing rayTracing() {
        return rayTracing;
    }

    private boolean fsr3Enabled() {
        return config.graphics.Fsr3NativeAA.value() && !suppressJitter;
    }

    private void set3dProjectionAndViewport(VkCommandBuffer cmd) {
        Recti svp = screenViewport();
        Recti vp = scaleToTopDownRect(svp, outputRender, outputFramebuffer);
        setNegativeViewport(cmd, vp);
        setLogicalScissorRaw(cmd, svp);

        RendererCamera camera = RendererCamera.current();
        projmat.setPerspective((float) Math.toRadians(camera.fov_y_deg()), camera.aspect(), camera.nearClip(),
                camera.farClip(), true);
        if (fsr3Enabled())
            VulkanUniforms.applyPerspectiveJitter(projmat, jitterPxX, jitterPxY, vp.w(), vp.h());
    }

    private void set3dModelView() {
        RendererCamera camera = RendererCamera.current();
        Vec3f campos = camera.vCameraPos();
        float yaw = (float) (2.0 * Math.PI * camera.viewYaw() / 2048.0);
        float pitch = (float) (2.0 * Math.PI * -camera.viewPitch() / 2048.0);
        viewmat.setLookAtLH(campos.x(), campos.y(), campos.z(),
                campos.x() - (float) Math.cos(yaw), campos.y() - (float) Math.sin(yaw),
                campos.z() - (float) Math.tan(pitch),
                0.0f, 0.0f, 1.0f);
    }

    private void setOrthoProjection(VkCommandBuffer cmd, boolean gameviewport) {
        setOrthoProjection(cmd, gameviewport, true);
    }

    private void setOrthoProjection(VkCommandBuffer cmd, boolean gameviewport, boolean allowJitter) {
        if (!gameviewport) {
            int ox = activeUiOffsetX();
            Recti full = new Recti(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
            setNegativeViewport(cmd, full);
            setLogicalScissor(cmd, clipRect);
            projmat.setOrtho(-ox, outputRender.w() - ox, outputRender.h(), 0, -1, 1, true);
        } else {
            Recti svp = screenViewport();
            Recti vp = scaleToTopDownRect(svp, outputRender, outputFramebuffer);
            setNegativeViewport(cmd, vp);
            setLogicalScissorRaw(cmd, svp);
            projmat.setOrtho(pViewport.x(), pViewport.x() + pViewport.w() - 1, pViewport.y() + pViewport.h() - 1,
                    pViewport.y(), 1, -1, true);
            if (allowJitter && fsr3Enabled())
                VulkanUniforms.applyOrthoJitter(projmat, jitterPxX, jitterPxY, vp.w(), vp.h());
        }
        viewmat.identity();
    }

    // --- 3D & FSR 3 Native AA ---

    @Override
    protected boolean isFrameRecording() {
        return frameRecording;
    }

    @Override
    public void beginScene3D() {
        if (ctx != null && config.graphics.WidescreenMode.value() != prevWidescreenMode)
            reinitialize(false);
        syncViewport();
        // Prepare world texture arrays before opening the 3D render pass / command buffer so any
        // uncached jscyl upscaling can safely display the MM7 progress bar outside a frame.
        if (!frameRecording) {
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR && pOutdoor != null) {
                if (!terrainBuilt && pOutdoor.pTerrain != null)
                    buildTerrain();
                if (!outbuildBuilt && pOutdoor.pBModels != null)
                    buildOutbuildTextures();
            } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR && pIndoor != null) {
                if (!bspBuilt && pIndoor.faces != null)
                    buildBspTextures();
            }
        }
        int uiOffsetX = activeUiOffsetX();
        if (uiOffsetX != prevUiOffsetX) {
            hasPrevViewProj = false;
            ptHasPrevViewProj = false;
            offscreen.resetHistory();
            offscreen.resetPtHistory();
            prevUiOffsetX = uiOffsetX;
        }
        ensureMainRenderPass();

        if ((config.graphics.RayTracing.value() || config.graphics.PathTracing.value())
                && !isRayTracingSupported() && !warnedUnsupportedRt) {
            mmWarning("Ray/path tracing enabled in config, but this GPU/driver does not support VK_KHR_ray_query; "
                    + "falling back to rasterization.");
            warnedUnsupportedRt = true;
        }
        int mode = currentLightingMode();
        boolean ptDenoise = config.graphics.PathTracingDenoise.value();
        if (mode != prevLightingMode || ptDenoise != prevPtDenoise) {
            offscreen.resetHistory();
            offscreen.resetPtHistory();
            ptHasPrevViewProj = false;
            prevLightingMode = mode;
            prevPtDenoise = ptDenoise;
        }

        if (!suppressJitter && config.graphics.Fsr3NativeAA.value()) {
            jitterPxX = VulkanUniforms.jitterOffsetX(jitterFrameIndex);
            jitterPxY = VulkanUniforms.jitterOffsetY(jitterFrameIndex);
        } else {
            jitterPxX = 0.0f;
            jitterPxY = 0.0f;
        }

        // Capture unjittered view-proj for temporal reprojection.
        RendererCamera camera = RendererCamera.current();
        if (uCurrentlyLoadedLevelType != prevLevelType
                || camera.vCameraPos().minus(prevCameraPos).length() > 512.0f) {
            hasPrevViewProj = false;
            ptHasPrevViewProj = false;
            offscreen.resetHistory();
            offscreen.resetPtHistory();
        }
        prevLevelType = uCurrentlyLoadedLevelType;
        prevCameraPos = camera.vCameraPos();

        Matrix4f unjitteredProj = new Matrix4f().setPerspective((float) Math.toRadians(camera.fov_y_deg()),
                camera.aspect(), camera.nearClip(), camera.farClip(), true);
        set3dModelView();
        unjitteredViewProj.set(unjitteredProj).mul(viewmat);

        clipRect = null;
        ptGeometryDirty = false;
        if (mode == 2)
            clearPtBuffers();
        clearOffscreenColorAndDepth(0.0f, 0.0f, 0.0f, 0.0f);

        uNumBillboardsToDrawD3D = 0;
        setFogParameters();
        gamma = 0.6f + 0.1f * config.graphics.Gamma.value();
        rendered3dThisFrame = !suppressJitter;
    }

    private void clearOffscreenColorAndDepth(float r, float g, float b, float a) {
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        try (MemoryStack stack = stackPush()) {
            org.lwjgl.vulkan.VkClearAttachment.Buffer clears = org.lwjgl.vulkan.VkClearAttachment.calloc(2, stack);
            clears.get(0).aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).colorAttachment(0);
            clears.get(0).clearValue().color().float32(0, r).float32(1, g).float32(2, b).float32(3, a);
            clears.get(1).aspectMask(VK_IMAGE_ASPECT_DEPTH_BIT);
            clears.get(1).clearValue().depthStencil().depth(1.0f).stencil(0);

            VkClearRect.Buffer rect = VkClearRect.calloc(1, stack);
            rect.rect().offset().set(0, 0);
            rect.rect().extent().set(outputFramebuffer.w(), outputFramebuffer.h());
            rect.baseArrayLayer(0).layerCount(1);

            vkCmdClearAttachments(cmd, clears, rect);
        }
    }

    private void resolvePathTracingToColor() {
        if (!ptGeometryDirty)
            return;
        ptGeometryDirty = false;
        endPtGeomRenderPass();
        endMainRenderPass();

        VkCommandBuffer cmd = swapchain.commandBuffer(frameIndex);
        VulkanDynamicArena arena = arenas[frameIndex];
        int fbW = outputFramebuffer.w();
        int fbH = outputFramebuffer.h();
        Recti vp = scaleToTopDownRect(screenViewport(), outputRender, outputFramebuffer);
        if (vp.w() <= 0 || vp.h() <= 0)
            return;

        float vpMinU = (float) vp.x() / fbW;
        float vpMinV = (float) vp.y() / fbH;
        float vpSizeU = (float) vp.w() / fbW;
        float vpSizeV = (float) vp.h() / fbH;
        float invFbW = 1.0f / fbW;
        float invFbH = 1.0f / fbH;

        VulkanContext.AllocatedImage currIrr = offscreen.ptIrradiance();
        VulkanContext.AllocatedImage currAlb = offscreen.ptAlbedo();
        VulkanContext.AllocatedImage currNormal = offscreen.ptNormalWrite();
        VulkanContext.AllocatedImage depth = offscreen.depth();
        VulkanContext.AllocatedImage color = offscreen.color();

        transitionColorLayout(cmd, currIrr, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        transitionColorLayout(cmd, currAlb, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        transitionColorLayout(cmd, currNormal, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;

        VulkanContext.AllocatedImage compositeIrr = currIrr;

        if (config.graphics.PathTracingDenoise.value()) {
            Matrix4f currToPrev = new Matrix4f();
            if (ptHasPrevViewProj)
                VulkanUniforms.computeCurrToPrev(unjitteredViewProj, ptPrevViewProj, currToPrev);

            VulkanContext.AllocatedImage histIrrRead = offscreen.ptHistIrradianceRead();
            VulkanContext.AllocatedImage histIrrWrite = offscreen.ptHistIrradianceWrite();
            VulkanContext.AllocatedImage histMomRead = offscreen.ptHistMomentsRead();
            VulkanContext.AllocatedImage histMomWrite = offscreen.ptHistMomentsWrite();
            VulkanContext.AllocatedImage prevNormal = offscreen.ptNormalRead();
            VulkanContext.AllocatedImage denoiseA = offscreen.ptDenoiseA();
            VulkanContext.AllocatedImage denoiseB = offscreen.ptDenoiseB();

            transitionColorLayout(cmd, histIrrWrite, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            transitionColorLayout(cmd, histMomWrite, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

            // Pass 1: SVGF temporal accumulation + depth/normal disocclusion + moments.
            try (MemoryStack stack = stackPush()) {
                VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.TAA_UBO_SIZE);
                VulkanUniforms.writeTaaUbo(ubo.bytes(), (int) ubo.offset(), currToPrev,
                        vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH,
                        jitterPxX * invFbW, jitterPxY * invFbH,
                        !suppressJitter && offscreen.isPtHistoryValid() && ptHasPrevViewProj, 0.06f);

                long set = arena.allocateDescriptorSet(pipelines.svgfTemporal.descriptorSetLayout());
                updateUbo6Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TAA_UBO_SIZE,
                        currIrr.view, ctx.nearestClampSampler(),
                        currNormal.view, ctx.nearestClampSampler(),
                        offscreen.depthSampleView(), ctx.nearestClampSampler(),
                        histIrrRead.view, ctx.linearClampSampler(),
                        histMomRead.view, ctx.nearestClampSampler(),
                        prevNormal.view, ctx.nearestClampSampler());

                beginRenderPass(stack, cmd, offscreen.svgfTemporalRenderPass(),
                        offscreen.svgfTemporalWriteFramebuffer(), 0, 0, fbW, fbH, fbW, fbH);
                vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.svgfTemporal.pipeline());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.svgfTemporal.pipelineLayout(),
                        0, stack.longs(set), null);
                vkCmdDraw(cmd, 3, 1, 0, 0);
                vkCmdEndRenderPass(cmd);
            }

            transitionColorLayout(cmd, histIrrWrite, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
            transitionColorLayout(cmd, histMomWrite, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);

            // Passes 2-5: 4-iteration A-Trous wavelet filter (step sizes 1, 2, 4, 8 -> 33x33 footprint).
            int[] steps = {1, 2, 4, 8};
            VulkanContext.AllocatedImage src = histIrrWrite;
            for (int i = 0; i < steps.length; i++) {
                boolean toA = (i % 2 == 0);
                VulkanContext.AllocatedImage dst = toA ? denoiseA : denoiseB;
                long dstFb = toA ? offscreen.svgfAtrousFramebufferA() : offscreen.svgfAtrousFramebufferB();
                transitionColorLayout(cmd, dst, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

                try (MemoryStack stack = stackPush()) {
                    VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.SVGF_ATROUS_UBO_SIZE);
                    VulkanUniforms.writeSvgfAtrousUbo(ubo.bytes(), (int) ubo.offset(),
                            vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH, steps[i], 4.0f);

                    long set = arena.allocateDescriptorSet(pipelines.svgfAtrous.descriptorSetLayout());
                    updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.SVGF_ATROUS_UBO_SIZE,
                            src.view, ctx.nearestClampSampler(),
                            currNormal.view, ctx.nearestClampSampler(),
                            offscreen.depthSampleView(), ctx.nearestClampSampler());

                    beginRenderPass(stack, cmd, offscreen.svgfAtrousRenderPass(),
                            dstFb, vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
                    vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.svgfAtrous.pipeline());
                    vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                            pipelines.svgfAtrous.pipelineLayout(), 0, stack.longs(set), null);
                    vkCmdDraw(cmd, 3, 1, 0, 0);
                    vkCmdEndRenderPass(cmd);
                }

                transitionColorLayout(cmd, dst, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
                src = dst;
            }
            compositeIrr = src;

            if (!suppressJitter) {
                ptPrevViewProj.set(unjitteredViewProj);
                ptHasPrevViewProj = true;
                offscreen.markPtHistoryValidAndSwap();
            }
        }

        // Composite denoised HDR irradiance * crisp albedo -> offscreen color (preserving sky).
        transitionColorLayout(cmd, color, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        Colorf fogColor = (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) ? fog.color : new Colorf();
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE);
            VulkanUniforms.writeSvgfCompositeUbo(ubo.bytes(), (int) ubo.offset(), fogColor, gamma);

            long set = arena.allocateDescriptorSet(pipelines.svgfComposite.descriptorSetLayout());
            updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE,
                    compositeIrr.view, ctx.nearestClampSampler(),
                    currAlb.view, ctx.nearestClampSampler(),
                    currIrr.view, ctx.nearestClampSampler());

            beginPostPass(stack, cmd, offscreen.colorPostFramebuffer(), vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.svgfComposite.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.svgfComposite.pipelineLayout(),
                    0, stack.longs(set), null);
            vkCmdDraw(cmd, 3, 1, 0, 0);
            vkCmdEndRenderPass(cmd);
        }

        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;
    }

    private static void transitionColorLayout(VkCommandBuffer cmd, VulkanContext.AllocatedImage img, int newLayout) {
        VulkanContext.transitionImageLayout(cmd, img.image, img.format, img.layout, newLayout,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        img.layout = newLayout;
    }

    private void runFsr3NativeAA() {
        if (!rendered3dThisFrame || !config.graphics.Fsr3NativeAA.value())
            return;
        rendered3dThisFrame = false;

        endMainRenderPass();
        VkCommandBuffer cmd = swapchain.commandBuffer(frameIndex);
        VulkanDynamicArena arena = arenas[frameIndex];

        int fbW = outputFramebuffer.w();
        int fbH = outputFramebuffer.h();
        Recti vp = scaleToTopDownRect(screenViewport(), outputRender, outputFramebuffer);
        if (vp.w() <= 0 || vp.h() <= 0)
            return;

        float vpMinU = (float) vp.x() / fbW;
        float vpMinV = (float) vp.y() / fbH;
        float vpSizeU = (float) vp.w() / fbW;
        float vpSizeV = (float) vp.h() / fbH;
        float invFbW = 1.0f / fbW;
        float invFbH = 1.0f / fbH;

        Matrix4f currToPrev = new Matrix4f();
        if (hasPrevViewProj)
            VulkanUniforms.computeCurrToPrev(unjitteredViewProj, prevViewProj, currToPrev);

        VulkanContext.AllocatedImage color = offscreen.color();
        VulkanContext.AllocatedImage depth = offscreen.depth();
        VulkanContext.AllocatedImage histRead = offscreen.historyRead();
        VulkanContext.AllocatedImage histWrite = offscreen.historyWrite();

        // Transition inputs for TAA resolve.
        VulkanContext.transitionImageLayout(cmd, color.image, color.format, color.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        color.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        VulkanContext.transitionImageLayout(cmd, histWrite.image, histWrite.format, histWrite.layout,
                VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        histWrite.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        // Pass 1: FSR 3 Native AA Temporal Accumulation -> histWrite.
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.TAA_UBO_SIZE);
            VulkanUniforms.writeTaaUbo(ubo.bytes(), (int) ubo.offset(), currToPrev,
                    vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH,
                    jitterPxX * invFbW, jitterPxY * invFbH,
                    offscreen.isHistoryValid() && hasPrevViewProj, 0.1f);

            long set = arena.allocateDescriptorSet(pipelines.fsrTaa.descriptorSetLayout());
            updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TAA_UBO_SIZE,
                    color.view, ctx.linearClampSampler(),
                    offscreen.depthSampleView(), ctx.nearestClampSampler(),
                    histRead.view, ctx.linearClampSampler());

            beginPostPass(stack, cmd, offscreen.historyWriteFramebuffer(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.fsrTaa.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.fsrTaa.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdDraw(cmd, 3, 1, 0, 0);
            vkCmdEndRenderPass(cmd);
        }

        // Pass 2: AMD FidelityFX RCAS Sharpening (histWrite -> color).
        VulkanContext.transitionImageLayout(cmd, histWrite.image, histWrite.format, histWrite.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        histWrite.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        VulkanContext.transitionImageLayout(cmd, color.image, color.format, color.layout,
                VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        color.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.RCAS_UBO_SIZE);
            VulkanUniforms.writeRcasUbo(ubo.bytes(), (int) ubo.offset(),
                    config.graphics.Fsr3Sharpness.value(), invFbW, invFbH);

            long set = arena.allocateDescriptorSet(pipelines.fsrRcas.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.RCAS_UBO_SIZE,
                    histWrite.view, ctx.linearClampSampler());

            beginPostPass(stack, cmd, offscreen.colorPostFramebuffer(), vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.fsrRcas.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.fsrRcas.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdDraw(cmd, 3, 1, 0, 0);
            vkCmdEndRenderPass(cmd);
        }

        // Restore depth back to attachment layout for subsequent frames.
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        prevViewProj.set(unjitteredViewProj);
        hasPrevViewProj = true;
        offscreen.markHistoryValidAndSwap();
        jitterFrameIndex = (jitterFrameIndex + 1) % VulkanUniforms.HALTON_SEQUENCE_LENGTH;
    }

    private void beginPostPass(MemoryStack stack, VkCommandBuffer cmd, long fb, int fbW, int fbH) {
        beginPostPass(stack, cmd, fb, 0, 0, fbW, fbH, fbW, fbH);
    }

    private void beginPostPass(MemoryStack stack, VkCommandBuffer cmd, long fb, int scX, int scY, int scW, int scH,
            int fbW, int fbH) {
        beginRenderPass(stack, cmd, offscreen.postRenderPass(), fb, scX, scY, scW, scH, fbW, fbH);
    }

    private void beginRenderPass(MemoryStack stack, VkCommandBuffer cmd, long renderPass, long fb,
            int scX, int scY, int scW, int scH, int fbW, int fbH) {
        VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                .sType$Default()
                .renderPass(renderPass)
                .framebuffer(fb);
        begin.renderArea().offset().set(0, 0);
        begin.renderArea().extent().set(fbW, fbH);
        vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);

        VkViewport.Buffer viewport = VkViewport.calloc(1, stack)
                .x(0.0f).y(0.0f).width((float) fbW).height((float) fbH)
                .minDepth(0.0f).maxDepth(1.0f);
        vkCmdSetViewport(cmd, 0, viewport);

        VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
        scissor.offset().set(scX, scY);
        scissor.extent().set(scW, scH);
        vkCmdSetScissor(cmd, 0, scissor);
    }

    @Override
    public void beginScene2D() {
        if (ctx != null && config.graphics.WidescreenMode.value() != prevWidescreenMode)
            reinitialize(false);
        resolvePathTracingToColor();
        runFsr3NativeAA();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);
    }

    @Override
    public void clearTarget() {
        clearOffscreenColorAndDepth(0.0f, 0.0f, 0.0f, 0.0f);
    }

    // --- Presentation & Overlays ---

    @Override
    public void flushAndScale() {
        resolvePathTracingToColor();
        runFsr3NativeAA();
        drawTwodVerts();
        endLines2D();
        endTextNew();
        endMainRenderPass();

        VkCommandBuffer cmd = currentCmd();
        acquireSwapchainImage();
        if (!swapchainAcquired)
            return;

        int sw = swapchain.width();
        int sh = swapchain.height();
        long dstImage = swapchain.image(acquiredImageIndex);
        VulkanContext.AllocatedImage src = offscreen.color();

        VulkanContext.transitionImageLayout(cmd, src.image, src.format, src.layout,
                VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        src.layout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, dstImage, swapchain.format(),
                swapchain.imageLayout(acquiredImageIndex), VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        swapchain.setImageLayout(acquiredImageIndex, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);

        try (MemoryStack stack = stackPush()) {
            Recti rect = presentRect(new Sizei(sw, sh), outputRender);
            if (rect.x() != 0 || rect.y() != 0 || rect.w() != sw || rect.h() != sh) {
                VkClearColorValue black = VkClearColorValue.calloc(stack)
                        .float32(0, 0.0f).float32(1, 0.0f).float32(2, 0.0f).float32(3, 1.0f);
                VkImageSubresourceRange range = VkImageSubresourceRange.calloc(stack)
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1)
                        .baseArrayLayer(0).layerCount(1);
                vkCmdClearColorImage(cmd, dstImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, black, range);

                // Synchronize the transfer-write clear before the transfer-write blit (WAW hazard,
                // notably visible on AMD GPUs where clear and blit otherwise overlap).
                VkImageMemoryBarrier.Buffer wawBarrier = VkImageMemoryBarrier.calloc(1, stack)
                        .sType$Default()
                        .oldLayout(VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                        .newLayout(VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                        .srcQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                        .dstQueueFamilyIndex(VK_QUEUE_FAMILY_IGNORED)
                        .image(dstImage)
                        .srcAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT)
                        .dstAccessMask(VK_ACCESS_TRANSFER_WRITE_BIT);
                wawBarrier.subresourceRange()
                        .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT)
                        .baseMipLevel(0)
                        .levelCount(1)
                        .baseArrayLayer(0)
                        .layerCount(1);
                vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
                        0, null, null, wawBarrier);
            }

            VkImageBlit.Buffer blit = VkImageBlit.calloc(1, stack);
            blit.srcSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).mipLevel(0).baseArrayLayer(0).layerCount(1);
            blit.srcOffsets(0).set(0, 0, 0);
            blit.srcOffsets(1).set(outputFramebuffer.w(), outputFramebuffer.h(), 1);
            blit.dstSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).mipLevel(0).baseArrayLayer(0).layerCount(1);
            blit.dstOffsets(0).set(rect.x(), rect.y(), 0);
            blit.dstOffsets(1).set(rect.x() + rect.w(), rect.y() + rect.h(), 1);

            int filter = config.graphics.RenderFilter.value() == 1 ? VK_FILTER_LINEAR : VK_FILTER_NEAREST;
            vkCmdBlitImage(cmd, src.image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    dstImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, blit, filter);
        }

        VulkanContext.transitionImageLayout(cmd, dstImage, swapchain.format(),
                VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        swapchain.setImageLayout(acquiredImageIndex, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
    }

    private void acquireSwapchainImage() {
        try (MemoryStack stack = stackPush()) {
            IntBuffer pIndex = stack.mallocInt(1);
            int res = vkAcquireNextImageKHR(ctx.device(), swapchain.handle(), Long.MAX_VALUE,
                    swapchain.imageAvailableSemaphore(frameIndex), VK_NULL_HANDLE, pIndex);
            if (res == VK_ERROR_OUT_OF_DATE_KHR) {
                recreateSwapchainFromWindow();
                return;
            }
            if (res != VK_SUCCESS && res != VK_SUBOPTIMAL_KHR)
                VulkanCheck.vkCheck(res, "vkAcquireNextImageKHR");
            acquiredImageIndex = pIndex.get(0);
            swapchainAcquired = true;
        }
    }

    private void recreateSwapchainFromWindow() {
        Sizei win = window.size();
        if (win.w() > 0 && win.h() > 0)
            swapchain.recreate(win.w(), win.h(), config.graphics.VSync.value());
    }

    @Override
    public void beginOverlays() {
        if (imgui != null)
            imgui.newFrame(swapchain.width(), swapchain.height());
    }

    @Override
    public void endOverlays() {
        if (imgui == null)
            return;
        ImGui.render();
        window.setTextInputEnabled(ImGui.getIO().getWantTextInput());
        if (swapchainAcquired) {
            imgui.render(currentCmd(), swapchain, acquiredImageIndex, arenas[frameIndex], ImGui.getDrawData());
            overlayRenderedThisFrame = true;
        }
    }

    @Override
    public void swapBuffers() {
        if (!frameRecording)
            return;

        VkCommandBuffer cmd = swapchain.commandBuffer(frameIndex);
        if (swapchainAcquired) {
            if (!overlayRenderedThisFrame) {
                long dstImage = swapchain.image(acquiredImageIndex);
                VulkanContext.transitionImageLayout(cmd, dstImage, swapchain.format(),
                        swapchain.imageLayout(acquiredImageIndex), VulkanContext.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR,
                        0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
                swapchain.setImageLayout(acquiredImageIndex, VulkanContext.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
            }

            VulkanCheck.vkCheck(vkEndCommandBuffer(cmd), "vkEndCommandBuffer");
            try (MemoryStack stack = stackPush()) {
                VkSubmitInfo submit = VkSubmitInfo.calloc(stack)
                        .sType$Default()
                        .waitSemaphoreCount(1)
                        .pWaitSemaphores(stack.longs(swapchain.imageAvailableSemaphore(frameIndex)))
                        .pWaitDstStageMask(stack.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                                | VK_PIPELINE_STAGE_TRANSFER_BIT))
                        .pCommandBuffers(stack.pointers(cmd))
                        .pSignalSemaphores(stack.longs(swapchain.renderFinishedSemaphore(acquiredImageIndex)));
                VulkanCheck.vkCheck(
                        vkQueueSubmit(ctx.graphicsQueue(), submit, swapchain.inFlightFence(frameIndex)),
                        "vkQueueSubmit");

                VkPresentInfoKHR present = VkPresentInfoKHR.calloc(stack)
                        .sType$Default()
                        .pWaitSemaphores(stack.longs(swapchain.renderFinishedSemaphore(acquiredImageIndex)))
                        .swapchainCount(1)
                        .pSwapchains(stack.longs(swapchain.handle()))
                        .pImageIndices(stack.ints(acquiredImageIndex));
                int res = vkQueuePresentKHR(ctx.presentQueue(), present);
                if (res == VK_ERROR_OUT_OF_DATE_KHR || res == VK_SUBOPTIMAL_KHR) {
                    recreateSwapchainFromWindow();
                } else {
                    VulkanCheck.vkCheck(res, "vkQueuePresentKHR");
                }
            }
        } else {
            finishFrameIfNeeded();
        }

        frameRecording = false;
        swapchainAcquired = false;
        overlayRenderedThisFrame = false;
        frameNumber++;
        frameIndex = (frameIndex + 1) % VulkanSwapchain.MAX_FRAMES_IN_FLIGHT;

        if (config.graphics.FPSLimit.value() > 0)
            frameLimiter.tick(config.graphics.FPSLimit.value());
    }

    @Override
    public void present() {
        flushAndScale();
        swapBuffers();
    }

    // --- Screenshots ---

    private RgbaImage readOffscreenTopDown() {
        resolvePathTracingToColor();
        submitOffscreenAndWait();
        VulkanContext.AllocatedImage src = offscreen.color();
        int w = src.width;
        int h = src.height;
        long bytes = (long) w * h * Integer.BYTES;
        VulkanContext.AllocatedBuffer staging = ctx.createBuffer(bytes, VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        try {
            VkCommandBuffer cmd = ctx.beginSingleTimeCommands();
            VulkanContext.transitionImageLayout(cmd, src.image, src.format, src.layout,
                    VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
            try (MemoryStack stack = stackPush()) {
                VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack);
                region.imageSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).mipLevel(0).baseArrayLayer(0)
                        .layerCount(1);
                region.imageOffset().set(0, 0, 0);
                region.imageExtent().set(w, h, 1);
                vkCmdCopyImageToBuffer(cmd, src.image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, staging.buffer, region);
            }
            VulkanContext.transitionImageLayout(cmd, src.image, src.format, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
            src.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;
            ctx.endSingleTimeCommands(cmd);

            RgbaImage img = RgbaImage.uninitialized(w, h);
            ByteBuffer mapped = MemoryUtil.memByteBuffer(staging.mappedAddress, (int) bytes);
            mapped.asIntBuffer().get(img.pixels());
            return img;
        } finally {
            ctx.destroyBuffer(staging);
        }
    }

    @Override
    public RgbaImage readScreenPixels() {
        return ImageFunctions.flipVertically(readOffscreenTopDown());
    }

    @Override
    public RgbaImage makeFullScreenshot() {
        return readOffscreenTopDown();
    }

    @Override
    public RgbaImage makeViewportScreenshot(int width, int height) {
        suppressJitter = true;
        try {
            setCameraToParty();
            beginScene3D();
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                pIndoor.draw();
            } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                pOutdoor.draw();
            }
            drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene();

            RgbaImage full = readOffscreenTopDown();
            Recti vp = scaleToTopDownRect(screenViewport(), outputRender, outputFramebuffer);
            float intervalX = (float) vp.w() / width;
            float intervalY = (float) vp.h() / height;
            RgbaImage result = RgbaImage.solid(new Color(), width, height);
            if (uCurrentlyLoadedLevelType != LevelType.LEVEL_NULL) {
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int sx = Math.clamp((int) (x * intervalX + vp.x()), 0, full.width() - 1);
                        int sy = Math.clamp((int) (y * intervalY + vp.y()), 0, full.height() - 1);
                        result.set(x, y, full.get(sx, sy));
                    }
                }
            }
            return result;
        } finally {
            suppressJitter = false;
        }
    }

    // --- Textures ---

    @Override
    public TextureRenderId createTexture(RgbaImage image) {
        assert image != null && !image.isEmpty();
        VulkanContext.AllocatedImage img = ctx.createTexture2D(image);
        long id = nextTextureId++;
        textures.put(id, img);
        return new TextureRenderId(id);
    }

    @Override
    public void deleteTexture(TextureRenderId id) {
        if (!id.isValid())
            return;
        onTextureDeleted(id);
        VulkanContext.AllocatedImage img = textures.remove(id.value());
        if (img != null)
            deferredDeletes.addLast(new DeferredDelete(frameNumber, img));
    }

    private void flushDeferredDeletes(boolean all) {
        while (!deferredDeletes.isEmpty()) {
            DeferredDelete head = deferredDeletes.peekFirst();
            if (!all && frameNumber - head.frameNumber < VulkanSwapchain.MAX_FRAMES_IN_FLIGHT)
                break;
            ctx.destroyImage(deferredDeletes.removeFirst().image);
        }
    }

    private VulkanContext.AllocatedImage lookupTexture(long id) {
        VulkanContext.AllocatedImage img = textures.get(id);
        return img != null ? img : ctx.dummyWhite2D();
    }

    private VulkanContext.AllocatedImage ensurePaletteTexture() {
        if (paletteTexture != null)
            return paletteTexture;
        int[] palettes = new int[PALETTE_COUNT * 256];
        for (int paletteId = 0; paletteId < PALETTE_COUNT; paletteId++) {
            Color[] colors = engine.resources().palette(paletteId).colors;
            for (int i = 0; i < 256; i++)
                palettes[paletteId * 256 + i] = colors[i].c32();
        }
        RgbaImage img = RgbaImage.copy(palettes, 256, PALETTE_COUNT);
        paletteTexture = ctx.createTexture2D(img);
        return paletteTexture;
    }

    // --- Descriptor write helpers ---

    private void updateUboOnly(MemoryStack stack, long set, long buffer, long offset, long range) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack)
                .sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        vkUpdateDescriptorSets(ctx.device(), write, null);
    }

    private void updateUbo1Sampler(MemoryStack stack, long set, long buffer, long offset, long range,
            long imageView, long sampler) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkDescriptorImageInfo.Buffer imgInfo = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(imageView).sampler(sampler);
        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(2, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(imgInfo);
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private void updateUbo2Samplers(MemoryStack stack, long set, long buffer, long offset, long range,
            long view1, long sampler1, long view2, long sampler2) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkDescriptorImageInfo.Buffer img1 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view1).sampler(sampler1);
        VkDescriptorImageInfo.Buffer img2 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view2).sampler(sampler2);
        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(3, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img1);
        writes.get(2).sType$Default().dstSet(set).dstBinding(2).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img2);
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private void updateUbo1SamplerRt(MemoryStack stack, long set, long buffer, long offset, long range,
            long imageView, long sampler, VulkanRayTracing.SceneHandle scene) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkDescriptorImageInfo.Buffer imgInfo = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(imageView).sampler(sampler);
        VkWriteDescriptorSetAccelerationStructureKHR asInfo = VkWriteDescriptorSetAccelerationStructureKHR.calloc(stack)
                .sType$Default()
                .pAccelerationStructures(stack.longs(scene.tlasHandle()));
        VkDescriptorBufferInfo.Buffer triInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(scene.triBuffer()).offset(0).range(scene.triBufferSize());

        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(4, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(imgInfo);
        writes.get(2).sType$Default().dstSet(set).dstBinding(2).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR).pNext(asInfo.address());
        writes.get(3).sType$Default().dstSet(set).dstBinding(3).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).pBufferInfo(triInfo);
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private void updateUbo2SamplersRt(MemoryStack stack, long set, long buffer, long offset, long range,
            long view1, long sampler1, long view2, long sampler2, VulkanRayTracing.SceneHandle scene) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkDescriptorImageInfo.Buffer img1 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view1).sampler(sampler1);
        VkDescriptorImageInfo.Buffer img2 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view2).sampler(sampler2);
        VkWriteDescriptorSetAccelerationStructureKHR asInfo = VkWriteDescriptorSetAccelerationStructureKHR.calloc(stack)
                .sType$Default()
                .pAccelerationStructures(stack.longs(scene.tlasHandle()));
        VkDescriptorBufferInfo.Buffer triInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(scene.triBuffer()).offset(0).range(scene.triBufferSize());

        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(5, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img1);
        writes.get(2).sType$Default().dstSet(set).dstBinding(2).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img2);
        writes.get(3).sType$Default().dstSet(set).dstBinding(3).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR).pNext(asInfo.address());
        writes.get(4).sType$Default().dstSet(set).dstBinding(4).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).pBufferInfo(triInfo);
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private void updateUbo6Samplers(MemoryStack stack, long set, long buffer, long offset, long range,
            long view1, long sampler1, long view2, long sampler2, long view3, long sampler3,
            long view4, long sampler4, long view5, long sampler5, long view6, long sampler6) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        long[] views = {view1, view2, view3, view4, view5, view6};
        long[] samplers = {sampler1, sampler2, sampler3, sampler4, sampler5, sampler6};
        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(7, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        for (int i = 0; i < 6; i++) {
            VkDescriptorImageInfo.Buffer img = VkDescriptorImageInfo.calloc(1, stack)
                    .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
                    .imageView(views[i]).sampler(samplers[i]);
            writes.get(i + 1).sType$Default().dstSet(set).dstBinding(i + 1).descriptorCount(1)
                    .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img);
        }
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private void updateUbo3Samplers(MemoryStack stack, long set, long buffer, long offset, long range,
            long view1, long sampler1, long view2, long sampler2, long view3, long sampler3) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkDescriptorImageInfo.Buffer img1 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view1).sampler(sampler1);
        VkDescriptorImageInfo.Buffer img2 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view2).sampler(sampler2);
        VkDescriptorImageInfo.Buffer img3 = VkDescriptorImageInfo.calloc(1, stack)
                .imageLayout(VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL).imageView(view3).sampler(sampler3);
        VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(4, stack);
        writes.get(0).sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        writes.get(1).sType$Default().dstSet(set).dstBinding(1).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img1);
        writes.get(2).sType$Default().dstSet(set).dstBinding(2).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img2);
        writes.get(3).sType$Default().dstSet(set).dstBinding(3).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).pImageInfo(img3);
        vkUpdateDescriptorSets(ctx.device(), writes, null);
    }

    private VulkanDynamicArena.Allocation uploadVertices(List<? extends OpenGLVertexBuffer.Vertex> vertices,
            int floatsPerVertex) {
        int byteSize = vertices.size() * floatsPerVertex * Float.BYTES;
        VulkanDynamicArena.Allocation alloc = arenas[frameIndex].allocateVertices(byteSize);
        writeVerticesToBuffer(alloc.bytes(), (int) alloc.offset(), vertices, floatsPerVertex);
        return alloc;
    }

    static void writeVerticesToBuffer(ByteBuffer target, int offset,
            List<? extends OpenGLVertexBuffer.Vertex> vertices, int floatsPerVertex) {
        int byteSize = vertices.size() * floatsPerVertex * Float.BYTES;
        ByteBuffer slice = target.duplicate().order(ByteOrder.nativeOrder());
        slice.position(offset).limit(offset + byteSize);
        FloatBuffer fb = slice.asFloatBuffer();
        for (OpenGLVertexBuffer.Vertex v : vertices)
            v.write(fb);
    }

    // --- 2D / Clip / Lines / Text ---

    @Override
    public void setUIClipRect(Recti rect) {
        clipRect = rect;
        if (inMainRenderPass)
            setLogicalScissor(swapchain.commandBuffer(frameIndex), rect);
    }

    @Override
    public void resetUIClipRect() {
        setUIClipRect(null);
    }

    @Override
    public void beginLines2D() {
        drawTwodVerts();
        lineVertices.clear();
    }

    @Override
    public void endLines2D() {
        if (lineVertices.isEmpty())
            return;
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(lineVertices, 6);
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.MATRIX_UBO_SIZE);
            VulkanUniforms.writeMatrixUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat);

            long set = arenas[frameIndex].allocateDescriptorSet(pipelines.lines.descriptorSetLayout());
            updateUboOnly(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.MATRIX_UBO_SIZE);

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.lines.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.lines.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, lineVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        lineVertices.clear();
    }

    @Override
    public void rasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {
        lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(a.x(), a.y()), acolor.toColorf()));
        lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(b.x(), b.y()), bcolor.toColorf()));
    }

    @Override
    public void screenFade(Color color, float t) {
        Colorf base = color.toColorf();
        Colorf cf = new Colorf(base.r(), base.g(), base.b(), Math.clamp(t, 0.0f, 1.0f));
        float drawx = pViewport.x();
        float drawy = pViewport.y();
        float drawz = pViewport.x() + pViewport.w() - 1;
        float draww = pViewport.y() + pViewport.h() - 1;
        long texid = solidFillTexture().renderId().value();
        Vec2f uv = new Vec2f(0.5f, 0.5f);
        addTwodVertex(drawx, drawy, uv.x(), uv.y(), cf, texid, 0);
        addTwodVertex(drawz, drawy, uv.x(), uv.y(), cf, texid, 0);
        addTwodVertex(drawz, draww, uv.x(), uv.y(), cf, texid, 0);
        addTwodVertex(drawx, drawy, uv.x(), uv.y(), cf, texid, 0);
        addTwodVertex(drawz, draww, uv.x(), uv.y(), cf, texid, 0);
        addTwodVertex(drawx, draww, uv.x(), uv.y(), cf, texid, 0);
    }

    @Override
    public void blendTextures(int x, int y, GraphicsImage imgin, GraphicsImage imgblend, int time, int start_opacity,
            int end_opacity) {
        if (imgin != null && imgblend != null) {
            RgbaImage dstImage = blendEnchantmentMask(imgin.rgba(), imgblend.rgba(), time);
            try (GraphicsImage temp = GraphicsImage.create(dstImage)) {
                drawQuad2D(temp, new Vec2i(x, y));
                drawTwodVerts();
            }
        }
    }

    @Override
    public void drawImage(GraphicsImage img, Recti rect, int paletteid, Color uColor32) {
        if (img == null) {
            mmTrace("Null img passed to DrawImage");
            return;
        }
        int x = rect.x();
        int y = rect.y();
        int z = rect.x() + rect.w();
        int w = rect.y() + rect.h();
        if (x >= outputRender.w() || y >= outputRender.h())
            return;

        Recti clippedRect = clipRect == null ? rect : rect.and(clipRect);
        if (clippedRect.isEmpty())
            return;

        Colorf cf = uColor32.toColorf();
        int effectivePalette = paletteid;
        long upscaledId = resolvePalettedSpriteTexture(img, paletteid);
        long texid;
        if (upscaledId >= 0) {
            texid = upscaledId;
            effectivePalette = 0;
        } else {
            texid = img.renderId().value();
        }
        float drawx = clippedRect.x();
        float drawy = clippedRect.y();
        float drawz = clippedRect.x() + clippedRect.w();
        float draww = clippedRect.y() + clippedRect.h();
        float texx = (drawx - x) / (float) (z - x);
        float texy = (drawy - y) / (float) (w - y);
        float texz = (drawz - x) / (float) (z - x);
        float texw = (draww - y) / (float) (w - y);

        addTwodVertex(drawx, drawy, texx, texy, cf, texid, effectivePalette);
        addTwodVertex(drawz, drawy, texz, texy, cf, texid, effectivePalette);
        addTwodVertex(drawz, draww, texz, texw, cf, texid, effectivePalette);
        addTwodVertex(drawx, drawy, texx, texy, cf, texid, effectivePalette);
        addTwodVertex(drawz, draww, texz, texw, cf, texid, effectivePalette);
        addTwodVertex(drawx, draww, texx, texw, cf, texid, effectivePalette);
    }

    @Override
    public void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        assert texture != null;
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_2D_TEXTURE, texture.name());

        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;
        Recti clippedDst = clipRect == null ? dstRect : dstRect.and(clipRect);
        if (clippedDst.isEmpty())
            return;

        float leftClip = (clippedDst.x() - dstRect.x()) / (float) dstRect.w();
        float topClip = (clippedDst.y() - dstRect.y()) / (float) dstRect.h();
        float rightClip = (clippedDst.x() + clippedDst.w() - dstRect.x()) / (float) dstRect.w();
        float bottomClip = (clippedDst.y() + clippedDst.h() - dstRect.y()) / (float) dstRect.h();

        float texWidth = texture.width();
        float texHeight = texture.height();
        float srcU1 = srcRect.x() / texWidth;
        float srcV1 = srcRect.y() / texHeight;
        float srcU2 = (srcRect.x() + srcRect.w()) / texWidth;
        float srcV2 = (srcRect.y() + srcRect.h()) / texHeight;

        float u1 = srcU1 + (srcU2 - srcU1) * leftClip;
        float v1 = srcV1 + (srcV2 - srcV1) * topClip;
        float u2 = srcU1 + (srcU2 - srcU1) * rightClip;
        float v2 = srcV1 + (srcV2 - srcV1) * bottomClip;

        Colorf cf = color.toColorf();
        long texid = texture.renderId().value();
        float drawx = clippedDst.x();
        float drawy = clippedDst.y();
        float drawz = clippedDst.x() + clippedDst.w();
        float draww = clippedDst.y() + clippedDst.h();

        addTwodVertex(drawx, drawy, u1, v1, cf, texid, 0);
        addTwodVertex(drawz, drawy, u2, v1, cf, texid, 0);
        addTwodVertex(drawz, draww, u2, v2, cf, texid, 0);
        addTwodVertex(drawx, drawy, u1, v1, cf, texid, 0);
        addTwodVertex(drawz, draww, u2, v2, cf, texid, 0);
        addTwodVertex(drawx, draww, u1, v2, cf, texid, 0);
    }

    private void addTwodVertex(float x, float y, float u, float v, Colorf color, float texid, int paletteid) {
        twodVertices.add(new OpenGLShaderParams.TwoDVertex(new Vec3f(x, y, 0), new Vec2f(u, v), color, texid,
                paletteid));
    }

    @Override
    public void drawTwodVerts() {
        if (twodVertices.isEmpty())
            return;

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        Recti savedClip = clipRect;
        clipRect = null;
        setOrthoProjection(cmd, false);

        VulkanContext.AllocatedImage palette = ensurePaletteTexture();
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(twodVertices, 11);
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.TWOD_UBO_SIZE);
            VulkanUniforms.writeTwoDUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat,
                    isGpuTextureUpscalingActive());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.twod.pipeline());
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < twodVertices.size()) {
                OpenGLShaderParams.TwoDVertex first = twodVertices.get(offset);
                float thistex = first.texid;
                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long sampler = first.paletteid != 0 ? ctx.nearestClampSampler() : ctx.linearClampSampler();

                long set = arenas[frameIndex].allocateDescriptorSet(pipelines.twod.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TWOD_UBO_SIZE,
                        tex.view, sampler, palette.view, ctx.nearestClampSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.twod.pipelineLayout(), 0,
                        stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (6 * cnt) >= twodVertices.size())
                        break;
                } while (twodVertices.get(offset + (cnt * 6)).texid == thistex
                        && (twodVertices.get(offset + (cnt * 6)).paletteid != 0) == (first.paletteid != 0));

                vkCmdDraw(cmd, 6 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 6 * cnt;
            }
        }

        twodVertices.clear();
        clipRect = savedClip;
    }

    @Override
    public void beginTextNew(GraphicsImage texture) {
        if (!twodVertices.isEmpty())
            drawTwodVerts();
        if (texture.renderId().value() != textTextureId)
            endTextNew();
        textTextureId = texture.renderId().value();
        textAtlasSize = texture.size();
    }

    @Override
    public void endTextNew() {
        if (textVertices.isEmpty())
            return;
        if (!twodVertices.isEmpty())
            drawTwodVerts();

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(textVertices, 21);
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.MATRIX_UBO_SIZE);
            VulkanUniforms.writeMatrixUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat);

            VulkanContext.AllocatedImage tex = lookupTexture(textTextureId);
            long set = arenas[frameIndex].allocateDescriptorSet(pipelines.text.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.MATRIX_UBO_SIZE,
                    tex.view, ctx.linearClampSampler());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.text.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.text.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, textVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        textVertices.clear();
    }

    @Override
    public void drawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {
        Colorf[] cf = new Colorf[4];
        for (int i = 0; i < cf.length; i++) {
            cf[i] = colors.get(i).toColorf();
            if (cf[i].r() == 0.0f)
                cf[i] = new Colorf(0.00392f, cf[i].g(), cf[i].b(), cf[i].a());
        }
        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;
        Recti clippedDst = clipRect == null ? dstRect : dstRect.and(clipRect);
        if (clippedDst.isEmpty())
            return;

        float leftClip = (clippedDst.x() - dstRect.x()) / (float) dstRect.w();
        float topClip = (clippedDst.y() - dstRect.y()) / (float) dstRect.h();
        float rightClip = (clippedDst.x() + clippedDst.w() - dstRect.x()) / (float) dstRect.w();
        float bottomClip = (clippedDst.y() + clippedDst.h() - dstRect.y()) / (float) dstRect.h();

        float srcU1 = srcRect.x() / (float) textAtlasSize.w();
        float srcV1 = srcRect.y() / (float) textAtlasSize.h();
        float srcU2 = (srcRect.x() + srcRect.w()) / (float) textAtlasSize.w();
        float srcV2 = (srcRect.y() + srcRect.h()) / (float) textAtlasSize.h();

        float u1 = srcU1 + (srcU2 - srcU1) * leftClip;
        float v1 = srcV1 + (srcV2 - srcV1) * topClip;
        float u2 = srcU1 + (srcU2 - srcU1) * rightClip;
        float v2 = srcV1 + (srcV2 - srcV1) * bottomClip;

        float drawx = clippedDst.x();
        float drawy = clippedDst.y();
        float drawz = clippedDst.x() + clippedDst.w();
        float draww = clippedDst.y() + clippedDst.h();

        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, drawy, 0), new Vec2f(u1, v1), cf));
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, drawy, 0), new Vec2f(u2, v1), cf));
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, draww, 0), new Vec2f(u2, v2), cf));
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, drawy, 0), new Vec2f(u1, v1), cf));
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, draww, 0), new Vec2f(u2, v2), cf));
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, draww, 0), new Vec2f(u1, v2), cf));
    }

    // --- 3D Decals, Projectiles, Sky, Billboards ---

    @Override
    public void beginDecals() {
        decalVertices.clear();
    }

    @Override
    public void endDecals() {
        if (decalVertices.isEmpty())
            return;
        resolvePathTracingToColor();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(decalVertices, 10);
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.DECAL_UBO_SIZE);
            VulkanUniforms.writeDecalUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat, 0.001f, fog);

            GraphicsImage texture = assets.getBitmap("hwsplat04");
            VulkanContext.AllocatedImage tex = lookupTexture(texture.renderId().value());
            long set = arenas[frameIndex].allocateDescriptorSet(pipelines.decal.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.DECAL_UBO_SIZE,
                    tex.view, ctx.linearRepeatSampler());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.decal.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.decal.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, decalVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        decalVertices.clear();
    }

    @Override
    public void drawDecal(Decal pDecal, float z_bias) {
        if (pDecal.uNumVertices < 3)
            return;
        float colorMult = pDecal.fadeByTime();
        if (colorMult == 0.0f)
            return;
        Colorf decalColorMult = pDecal.uColorMultiplier.toColorf();
        for (int z = 0; z < pDecal.uNumVertices - 2; z++) {
            addDecalVertex(pDecal, pDecal.pVertices[0], colorMult, decalColorMult);
            for (int i = 1; i < 3; i++)
                addDecalVertex(pDecal, pDecal.pVertices[z + i], colorMult, decalColorMult);
        }
    }

    private void addDecalVertex(Decal pDecal, RenderVertexSoft source, float colorMult, Colorf decalColorMult) {
        Colorf uTint = getActorTintColor(pDecal.DimmingLevel, 0, source.vWorldViewPosition.x(), 0).toColorf();
        OpenGLShaderParams.DecalVertex v = new OpenGLShaderParams.DecalVertex();
        v.pos = source.vWorldPosition;
        v.texuv = new Vec2f(source.u, source.v);
        v.texunit = 0;
        v.color = new Colorf(uTint.r() * colorMult * decalColorMult.r(), uTint.g() * colorMult * decalColorMult.g(),
                uTint.b() * colorMult * decalColorMult.b(), 1.0f);
        decalVertices.add(v);
    }

    @Override
    public void drawProjectile(float srcX, float srcY, float srcworldview, float srcfovoworldview,
            float dstX, float dstY, float dstworldview, float dstfovoworldview, GraphicsImage texture) {
        RendererCamera camera = RendererCamera.current();
        int xDiff = (int) MathUtils.round(dstX - srcX);
        int yDiff = (int) MathUtils.round(dstY - srcY);
        int distapprox = new Vec2i(xDiff, yDiff).length();
        float invDist = 1.0f / Math.max(1, distapprox);
        float srcxmod = yDiff * invDist * srcfovoworldview;
        float srcymod = xDiff * invDist * srcfovoworldview;
        float v20 = srcworldview * 4000.0f / camera.nearClip() / camera.farClip();
        float v25 = dstworldview * 4000.0f / camera.nearClip() / camera.farClip();
        float srcrhw = 1.0f / srcworldview;
        float dstxmod = yDiff * invDist * dstfovoworldview;
        float dstymod = xDiff * invDist * dstfovoworldview;
        float srcz = 1.0f - 1.0f / v20;
        float dstz = 1.0f - 1.0f / v25;
        float dstrhw = 1.0f / dstworldview;

        Vec3f[] pos = {
            new Vec3f(srcX + srcxmod, srcY - srcymod, srcz),
            new Vec3f(dstxmod + dstX, dstY - dstymod, dstz),
            new Vec3f(dstX - dstxmod, dstymod + dstY, dstz),
            new Vec3f(srcX - srcxmod, srcymod + srcY, srcz)
        };
        float[] rhw = {srcrhw, dstrhw, dstrhw, srcrhw};
        Vec2f[] uv = {new Vec2f(1, 0), new Vec2f(1, 1), new Vec2f(0, 1), new Vec2f(0, 0)};
        float texid = texture != null ? texture.renderId().value() : 0;

        for (int z = 0; z < 2; z++) {
            addForcePerVertex(pos[0], 1.0f, uv[0], rhw[0], srcworldview, colorTable.White.toColorf(), texid);
            for (int i = 1; i < 3; i++)
                addForcePerVertex(pos[z + i], 1.0f, uv[z + i], rhw[z + i],
                        (z + i == 3) ? srcworldview : dstworldview, colorTable.White.toColorf(), texid);
        }
        drawForcePerVerts();
    }

    @Override
    public void drawOutdoorSky() {
        RendererCamera camera = RendererCamera.current();
        double rotToRads = (2.0 * Math.PI) / 2048.0;
        float horizonOffset = (float) ((double) (camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / ((double) camera.ViewPlaneDistPixels() + camera.farClip()) + pViewport.center().y());
        float depthToFar = (float) (Math.cos(camera.viewPitch() * rotToRads) * camera.farClip());
        float heightToFar = (float) (Math.sin(camera.viewPitch() * rotToRads) * camera.farClip());
        float botYProj = (float) ((double) pViewport.center().y()
                - (double) camera.ViewPlaneDistPixels() / (depthToFar + 0.0000001)
                * (heightToFar - camera.vCameraPos().z()));

        if (pOutdoor.sky_texture == null)
            pOutdoor.sky_texture = assets.getBitmap("plansky3");
        if (pOutdoor.sky_texture == null)
            return;

        int dimming = (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) ? 31 : 0;
        float v18x = (float) -Math.sin((-camera.viewPitch() + 16) * rotToRads);
        float v18z = (float) -Math.cos((camera.viewPitch() + 16) * rotToRads);
        float left = pViewport.x();
        float top = pViewport.y();
        float right = pViewport.x() + pViewport.w() - 1;
        float bottom = botYProj + 1;

        vertexRenderList[0].vWorldViewProj = new Vec2f(left, top);
        vertexRenderList[1].vWorldViewProj = new Vec2f(left, bottom);
        vertexRenderList[2].vWorldViewProj = new Vec2f(right, bottom);
        vertexRenderList[3].vWorldViewProj = new Vec2f(right, top);

        float widthPerPixel = 1.0f / camera.ViewPlaneDistPixels();
        float time = animTimer.time().realtimeSecondsFloat();
        for (int i = 0; i < 4; i++) {
            float xDist = widthPerPixel * (pViewport.center().x() - vertexRenderList[i].vWorldViewProj.x());
            float yDist = widthPerPixel * (horizonOffset - vertexRenderList[i].vWorldViewProj.y());
            float skyLeft = SkyBillboard.CamVecLeft_X * xDist + SkyBillboard.CamVecLeft_Z * yDist
                    + SkyBillboard.CamVecLeft_Y;
            float skyFront = SkyBillboard.CamVecFront_X * xDist + SkyBillboard.CamVecFront_Z * yDist
                    + SkyBillboard.CamVecFront_Y;
            float topY = v18x + v18z * yDist;
            if (topY > 0.0f)
                topY = -0.0000001f;
            float depth = (float) (-64.0 / topY);
            if (depth < 0)
                depth = camera.farClip();
            vertexRenderList[i].u = (time + skyLeft * depth) / pOutdoor.sky_texture.width();
            vertexRenderList[i].v = (time + skyFront * depth) / pOutdoor.sky_texture.height();
            vertexRenderList[i].vWorldViewPosition = new Vec3f(camera.farClip(),
                    vertexRenderList[i].vWorldViewPosition.y(), vertexRenderList[i].vWorldViewPosition.z());
            vertexRenderList[i]._rhw = depth;
        }

        if (config.graphics.Fog.value()) {
            float fogTop = botYProj - config.graphics.FogHorizon.value();
            float fogBottom = pViewport.y() + pViewport.h();
            vertexRenderList[4].vWorldViewProj = new Vec2f(left, top);
            vertexRenderList[5].vWorldViewProj = new Vec2f(left, fogTop);
            vertexRenderList[6].vWorldViewProj = new Vec2f(right, fogTop);
            vertexRenderList[7].vWorldViewProj = new Vec2f(right, top);
            vertexRenderList[8].vWorldViewProj = new Vec2f(left, fogTop);
            vertexRenderList[9].vWorldViewProj = new Vec2f(left, fogBottom);
            vertexRenderList[10].vWorldViewProj = new Vec2f(right, fogBottom);
            vertexRenderList[11].vWorldViewProj = new Vec2f(right, fogTop);
        }

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, true, false);

        float texid = pOutdoor.sky_texture.renderId().value();
        float solidId = solidFillTexture().renderId().value();
        Colorf tint = getActorTintColor(dimming, 0, vertexRenderList[0].vWorldViewPosition.x(), 1).toColorf();
        float scrspace = camera.farClip();

        for (int z = 0; z < 2; z++) {
            addForcePerVertex(new Vec3f(vertexRenderList[0].vWorldViewProj.x(),
                    vertexRenderList[0].vWorldViewProj.y(), 1.0f), vertexRenderList[0]._rhw,
                    new Vec2f(vertexRenderList[0].u, vertexRenderList[0].v), 1.0f, scrspace, tint, texid);
            for (int i = 1; i < 3; i++) {
                RenderVertexSoft v = vertexRenderList[z + i];
                addForcePerVertex(new Vec3f(v.vWorldViewProj.x(), v.vWorldViewProj.y(), 1.0f), v._rhw,
                        new Vec2f(v.u, v.v), 1.0f, scrspace, tint, texid);
            }
        }
        if (config.graphics.Fog.value()) {
            Colorf clearTint = new Colorf(tint.r(), tint.g(), tint.b(), 0.0f);
            for (int z = 4; z < 6; z++) {
                addForcePerVertex(new Vec3f(vertexRenderList[4].vWorldViewProj.x(),
                        vertexRenderList[4].vWorldViewProj.y(), 1.0f), 1.0f,
                        new Vec2f(0.5f, 0.5f), 1.0f, scrspace, clearTint, solidId);
                for (int i = 1; i < 3; i++) {
                    RenderVertexSoft v = vertexRenderList[z + i];
                    Colorf c = (z + i == 7) ? clearTint : tint;
                    addForcePerVertex(new Vec3f(v.vWorldViewProj.x(), v.vWorldViewProj.y(), 1.0f), 1.0f,
                            new Vec2f(0.5f, 0.5f), 1.0f, scrspace, c, solidId);
                }
            }
            for (int z = 8; z < 10; z++) {
                addForcePerVertex(new Vec3f(vertexRenderList[8].vWorldViewProj.x(),
                        vertexRenderList[8].vWorldViewProj.y(), 1.0f), 1.0f,
                        new Vec2f(0.5f, 0.5f), 1.0f, scrspace, tint, solidId);
                for (int i = 1; i < 3; i++) {
                    RenderVertexSoft v = vertexRenderList[z + i];
                    addForcePerVertex(new Vec3f(v.vWorldViewProj.x(), v.vWorldViewProj.y(), 1.0f), 1.0f,
                            new Vec2f(0.5f, 0.5f), 1.0f, scrspace, tint, solidId);
                }
            }
        }
        drawForcePerVerts();
    }

    private void addForcePerVertex(Vec3f pos, float w, Vec2f uv, float texw, float screenspace, Colorf color,
            float texid) {
        OpenGLShaderParams.ForcePerVertex v = new OpenGLShaderParams.ForcePerVertex();
        v.pos = pos;
        v.w = w;
        v.texuv = uv;
        v.texw = texw;
        v.screenspace = screenspace;
        v.color = color;
        v.texid = texid;
        forcePerVertices.add(v);
    }

    private void drawForcePerVerts() {
        if (forcePerVertices.isEmpty())
            return;

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();

        OpenGLShaderParams.FogUniforms fpFog = new OpenGLShaderParams.FogUniforms();
        boolean outdoorFog = config.graphics.Fog.value() && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        Color fpfogcol = outdoorFog ? OutdoorLocation.getLevelFogColor() : null;
        if (outdoorFog && !fpfogcol.equals(new Color())) {
            fpFog.weakDensity = 0.25f;
            fpFog.strongDensity = 0.85f;
            fpFog.weakDistance = fog.weakDistance;
            fpFog.strongDistance = fog.strongDistance;
            fpFog.clipDistance = fog.clipDistance;
            fpFog.color = fpfogcol.toColorf();
        } else {
            float farClip = RendererCamera.current().farClip();
            fpFog.weakDistance = farClip;
            fpFog.strongDistance = farClip;
            fpFog.clipDistance = farClip;
            float fogVal = forcePerVertices.get(0).color.r();
            fpFog.color = outdoorFog ? new Colorf(fogVal, fogVal, fogVal) : new Colorf();
        }

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(forcePerVertices, 12);
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.FORCEPER_UBO_SIZE);
            VulkanUniforms.writeForcePerUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat, fpFog);

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.forceper.pipeline());
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < forcePerVertices.size()) {
                float thistex = forcePerVertices.get(offset).texid;
                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long set = arenas[frameIndex].allocateDescriptorSet(pipelines.forceper.descriptorSetLayout());
                updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.FORCEPER_UBO_SIZE,
                        tex.view, ctx.linearRepeatSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipelines.forceper.pipelineLayout(), 0,
                        stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (3 * cnt) >= forcePerVertices.size())
                        break;
                } while (forcePerVertices.get(offset + (cnt * 3)).texid == thistex);

                vkCmdDraw(cmd, 3 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 3 * cnt;
            }
        }
        forcePerVertices.clear();
    }

    @Override
    public void doRenderBillboardsD3d() {
        resolvePathTracingToColor();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, true);

        float gltexid = 0;
        RendererCamera camera = RendererCamera.current();
        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / camera.farClip();

        sortBillboards();

        for (int i = uNumBillboardsToDrawD3D - 1; i >= 0; i--) {
            RenderBillboardD3D billboard = pSortedBillboardRenderListD3D[i];
            int paletteId = billboard.paletteId;
            GraphicsImage spriteImg = billboard.texture != null ? billboard.texture : spell_fx_renderer.effpar03;
            long upscaledId = resolvePalettedSpriteTexture(spriteImg, paletteId);
            if (upscaledId >= 0) {
                gltexid = upscaledId;
                paletteId = 0;
            } else {
                gltexid = spriteImg.renderId().value();
            }

            float oneoz = 1.0f / billboard.view_space_z;
            float thisdepth = (oneoz - oneon) / (oneof - oneon);
            float thisblend = billboard.opacity.value();

            addBillboardVertex(billboard, 0, thisdepth, gltexid, thisblend, paletteId);
            addBillboardVertex(billboard, 1, thisdepth, gltexid, thisblend, paletteId);
            addBillboardVertex(billboard, 2, thisdepth, gltexid, thisblend, paletteId);

            Vec3f last = billboard.pQuads[3].pos;
            if (last.x() != 0.0f && last.y() != 0.0f && last.z() != 0.0f) {
                addBillboardVertex(billboard, 0, thisdepth, gltexid, thisblend, paletteId);
                addBillboardVertex(billboard, 2, thisdepth, gltexid, thisblend, paletteId);
                addBillboardVertex(billboard, 3, thisdepth, gltexid, thisblend, paletteId);
            }
        }

        if (billboardVertices.isEmpty())
            return;

        VulkanContext.AllocatedImage palette = ensurePaletteTexture();
        OpenGLShaderParams.FogUniforms noFog = new OpenGLShaderParams.FogUniforms();
        noFog.color = fog.color;
        noFog.weakDensity = fog.weakDensity;
        noFog.strongDensity = fog.strongDensity;
        noFog.weakDistance = fog.clipDistance;
        noFog.strongDistance = fog.clipDistance;
        noFog.clipDistance = fog.clipDistance;

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(billboardVertices, 12);
            VulkanDynamicArena.Allocation uboAlpha = arenas[frameIndex]
                    .allocateUniform(VulkanUniforms.BILLBOARD_UBO_SIZE);
            boolean upscaling = isGpuTextureUpscalingActive();
            VulkanUniforms.writeBillboardUbo(uboAlpha.bytes(), (int) uboAlpha.offset(), projmat, viewmat,
                    fog, gamma, upscaling);
            VulkanDynamicArena.Allocation uboAdd = arenas[frameIndex]
                    .allocateUniform(VulkanUniforms.BILLBOARD_UBO_SIZE);
            VulkanUniforms.writeBillboardUbo(uboAdd.bytes(), (int) uboAdd.offset(), projmat, viewmat,
                    noFog, gamma, upscaling);

            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < billboardVertices.size()) {
                OpenGLShaderParams.BillboardVertex first = billboardVertices.get(offset);
                float thistex = first.texid;
                float thisblend = first.blend;
                boolean additive = thisblend != 0.0f;

                vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                        additive ? pipelines.billboardAdditive : pipelines.billboardAlpha.pipeline());

                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long sampler = first.paletteId != 0 ? ctx.nearestClampSampler() : ctx.linearClampSampler();
                VulkanDynamicArena.Allocation ubo = additive ? uboAdd : uboAlpha;
                long set = arenas[frameIndex].allocateDescriptorSet(pipelines.billboardAlpha.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BILLBOARD_UBO_SIZE,
                        tex.view, sampler, palette.view, ctx.nearestClampSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                        pipelines.billboardAlpha.pipelineLayout(), 0, stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (3 * cnt) >= billboardVertices.size())
                        break;
                } while (billboardVertices.get(offset + (cnt * 3)).texid == thistex
                        && billboardVertices.get(offset + (cnt * 3)).blend == thisblend
                        && (billboardVertices.get(offset + (cnt * 3)).paletteId != 0) == (first.paletteId != 0));

                vkCmdDraw(cmd, 3 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 3 * cnt;
            }
        }
        billboardVertices.clear();
    }

    private void addBillboardVertex(RenderBillboardD3D billboard, int quad, float depth, float texid, float blend,
            int paletteId) {
        RenderVertexD3D3 source = billboard.pQuads[quad];
        OpenGLShaderParams.BillboardVertex v = new OpenGLShaderParams.BillboardVertex();
        v.pos = new Vec3f(source.pos.x(), source.pos.y(), depth);
        v.texuv = new Vec2f(Math.clamp(source.texcoord.x(), 0.01f, 0.99f),
                Math.clamp(source.texcoord.y(), 0.01f, 0.99f));
        v.color = source.diffuse.toColorf();
        v.screenspace = billboard.view_space_L2;
        v.texid = texid;
        v.blend = blend;
        v.paletteId = paletteId;
        billboardVertices.add(v);
    }

    // --- Terrain, Outdoor Buildings, Indoor BSP ---

    @Override
    public void drawOutdoorTerrain() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        if (!terrainBuilt)
            buildTerrain();
        if (!outbuildBuilt && pOutdoor != null && pOutdoor.pBModels != null)
            buildOutbuildTextures();
        VkCommandBuffer cmd = currentCmd();
        if (usePt || useRt)
            rayTracing.ensureOutdoorScene(cmd, frameIndex, frameNumber, this::endActiveRenderPass,
                    terrainVertices, pOutdoor, pActors, pLevelDecorations);

        if (usePt) {
            ensurePtGeomRenderPass();
            ptGeometryDirty = true;
        } else {
            ensureMainRenderPass();
        }
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        OpenGLShaderParams.SunLightUniform sun = new OpenGLShaderParams.SunLightUniform();
        setOutdoorSunlight(sun);
        OpenGLShaderParams.PointLightUniform[] lights = pointLightArray(20);
        int numLights = setOutdoorPointLights(lights);
        int flowMs = (int) animTimer.time().realtimeMilliseconds();
        int rtFrameTime;
        if (usePt) {
            int ptFrame = suppressJitter ? 0 : (int) (frameNumber & 0xFF);
            int bounces = config.graphics.PathTracingBounces.value();
            rtFrameTime = (ptFrame & 0xFF) | ((bounces & 0xF) << 8) | (((flowMs >> 4) & 0xFFFFF) << 12);
        } else {
            int rtFrame = fsr3Enabled() ? (int) (frameNumber & 0x3F) : 0;
            rtFrameTime = (rtFrame & 0xFF) | (((flowMs >> 4) & 0xFFFFFF) << 8);
        }

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arenas[frameIndex].allocateUniform(VulkanUniforms.TERRAIN_UBO_SIZE);
            VulkanUniforms.writeTerrainUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat,
                    RendererCamera.current().vCameraPos(), gamma, waterAnimationFrame(), numLights,
                    isGpuTextureUpscalingActive(), fog, sun, lights, rtFrameTime);

            VulkanContext.AllocatedImage arr0 = terrainTextures[0] != null ? terrainTextures[0] : ctx.dummyArray2D();
            VulkanContext.AllocatedImage arr1 = terrainTextures[1] != null ? terrainTextures[1] : ctx.dummyArray2D();
            long set;
            long pipeline;
            long pipeLayout;
            if (usePt) {
                set = arenas[frameIndex].allocateDescriptorSet(pipelines.terrainPt.descriptorSetLayout());
                updateUbo2SamplersRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, ctx.linearClampSampler(), arr1.view, ctx.linearClampSampler(),
                        rayTracing.outdoorScene());
                pipeline = config.debug.Terrain.value()
                        ? pipelines.terrainPtWireframe : pipelines.terrainPt.pipeline();
                pipeLayout = pipelines.terrainPt.pipelineLayout();
            } else if (useRt) {
                set = arenas[frameIndex].allocateDescriptorSet(pipelines.terrainRt.descriptorSetLayout());
                updateUbo2SamplersRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, ctx.linearClampSampler(), arr1.view, ctx.linearClampSampler(),
                        rayTracing.outdoorScene());
                pipeline = config.debug.Terrain.value()
                        ? pipelines.terrainRtWireframe : pipelines.terrainRt.pipeline();
                pipeLayout = pipelines.terrainRt.pipelineLayout();
            } else {
                set = arenas[frameIndex].allocateDescriptorSet(pipelines.terrain.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, ctx.linearClampSampler(), arr1.view, ctx.linearClampSampler());
                pipeline = config.debug.Terrain.value() ? pipelines.terrainWireframe : pipelines.terrain.pipeline();
                pipeLayout = pipelines.terrain.pipelineLayout();
            }

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeLayout, 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(terrainBuffer.buffer()), stack.longs(0L));
            vkCmdDraw(cmd, terrainVertexCount, 1, 0, 0);
            drawcalls++;
        }

        applyTerrainBloodsplats();
    }

    private void applyTerrainBloodsplats() {
        int numBloodsplats = decal_builder.bloodsplat_container.uNumBloodsplats;
        if (numBloodsplats == 0 || terrainVertices == null)
            return;

        for (int i = 0; i < numBloodsplats; i++) {
            Bloodsplat splat = decal_builder.bloodsplat_container.pBloodsplats_to_apply[i];
            Vec2i gridPos = OutdoorTerrain.worldToGrid(splat.pos);
            int scope = (int) Math.ceil(splat.radius / 512);

            for (int loopy = gridPos.y() - scope; loopy <= gridPos.y() + scope; loopy++) {
                for (int loopx = gridPos.x() - scope; loopx <= gridPos.x() + scope; loopx++) {
                    if (loopy < 0 || loopy > 126 || loopx < 0 || loopx > 126)
                        continue;

                    int base = 6 * (loopx + 127 * loopy);
                    for (int k = 0; k < 6; k++)
                        vertexRenderList[k].vWorldPosition = terrainVertices[base + k].pos;

                    float worldMinZ = (float) pOutdoor.getPolygonMinZ(vertexRenderList, 6);
                    float worldMaxZ = (float) pOutdoor.getPolygonMaxZ(vertexRenderList, 6);
                    BBoxf square = new BBoxf(
                            terrainVertices[base].pos.x(),
                            terrainVertices[base + 1].pos.x(),
                            terrainVertices[base + 1].pos.y(),
                            terrainVertices[base].pos.y(),
                            worldMinZ,
                            worldMaxZ);
                    if (!square.intersectsCube(splat.pos, splat.radius))
                        continue;

                    boolean fading = pOutdoor.pTerrain.isWaterOrShoreByGrid(new Vec2i(loopx, loopy));
                    Vec3f[] normals = pOutdoor.pTerrain.normalsByGridUnsafe(new Vec2i(loopx, loopy));
                    applyTerrainTriangleBloodsplat(i, fading, normals[0],
                            Arrays.copyOfRange(vertexRenderList, 0, 3));
                    applyTerrainTriangleBloodsplat(i, fading, normals[1],
                            Arrays.copyOfRange(vertexRenderList, 3, 6));
                }
            }
        }
    }

    private void applyTerrainTriangleBloodsplat(int whichsplat, boolean fading, Vec3f norm,
            RenderVertexSoft[] triverts) {
        float f = norm.dot(pOutdoor.vSunlight);
        int dimmingLevel = Math.clamp((int) (20.0f - (float) Math.floor(20.0f * f + 0.5f)), 0, 31);
        DecalBuilder.TerrainSplatResult splat =
                decal_builder.applyBloodSplatToTerrain(fading, norm, triverts, whichsplat);
        if (decal_builder.uNumSplatsThisFace > 0) {
            decal_builder.buildAndApplyDecals(31 - dimmingLevel, Flags.of(LocationFlag.LocationTerrain),
                    new Planef(norm, splat.tridotdist()), 3, triverts, (byte) 0, -1);
        }
    }

    private void buildTerrain() {
        Vec3f[] verts = new Vec3f[128 * 128];
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                Vec3i v = pOutdoor.pTerrain.vertexByGridUnsafe(new Vec2i(x, y));
                verts[y * 128 + x] = new Vec3f(v.x(), v.y(), v.z());
            }
        }
        GraphicsImage wtr = assets.getBitmap("HDWTR000");
        terrainTexSizes[0] = wtr.width();
        for (int buff = 0; buff < 7; buff++) {
            String name = String.format("HDWTR%03d", buff);
            terrainTexMap.putIfAbsent(name, terrainTexMap.size());
            terrainTexLoaded[0]++;
        }

        terrainVertices = new OpenGLShaderParams.ShaderVertex[127 * 127 * 6];
        for (int y = 0; y < 127; y++) {
            for (int x = 0; x < 127; x++) {
                TileData tile = pOutdoor.pTerrain.tileDataByGrid(new Vec2i(x, y));
                int layer = terrainTextureLayer(tile);
                float waterAttrib = tile.textureName.equals("wtrtyl") ? 1.0f : 0.0f;
                Vec3f[] normals = pOutdoor.pTerrain.normalsByGridUnsafe(new Vec2i(x, y));
                Vec3f xy = verts[y * 128 + x];
                Vec3f x1y = verts[y * 128 + x + 1];
                Vec3f xy1 = verts[(y + 1) * 128 + x];
                Vec3f x1y1 = verts[(y + 1) * 128 + x + 1];
                int base = 6 * (x + 127 * y);
                terrainVertices[base] = shaderVertex(xy, 0, 0, layer, normals[0], waterAttrib);
                terrainVertices[base + 1] = shaderVertex(x1y1, 1, 1, layer, normals[0], waterAttrib);
                terrainVertices[base + 2] = shaderVertex(x1y, 1, 0, layer, normals[0], waterAttrib);
                terrainVertices[base + 3] = shaderVertex(xy, 0, 0, layer, normals[1], waterAttrib);
                terrainVertices[base + 4] = shaderVertex(xy1, 0, 1, layer, normals[1], waterAttrib);
                terrainVertices[base + 5] = shaderVertex(x1y1, 1, 1, layer, normals[1], waterAttrib);
            }
        }

        terrainVertexCount = terrainVertices.length;
        long bytes = (long) terrainVertexCount * 10 * Float.BYTES;
        terrainBuffer = ctx.createBuffer(bytes, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        FloatBuffer fb = MemoryUtil.memByteBuffer(terrainBuffer.mappedAddress(), (int) bytes).asFloatBuffer();
        for (OpenGLShaderParams.ShaderVertex v : terrainVertices)
            v.write(fb);

        int uncachedTotal = 0;
        if (isJscylUpscalingActive()) {
            for (Map.Entry<String, Integer> entry : terrainTexMap.entrySet()) {
                boolean generated = entry.getKey().startsWith("generated");
                GraphicsImage tex = assets.getBitmap(entry.getKey(), generated);
                if (!isNamedBitmapCached(entry.getKey(), generated, tex.rgba()))
                    uncachedTotal++;
            }
        }
        int upscaledDone = 0;
        if (uncachedTotal > 0) {
            beginUpscaleProgressBatch();
            reportUpscaleProgress(0, uncachedTotal);
        }

        for (int unit = 0; unit < 8; unit++) {
            if (terrainTexLoaded[unit] == 0)
                continue;
            int arrayW = terrainTexSizes[unit];
            int arrayH = terrainTexSizes[unit];
            List<Map.Entry<Integer, RgbaImage>> layers = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : terrainTexMap.entrySet()) {
                int comb = entry.getValue();
                if (((comb & 0xFF00) >> 8) == unit) {
                    boolean generated = entry.getKey().startsWith("generated");
                    GraphicsImage tex = assets.getBitmap(entry.getKey(), generated);
                    RgbaImage src = tex.rgba();
                    boolean needsProgress = uncachedTotal > 0 && !isNamedBitmapCached(entry.getKey(), generated, src);
                    RgbaImage img = maybeUpscaleNamedBitmap(entry.getKey(), generated, src);
                    if (needsProgress) {
                        upscaledDone++;
                        reportUpscaleProgress(upscaledDone, uncachedTotal);
                    }
                    arrayW = img.width();
                    arrayH = img.height();
                    layers.add(Map.entry(comb & 0xFF, img));
                }
            }
            terrainTextures[unit] = ctx.createTexture2DArray(arrayW, arrayH, terrainTexLoaded[unit]);
            for (Map.Entry<Integer, RgbaImage> layer : layers)
                ctx.uploadTexture2DArrayLayer(terrainTextures[unit], layer.getKey(), layer.getValue());
            ctx.finishTexture2DArray(terrainTextures[unit]);
        }
        terrainBuilt = true;
    }

    private int terrainTextureLayer(TileData tile) {
        Integer unitlayer = terrainTexMap.get(tile.textureName);
        if (unitlayer != null)
            return unitlayer & 0xFF;
        if (tile.textureName.equals("wtrtyl"))
            return 0;

        GraphicsImage tex = assets.getBitmap(tile.textureName, tile.flags.has(TileFlag.TILE_GENERATED_TRANSITION));
        int width = tex.width();
        int i;
        for (i = 0; i < 8; i++)
            if (terrainTexSizes[i] == width || terrainTexSizes[i] == 0)
                break;
        if (i == 8)
            return 0;
        if (terrainTexSizes[i] == 0)
            terrainTexSizes[i] = width;
        int layer = terrainTexLoaded[i];
        if (layer >= 256)
            return 0;
        terrainTexMap.put(tile.textureName, (i << 8) | layer);
        terrainTexLoaded[i]++;
        return layer;
    }

    @Override
    public void drawOutdoorBuildings() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        if (!outbuildBuilt)
            buildOutbuildTextures();
        VkCommandBuffer cmd = currentCmd();
        if (usePt || useRt)
            rayTracing.ensureOutdoorScene(cmd, frameIndex, frameNumber, this::endActiveRenderPass,
                    terrainVertices, pOutdoor, pActors, pLevelDecorations);

        if (usePt) {
            ensurePtGeomRenderPass();
            ptGeometryDirty = true;
        } else {
            ensureMainRenderPass();
        }
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        for (int i = 0; i < 16; i++)
            outbuildVertices.get(i).clear();

        for (BSPModel model : pOutdoor.pBModels) {
            if (!Vis.isBModelVisible(model, 256).visible())
                continue;
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.vertexIds.length < 3 || face.invisible() || !isFaceFacedToCamera(face))
                    continue;
                if (face.isAnimated() || face.texlayer == -1)
                    findFaceTexture(face, outbuildTexMap);
                int attribs = faceAttribFlags(face);
                if (face.attributes.has(FaceAttribute.FACE_INDOOR_SKY))
                    attribs |= 0x400;
                addFaceVertices(outbuildVertices.get(face.texunit), pOutdoor.vertices, face, face.texlayer, attribs);
            }
        }

        OpenGLShaderParams.SunLightUniform sun = new OpenGLShaderParams.SunLightUniform();
        setBuildingSunlight(sun);
        OpenGLShaderParams.PointLightUniform[] lights = pointLightArray(20);
        int numLights = setOutdoorPointLights(lights);
        int waterframe = waterAnimationFrame();
        int flowtimer = (int) (animTimer.time().realtimeMilliseconds() >> 4);
        int flowtimerms = (int) animTimer.time().realtimeMilliseconds();
        int rtFrame = usePt
                ? (suppressJitter ? 0 : (int) (frameNumber & 0xFF))
                : (fsr3Enabled() ? (int) (frameNumber & 0x3F) : 0);
        int ptBounces = usePt ? config.graphics.PathTracingBounces.value() : 0;

        long pipeline = usePt
                ? (config.debug.Terrain.value() ? pipelines.outbuildPtWireframe : pipelines.outbuildPt.pipeline())
                : (useRt
                        ? (config.debug.Terrain.value()
                                ? pipelines.outbuildRtWireframe : pipelines.outbuildRt.pipeline())
                        : (config.debug.Terrain.value()
                                ? pipelines.outbuildWireframe : pipelines.outbuild.pipeline()));
        long pipeLayout = usePt
                ? pipelines.outbuildPt.pipelineLayout()
                : (useRt ? pipelines.outbuildRt.pipelineLayout() : pipelines.outbuild.pipelineLayout());
        long setLayout = usePt
                ? pipelines.outbuildPt.descriptorSetLayout()
                : (useRt ? pipelines.outbuildRt.descriptorSetLayout() : pipelines.outbuild.descriptorSetLayout());
        try (MemoryStack stack = stackPush()) {
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            for (int unit = 0; unit < 16; unit++) {
                List<OpenGLShaderParams.ShaderVertex> verts = outbuildVertices.get(unit);
                if (verts.isEmpty())
                    continue;
                VulkanContext.AllocatedImage arr = outbuildTextures[unit] != null
                        ? outbuildTextures[unit] : ctx.dummyArray2D();
                int unitFlowTimer = flowtimer;
                if (outbuildTextures[unit] != null && outbuildTexWidths[unit] > 0 && outbuildTexHeights[unit] > 0) {
                    float scaleU = (float) arr.width / outbuildTexWidths[unit];
                    float scaleV = (float) arr.height / outbuildTexHeights[unit];
                    if (scaleU != 1.0f || scaleV != 1.0f) {
                        for (OpenGLShaderParams.ShaderVertex v : verts)
                            v.texuv = new Vec2f(v.texuv.x() * scaleU, v.texuv.y() * scaleV);
                        unitFlowTimer = Math.round(flowtimer * scaleU);
                    }
                }
                VulkanDynamicArena.Allocation vbo = uploadVertices(verts, 10);
                VulkanDynamicArena.Allocation ubo = arenas[frameIndex]
                        .allocateUniform(VulkanUniforms.OUTBUILD_UBO_SIZE);
                VulkanUniforms.writeOutBuildUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat,
                        RendererCamera.current().vCameraPos(), gamma, waterframe, unitFlowTimer, flowtimerms,
                        unit == 0 ? 1 : 0, numLights, isGpuTextureUpscalingActive(), fog, sun, lights,
                        rtFrame, ptBounces);

                long set = arenas[frameIndex].allocateDescriptorSet(setLayout);
                if (usePt || useRt) {
                    updateUbo1SamplerRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.OUTBUILD_UBO_SIZE,
                            arr.view, ctx.linearRepeatSampler(), rayTracing.outdoorScene());
                } else {
                    updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.OUTBUILD_UBO_SIZE,
                            arr.view, ctx.linearRepeatSampler());
                }
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeLayout, 0,
                        stack.longs(set), null);
                vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
                vkCmdDraw(cmd, verts.size(), 1, 0, 0);
                drawcalls++;
            }
        }

        applyBuildingBloodsplats();
    }

    private void applyBuildingBloodsplats() {
        if (decal_builder.bloodsplat_container.uNumBloodsplats == 0)
            return;

        for (BSPModel model : pOutdoor.pBModels) {
            boolean found = false;
            for (int splat = 0; splat < decal_builder.bloodsplat_container.uNumBloodsplats; splat++) {
                Bloodsplat thissplat = decal_builder.bloodsplat_container.pBloodsplats_to_apply[splat];
                if (model.boundingBox.intersectsCube(thissplat.pos, thissplat.radius)) {
                    found = true;
                    break;
                }
            }
            if (!found)
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.invisible())
                    continue;

                float f1 = face.facePlane.normal().dot(pOutdoor.vSunlight);
                int dimmingLevel = Math.clamp((int) (20.0 - Math.floor(20.0 * f1 + 0.5f)), 0, 31);

                for (int i = 0; i < face.vertexIds.length; i++)
                    buildingSplatScratch[i].vWorldPosition = pOutdoor.vertices.get(face.vertexIds[i]);

                for (int i = 0; i < face.vertexIds.length; i++) {
                    vertexRenderList[i] = buildingSplatScratch[i].copy();
                    vertexRenderList[i]._rhw =
                            (float) (1.0 / (buildingSplatScratch[i].vWorldViewPosition.x() + 0.0000001));
                }

                decal_builder.applyBloodsplatDecalsToFace(face);
                if (decal_builder.uNumSplatsThisFace > 0) {
                    decal_builder.buildAndApplyDecals(31 - dimmingLevel,
                            Flags.of(LocationFlag.LocationBuildings), face.facePlane, face.vertexIds.length,
                            vertexRenderList, (byte) 0, -1);
                }
            }
        }
    }

    private void buildOutbuildTextures() {
        reserveWaterLayers(outbuildTexWidths, outbuildTexHeights, outbuildTexLoaded, outbuildTexMap);
        for (BSPModel model : pOutdoor.pBModels) {
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (!face.invisible())
                    addFaceTextures(face, outbuildTexWidths, outbuildTexHeights, outbuildTexLoaded,
                            outbuildTexMap, "draw outdoor buildings");
            }
        }
        createFaceTextureArrays(outbuildTextures, outbuildTexWidths, outbuildTexHeights, outbuildTexLoaded,
                outbuildTexMap);
        outbuildBuilt = true;
    }

    @Override
    public void drawIndoorFaces() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        if (!bspBuilt)
            buildBspTextures();
        VkCommandBuffer cmd = currentCmd();
        if (usePt || useRt)
            rayTracing.ensureIndoorScene(cmd, frameIndex, frameNumber, this::endActiveRenderPass,
                    pIndoor, pActors);

        if (usePt) {
            ensurePtGeomRenderPass();
            ptGeometryDirty = true;
        } else {
            ensureMainRenderPass();
        }
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        BspView bsp = bspRenderer();
        for (int i = 0; i < 16; i++)
            bspVertices.get(i).clear();

        for (int uFaceID : bsp.faceIds()) {
            BLVFace face = pIndoor.faces.get(uFaceID);
            float skymodtimex = 0;
            float skymodtimey = 0;
            if (face.indoorSky()) {
                if (face.polygonType != PolygonType.POLYGON_InBetweenFloorAndWall
                        && face.polygonType != PolygonType.POLYGON_Floor) {
                    drawIndoorSky(uFaceID);
                    continue;
                }
                Vec3f cameraPos = RendererCamera.current().vCameraPos();
                skymodtimex = (platform.tickCount() / 32.0f) - cameraPos.x();
                skymodtimey = (platform.tickCount() / 32.0f) + cameraPos.y();
            }
            pBLVRenderParams.uNumFacesRenderedThisFrame++;
            if (face.isAnimated() || face.texlayer == -1)
                findFaceTexture(face, bspTexMap);

            List<OpenGLShaderParams.ShaderVertex> verts = bspVertices.get(face.texunit);
            int first = verts.size();
            addFaceVertices(verts, pIndoor.vertices, face, face.texlayer, faceAttribFlags(face));
            if (face.indoorSky()) {
                for (OpenGLShaderParams.ShaderVertex v : verts.subList(first, verts.size()))
                    v.texuv = new Vec2f((skymodtimex + v.texuv.x()) * 0.25f, (skymodtimey + v.texuv.y()) * 0.25f);
            }
        }

        int mintest = 0;
        for (BLVSector sector : pIndoor.sectors)
            mintest = Math.max(mintest, sector.minAmbientLightLevel);
        int ambientLevel = DEFAULT_AMBIENT_LIGHT_LEVEL + mintest;
        float ambient = (248.0f - (ambientLevel << 3)) / 255.0f;

        OpenGLShaderParams.SunLightUniform sun = new OpenGLShaderParams.SunLightUniform();
        sun.direction = new Vec3f(0, 0, 0);
        sun.ambient = new Colorf(ambient, ambient, ambient);
        sun.diffuse = new Colorf(0, 0, 0);
        sun.specular = new Colorf(0, 0, 0);

        OpenGLShaderParams.PointLightUniform[] lights = pointLightArray(40);
        int numLights = setIndoorPointLights(lights, bsp);
        int waterframe = waterAnimationFrame();
        int flowtimer = (int) (animTimer.time().realtimeMilliseconds() >> 4);
        int flowtimerms = (int) animTimer.time().realtimeMilliseconds();
        int rtFrame = usePt
                ? (suppressJitter ? 0 : (int) (frameNumber & 0xFF))
                : (fsr3Enabled() ? (int) (frameNumber & 0x3F) : 0);
        int ptBounces = usePt ? config.graphics.PathTracingBounces.value() : 0;

        long pipeline = usePt
                ? (config.debug.Terrain.value() ? pipelines.bspPtWireframe : pipelines.bspPt.pipeline())
                : (useRt
                        ? (config.debug.Terrain.value() ? pipelines.bspRtWireframe : pipelines.bspRt.pipeline())
                        : (config.debug.Terrain.value() ? pipelines.bspWireframe : pipelines.bsp.pipeline()));
        long pipeLayout = usePt
                ? pipelines.bspPt.pipelineLayout()
                : (useRt ? pipelines.bspRt.pipelineLayout() : pipelines.bsp.pipelineLayout());
        long setLayout = usePt
                ? pipelines.bspPt.descriptorSetLayout()
                : (useRt ? pipelines.bspRt.descriptorSetLayout() : pipelines.bsp.descriptorSetLayout());
        try (MemoryStack stack = stackPush()) {
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            for (int unit = 0; unit < 16; unit++) {
                List<OpenGLShaderParams.ShaderVertex> verts = bspVertices.get(unit);
                if (verts.isEmpty())
                    continue;
                VulkanContext.AllocatedImage arr = bspTextures[unit] != null ? bspTextures[unit] : ctx.dummyArray2D();
                int unitFlowTimer = flowtimer;
                if (bspTextures[unit] != null && bspTexWidths[unit] > 0 && bspTexHeights[unit] > 0) {
                    float scaleU = (float) arr.width / bspTexWidths[unit];
                    float scaleV = (float) arr.height / bspTexHeights[unit];
                    if (scaleU != 1.0f || scaleV != 1.0f) {
                        for (OpenGLShaderParams.ShaderVertex v : verts)
                            v.texuv = new Vec2f(v.texuv.x() * scaleU, v.texuv.y() * scaleV);
                        unitFlowTimer = Math.round(flowtimer * scaleU);
                    }
                }
                VulkanDynamicArena.Allocation vbo = uploadVertices(verts, 10);
                VulkanDynamicArena.Allocation ubo = arenas[frameIndex]
                        .allocateUniform(VulkanUniforms.BSP_UBO_SIZE);
                VulkanUniforms.writeBspUbo(ubo.bytes(), (int) ubo.offset(), projmat, viewmat,
                        RendererCamera.current().vCameraPos(), gamma, waterframe, unitFlowTimer, flowtimerms,
                        unit == 0 ? 1 : 0, numLights, isGpuTextureUpscalingActive(), sun, lights,
                        rtFrame, ptBounces);

                long set = arenas[frameIndex].allocateDescriptorSet(setLayout);
                if (usePt || useRt) {
                    updateUbo1SamplerRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BSP_UBO_SIZE,
                            arr.view, ctx.linearRepeatSampler(), rayTracing.indoorScene());
                } else {
                    updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BSP_UBO_SIZE,
                            arr.view, ctx.linearRepeatSampler());
                }
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeLayout, 0,
                        stack.longs(set), null);
                vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
                vkCmdDraw(cmd, verts.size(), 1, 0, 0);
                drawcalls++;
            }
        }

        if (!forcePerVertices.isEmpty()) {
            resolvePathTracingToColor();
            ensureMainRenderPass();
            setOrthoProjection(cmd, true);
            SkyBillboard.calcSkyFrustumVec(1, 0, 0, 0, 1, 0);
            drawForcePerVerts();
            set3dProjectionAndViewport(cmd);
            set3dModelView();
        }

        applyIndoorBloodsplats(bsp, ambientLevel);
    }

    private void drawIndoorSky(int uFaceID) {
        BLVFace face = pIndoor.faces.get(uFaceID);
        if (face.vertexIds.length == 0 || face.getTexture() == null)
            return;

        RendererCamera camera = RendererCamera.current();
        double rotToRads = (2.0 * Math.PI) / 2048.0;
        float horizonOffset = (camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / (camera.ViewPlaneDistPixels() + camera.farClip())
                + pBLVRenderParams.viewportRect.center().y();
        float v18x = (float) -Math.sin((-camera.viewPitch() + 16) * rotToRads);
        float v18z = (float) -Math.cos((camera.viewPitch() + 16) * rotToRads);
        float invViewPlaneDist = 1.0f / camera.ViewPlaneDistPixels();

        RenderVertexSoft[] originalVertices = vertexArray(50);
        for (int i = 0; i < face.vertexIds.length; i++) {
            originalVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
            originalVertices[i].u = face.textureUs[i];
            originalVertices[i].v = face.textureVs[i];
        }

        int numVertices = clipFaceToFrustum(originalVertices, face.vertexIds.length, vertexRenderList,
                bspRenderer().nodeFrustums()[0]);
        if (numVertices == 0)
            return;

        viewTransformAndProject(vertexRenderList, numVertices);

        GraphicsImage texture = face.getTexture();
        float time = animTimer.time().realtimeSecondsFloat();
        for (int i = 0; i < numVertices; i++) {
            float xDist = invViewPlaneDist
                    * (pBLVRenderParams.viewportRect.center().x() - vertexRenderList[i].vWorldViewProj.x());
            float yDist = invViewPlaneDist * (horizonOffset - vertexRenderList[i].vWorldViewProj.y());
            float skyLeft = SkyBillboard.CamVecLeft_X * xDist + SkyBillboard.CamVecLeft_Z * yDist
                    + SkyBillboard.CamVecLeft_Y;
            float skyFront = SkyBillboard.CamVecFront_X * xDist + SkyBillboard.CamVecFront_Z * yDist
                    + SkyBillboard.CamVecFront_Y;
            float newX = v18x + v18z * yDist;
            float worldviewdepth = -512.0f / newX;
            vertexRenderList[i].u = (time + (skyLeft * worldviewdepth) / 16.0f) / texture.width();
            vertexRenderList[i].v = (time + (skyFront * worldviewdepth) / 16.0f) / texture.height();
            vertexRenderList[i]._rhw = worldviewdepth;
        }

        drawIndoorSkyPolygon(numVertices, texture, 0);
    }

    private void drawIndoorSkyPolygon(int numVertices, GraphicsImage texture, int dimmingLevel) {
        RendererCamera camera = RendererCamera.current();
        int texid = (int) texture.renderId().value();
        Colorf tint = getActorTintColor(dimmingLevel, 0, vertexRenderList[0].vWorldViewPosition.x(), 1).toColorf();
        float scrspace = camera.farClip();
        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / camera.farClip();

        for (int z = 0; z < numVertices - 2; z++) {
            addIndoorSkyVertex(vertexRenderList[0], oneon, oneof, scrspace, tint, texid);
            for (int i = 1; i < 3; i++)
                addIndoorSkyVertex(vertexRenderList[z + i], oneon, oneof, scrspace, tint, texid);
        }
    }

    private void addIndoorSkyVertex(RenderVertexSoft vertex, float oneon, float oneof, float scrspace, Colorf tint,
            float texid) {
        float oneoz = 1.0f / vertex.vWorldViewPosition.x();
        float thisdepth = (oneoz - oneon) / (oneof - oneon);
        addForcePerVertex(new Vec3f(vertex.vWorldViewProj.x(), vertex.vWorldViewProj.y(), thisdepth), vertex._rhw,
                new Vec2f(vertex.u, vertex.v), 1.0f, scrspace, tint, texid);
    }

    private void applyIndoorBloodsplats(BspView bsp, int ambientLevel) {
        if (decal_builder.bloodsplat_container.uNumBloodsplats == 0)
            return;
        RenderVertexSoft[] staticVertices = vertexArray(64);
        for (BLVFace face : pIndoor.faces) {
            if (face.isPortal() || face.getTexture() == null)
                continue;
            if (!contains(bsp.visibleSectorIds(), face.sectorId))
                continue;
            decal_builder.applyBloodsplatDecalsToFace(face);
            if (decal_builder.uNumSplatsThisFace == 0)
                continue;
            for (int i = 0; i < face.vertexIds.length; i++) {
                staticVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
                staticVertices[i].u = face.textureUs[i];
                staticVertices[i].v = face.textureVs[i];
            }
            decal_builder.buildAndApplyDecals(ambientLevel, Flags.of(LocationFlag.LocationIndoors),
                    face.facePlane, face.vertexIds.length, staticVertices, (byte) 0, face.sectorId);
        }
    }

    private void buildBspTextures() {
        reserveWaterLayers(bspTexWidths, bspTexHeights, bspTexLoaded, bspTexMap);
        for (BLVFace face : pIndoor.faces) {
            if (!face.isPortal())
                addFaceTextures(face, bspTexWidths, bspTexHeights, bspTexLoaded, bspTexMap, "draw indoor faces");
        }
        createFaceTextureArrays(bspTextures, bspTexWidths, bspTexHeights, bspTexLoaded, bspTexMap);
        bspBuilt = true;
    }

    private void createFaceTextureArrays(VulkanContext.AllocatedImage[] target, int[] widths, int[] heights,
            int[] loaded, Map<String, Integer> texmap) {
        int uncachedTotal = 0;
        if (isJscylUpscalingActive()) {
            for (Map.Entry<String, Integer> entry : texmap.entrySet()) {
                GraphicsImage tex = assets.getBitmap(entry.getKey());
                if (!isNamedBitmapCached(entry.getKey(), false, tex.rgba()))
                    uncachedTotal++;
            }
        }
        int upscaledDone = 0;
        if (uncachedTotal > 0) {
            beginUpscaleProgressBatch();
            reportUpscaleProgress(0, uncachedTotal);
        }

        for (int unit = 0; unit < 16; unit++) {
            if (loaded[unit] == 0)
                continue;
            int arrayW = widths[unit];
            int arrayH = heights[unit];
            List<Map.Entry<Integer, RgbaImage>> layers = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : texmap.entrySet()) {
                int comb = entry.getValue();
                if (((comb & 0xFF00) >> 8) == unit) {
                    GraphicsImage tex = assets.getBitmap(entry.getKey());
                    RgbaImage src = tex.rgba();
                    boolean needsProgress = uncachedTotal > 0 && !isNamedBitmapCached(entry.getKey(), false, src);
                    RgbaImage img = maybeUpscaleNamedBitmap(entry.getKey(), false, src);
                    if (needsProgress) {
                        upscaledDone++;
                        reportUpscaleProgress(upscaledDone, uncachedTotal);
                    }
                    arrayW = img.width();
                    arrayH = img.height();
                    layers.add(Map.entry(comb & 0xFF, img));
                }
            }
            target[unit] = ctx.createTexture2DArray(arrayW, arrayH, loaded[unit]);
            for (Map.Entry<Integer, RgbaImage> layer : layers)
                ctx.uploadTexture2DArrayLayer(target[unit], layer.getKey(), layer.getValue());
            ctx.finishTexture2DArray(target[unit]);
        }
    }

    @Override
    public void releaseTerrain() {
        if (rayTracing != null)
            rayTracing.releaseOutdoor(frameNumber);
        terrainBuilt = false;
        terrainTexMap.clear();
        if (terrainBuffer != null && ctx != null) {
            ctx.destroyBuffer(terrainBuffer);
            terrainBuffer = null;
        }
        terrainVertexCount = 0;
        for (int i = 0; i < 8; i++) {
            if (terrainTextures[i] != null && ctx != null) {
                ctx.destroyImage(terrainTextures[i]);
                terrainTextures[i] = null;
            }
            terrainTexLoaded[i] = 0;
            terrainTexSizes[i] = 0;
        }

        outbuildBuilt = false;
        outbuildTexMap.clear();
        for (int i = 0; i < 16; i++) {
            if (outbuildTextures[i] != null && ctx != null) {
                ctx.destroyImage(outbuildTextures[i]);
                outbuildTextures[i] = null;
            }
            outbuildTexLoaded[i] = 0;
            outbuildTexWidths[i] = 0;
            outbuildTexHeights[i] = 0;
            outbuildVertices.get(i).clear();
        }
    }

    @Override
    public void releaseBSP() {
        if (rayTracing != null)
            rayTracing.releaseIndoor(frameNumber);
        bspBuilt = false;
        bspTexMap.clear();
        for (int i = 0; i < 16; i++) {
            if (bspTextures[i] != null && ctx != null) {
                ctx.destroyImage(bspTextures[i]);
                bspTextures[i] = null;
            }
            bspTexLoaded[i] = 0;
            bspTexWidths[i] = 0;
            bspTexHeights[i] = 0;
            bspVertices.get(i).clear();
        }
    }

    private void setFogParameters() {
        boolean outdoorFog = config.graphics.Fog.value() && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        float farClip = RendererCamera.current().farClip();
        if (outdoorFog) {
            Color fogcol = OutdoorLocation.getLevelFogColor();
            if (!fogcol.equals(new Color())) {
                fog.weakDensity = 0.25f;
                fog.strongDensity = 0.85f;
                fog.weakDistance = pOutdoor.weather.fogWeakDistance;
                fog.strongDistance = pOutdoor.weather.fogStrongDistance;
                fog.clipDistance = farClip;
                fog.color = fogcol.toColorf();
            } else {
                fog.weakDensity = 0.0f;
                fog.strongDensity = 0.0f;
                fog.weakDistance = farClip * config.graphics.FogDepthRatio.value();
                fog.strongDistance = farClip * (1.0f + config.graphics.FogDepthRatio.value()) * 0.5f;
                fog.clipDistance = farClip;
                Color uTint = getActorTintColor(31, 0, fog.clipDistance, 1);
                fog.color = uTint.toColorf();
            }
        } else {
            fog.weakDensity = 0.0f;
            fog.strongDensity = 0.0f;
            fog.weakDistance = farClip;
            fog.strongDistance = farClip;
            fog.clipDistance = farClip;
            fog.color = new Colorf();
        }
    }

    private static OpenGLShaderParams.ShaderVertex shaderVertex(Vec3f pos, float u, float v, int layer, Vec3f normal,
            float attribs) {
        OpenGLShaderParams.ShaderVertex result = new OpenGLShaderParams.ShaderVertex();
        result.pos = pos;
        result.texuv = new Vec2f(u, v);
        result.texturelayer = layer;
        result.normal = normal;
        result.attribs = attribs;
        return result;
    }

    private static OpenGLShaderParams.PointLightUniform[] pointLightArray(int size) {
        OpenGLShaderParams.PointLightUniform[] result = new OpenGLShaderParams.PointLightUniform[size];
        for (int i = 0; i < size; i++)
            result[i] = new OpenGLShaderParams.PointLightUniform();
        return result;
    }
}
