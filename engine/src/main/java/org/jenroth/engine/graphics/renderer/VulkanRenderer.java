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
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.OpenGLRenderer.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.MM_INFO;
import static org.jenroth.library.logger.Logger.MM_TRACE;
import static org.jenroth.library.logger.Logger.MM_WARNING;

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
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderPassBeginInfo;
import org.lwjgl.vulkan.VkSubmitInfo;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;
import org.lwjgl.vulkan.VkWriteDescriptorSetAccelerationStructureKHR;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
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

    private VulkanContext _ctx;
    private VulkanSwapchain _swapchain;
    private VulkanOffscreenTarget _offscreen;
    private VulkanPipelines _pipelines;
    private VulkanImGui _imgui;
    private VulkanRayTracing _rayTracing;
    private int _prevLightingMode = 0; // 0 = raster, 1 = ray tracing, 2 = path tracing
    private boolean _prevPtDenoise = true;
    private boolean _warnedUnsupportedRt = false;
    private boolean _inPtGeomRenderPass = false;
    private boolean _ptGeometryDirty = false;
    private final Matrix4f _ptPrevViewProj = new Matrix4f();
    private boolean _ptHasPrevViewProj = false;
    private final VulkanDynamicArena[] _arenas = new VulkanDynamicArena[VulkanSwapchain.MAX_FRAMES_IN_FLIGHT];

    private int _frameIndex = 0;
    private long _frameNumber = 0;
    private boolean _frameRecording = false;
    private boolean _inMainRenderPass = false;
    private boolean _swapchainAcquired = false;
    private int _acquiredImageIndex = -1;
    private boolean _overlayRenderedThisFrame = false;

    private Sizei _outputFramebuffer = new Sizei(0, 0);
    private Recti _clipRect = new Recti();
    private final FrameLimiter _frameLimiter = new FrameLimiter();

    // Matrices & FSR 3 Native AA temporal state.
    private final Matrix4f _projmat = new Matrix4f();
    private final Matrix4f _viewmat = new Matrix4f();
    private final Matrix4f _unjitteredViewProj = new Matrix4f();
    private final Matrix4f _prevViewProj = new Matrix4f();
    private boolean _hasPrevViewProj = false;
    private boolean _rendered3dThisFrame = false;
    private boolean _suppressJitter = false;
    private float _jitterPxX = 0.0f;
    private float _jitterPxY = 0.0f;
    private int _jitterFrameIndex = 0;
    private Vec3f _prevCameraPos = new Vec3f();
    private LevelType _prevLevelType = LevelType.LEVEL_NULL;

    // Scene state.
    private final OpenGLShaderParams.FogUniforms _fog = new OpenGLShaderParams.FogUniforms();
    private float _gamma = 1.0f;

    // Textures.
    private long _nextTextureId = 1;
    private final Map<Long, VulkanContext.AllocatedImage> _textures = new HashMap<>();
    private final Deque<DeferredDelete> _deferredDeletes = new ArrayDeque<>();
    private VulkanContext.AllocatedImage _paletteTexture;

    // Terrain / Outdoor Buildings / BSP resources.
    private boolean _terrainBuilt = false;
    private OpenGLShaderParams.ShaderVertex[] _terrainVertices;
    private VulkanContext.AllocatedBuffer _terrainBuffer;
    private int _terrainVertexCount = 0;
    private final Map<String, Integer> _terrainTexMap = new HashMap<>();
    private final int[] _terrainTexSizes = new int[8];
    private final int[] _terrainTexLoaded = new int[8];
    private final VulkanContext.AllocatedImage[] _terrainTextures = new VulkanContext.AllocatedImage[8];

    private boolean _outbuildBuilt = false;
    private final Map<String, Integer> _outbuildTexMap = new HashMap<>();
    private final int[] _outbuildTexWidths = new int[16];
    private final int[] _outbuildTexHeights = new int[16];
    private final int[] _outbuildTexLoaded = new int[16];
    private final VulkanContext.AllocatedImage[] _outbuildTextures = new VulkanContext.AllocatedImage[16];
    private final List<List<OpenGLShaderParams.ShaderVertex>> _outbuildVertices = vertexLists(16);

    private boolean _bspBuilt = false;
    private final Map<String, Integer> _bspTexMap = new HashMap<>();
    private final int[] _bspTexWidths = new int[16];
    private final int[] _bspTexHeights = new int[16];
    private final int[] _bspTexLoaded = new int[16];
    private final VulkanContext.AllocatedImage[] _bspTextures = new VulkanContext.AllocatedImage[16];
    private final List<List<OpenGLShaderParams.ShaderVertex>> _bspVertices = vertexLists(16);

    // Dynamic batch lists.
    private final RenderVertexSoft[] _vertexRenderList = vertexArray(50);
    private final RenderVertexSoft[] _buildingSplatScratch = vertexArray(50);
    private final List<OpenGLShaderParams.LineVertex> _lineVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.DecalVertex> _decalVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.ForcePerVertex> _forcePerVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.BillboardVertex> _billboardVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.TwoDVertex> _twodVertices = new ArrayList<>();
    private final List<OpenGLShaderParams.TextVertex> _textVertices = new ArrayList<>();
    private long _textTextureId = 0;
    private Sizei _textAtlasSize = new Sizei(0, 0);

    public VulkanRenderer(GameConfig config, DecalBuilder decalBuilder, SpellFxRenderer spellFx, Vis vis) {
        super(config, decalBuilder, spellFx, vis);
    }

    @Override
    public void Initialize() {
        super.Initialize();
        if (window == null)
            throw new OeException("Cannot initialize the Vulkan renderer without a window");

        _ctx = new VulkanContext(window.nativeHandle());
        Sizei winSize = window.size();
        _swapchain = new VulkanSwapchain(_ctx, Math.max(1, winSize.w()), Math.max(1, winSize.h()),
                config.graphics.VSync.value());
        for (int i = 0; i < _arenas.length; i++)
            _arenas[i] = new VulkanDynamicArena(_ctx);

        super.Reinitialize(true);
        _outputFramebuffer = framebufferSize(outputPresent, outputRender);
        _offscreen = new VulkanOffscreenTarget(_ctx, _outputFramebuffer.w(), _outputFramebuffer.h());
        _pipelines = new VulkanPipelines(_ctx, _offscreen.mainRenderPass(), _offscreen.postRenderPass(),
                _swapchain.overlayRenderPass(), _offscreen.ptGeomRenderPass(),
                _offscreen.svgfTemporalRenderPass(), _offscreen.svgfAtrousRenderPass());
        _imgui = new VulkanImGui(_ctx, _pipelines);
        if (_ctx.supportsRayTracing())
            _rayTracing = new VulkanRayTracing(_ctx);
        _prevLightingMode = currentLightingMode();
        _prevPtDenoise = config.graphics.PathTracingDenoise.value();
        _clipRect = new Recti(new Vec2i(0, 0), outputRender);

        MM_INFO("Vulkan renderer initialized (FSR 3 Native AA: {}, sharpness: {}, texture upscaling: {}, "
                + "ray tracing: {}, path tracing: {} (bounces: {}, denoise: {}) [supported: {}]).",
                config.graphics.Fsr3NativeAA.value(), config.graphics.Fsr3Sharpness.value(),
                config.graphics.TextureUpscaling.value(), config.graphics.RayTracing.value(),
                config.graphics.PathTracing.value(), config.graphics.PathTracingBounces.value(),
                config.graphics.PathTracingDenoise.value(), _ctx.supportsRayTracing());
    }

    @Override
    public void close() {
        MM_INFO("RenderVk - Destructor");
        releaseSolidFillTexture();
        if (_ctx != null) {
            vkDeviceWaitIdle(_ctx.device());
            ReleaseTerrain();
            ReleaseBSP();
            if (_rayTracing != null) {
                _rayTracing.close();
                _rayTracing = null;
            }
            if (_paletteTexture != null) {
                _ctx.destroyImage(_paletteTexture);
                _paletteTexture = null;
            }
            for (DeferredDelete d : _deferredDeletes)
                _ctx.destroyImage(d.image);
            _deferredDeletes.clear();
            for (VulkanContext.AllocatedImage img : _textures.values())
                _ctx.destroyImage(img);
            _textures.clear();

            if (_imgui != null) {
                _imgui.close();
                _imgui = null;
            }
            if (_pipelines != null) {
                _pipelines.close();
                _pipelines = null;
            }
            if (_offscreen != null) {
                _offscreen.close();
                _offscreen = null;
            }
            for (int i = 0; i < _arenas.length; i++) {
                if (_arenas[i] != null) {
                    _arenas[i].close();
                    _arenas[i] = null;
                }
            }
            if (_swapchain != null) {
                _swapchain.close();
                _swapchain = null;
            }
            _ctx.close();
            _ctx = null;
        }
        super.close();
    }

    @Override
    public boolean Reinitialize(boolean firstInit) {
        if (_ctx == null)
            return false;

        vkDeviceWaitIdle(_ctx.device());
        finishFrameIfNeeded();

        super.Reinitialize(firstInit);
        _outputFramebuffer = framebufferSize(outputPresent, outputRender);
        _offscreen.recreate(_outputFramebuffer.w(), _outputFramebuffer.h());
        _swapchain.recreate(Math.max(1, outputPresent.w()), Math.max(1, outputPresent.h()),
                config.graphics.VSync.value());
        _clipRect = new Recti(new Vec2i(0, 0), outputRender);
        _hasPrevViewProj = false;
        _ptHasPrevViewProj = false;

        if (config.window.ReloadTex.value()) {
            assets.releaseAllTextures();
            ReleaseTerrain();
            ReleaseBSP();
            if (_rayTracing != null)
                _rayTracing.flushDeferredDeletes(_frameNumber, true);
        }
        return true;
    }

    @Override
    public boolean ReloadShaders() {
        if (_ctx == null)
            return false;
        vkDeviceWaitIdle(_ctx.device());
        _pipelines.close();
        _pipelines = new VulkanPipelines(_ctx, _offscreen.mainRenderPass(), _offscreen.postRenderPass(),
                _swapchain.overlayRenderPass(), _offscreen.ptGeomRenderPass(),
                _offscreen.svgfTemporalRenderPass(), _offscreen.svgfAtrousRenderPass());
        return true;
    }

    // --- Frame / command buffer lifecycle ---

    private VkCommandBuffer currentCmd() {
        if (!_frameRecording) {
            try (MemoryStack stack = stackPush()) {
                vkWaitForFences(_ctx.device(), stack.longs(_swapchain.inFlightFence(_frameIndex)), true,
                        Long.MAX_VALUE);
                vkResetFences(_ctx.device(), stack.longs(_swapchain.inFlightFence(_frameIndex)));
                _arenas[_frameIndex].reset();
                flushDeferredDeletes(false);
                if (_rayTracing != null)
                    _rayTracing.flushDeferredDeletes(_frameNumber, false);

                VkCommandBuffer cmd = _swapchain.commandBuffer(_frameIndex);
                vkResetCommandBuffer(cmd, 0);
                VkCommandBufferBeginInfo begin = VkCommandBufferBeginInfo.calloc(stack)
                        .sType$Default()
                        .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
                VulkanCheck.vkCheck(vkBeginCommandBuffer(cmd, begin), "vkBeginCommandBuffer");
                _frameRecording = true;
                _inMainRenderPass = false;
                _inPtGeomRenderPass = false;
                _ptGeometryDirty = false;
                _swapchainAcquired = false;
                _overlayRenderedThisFrame = false;
                _rendered3dThisFrame = false;
            }
        }
        return _swapchain.commandBuffer(_frameIndex);
    }

    private void ensureMainRenderPass() {
        VkCommandBuffer cmd = currentCmd();
        if (_inMainRenderPass)
            return;
        endPtGeomRenderPass();

        VulkanContext.transitionImageLayout(cmd, _offscreen.color().image, _offscreen.color().format,
                _offscreen.color().layout, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1,
                VK_IMAGE_ASPECT_COLOR_BIT);
        _offscreen.color().layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, _offscreen.depth().image, _offscreen.depth().format,
                _offscreen.depth().layout, VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1,
                _offscreen.depthAspectMask());
        _offscreen.depth().layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        try (MemoryStack stack = stackPush()) {
            VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(_offscreen.mainRenderPass())
                    .framebuffer(_offscreen.mainFramebuffer());
            begin.renderArea().offset().set(0, 0);
            begin.renderArea().extent().set(_outputFramebuffer.w(), _outputFramebuffer.h());
            vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);
            _inMainRenderPass = true;
        }
    }

    private void endMainRenderPass() {
        if (_inMainRenderPass) {
            vkCmdEndRenderPass(_swapchain.commandBuffer(_frameIndex));
            _inMainRenderPass = false;
        }
    }

    private void ensurePtGeomRenderPass() {
        VkCommandBuffer cmd = currentCmd();
        if (_inPtGeomRenderPass)
            return;
        endMainRenderPass();

        VulkanContext.AllocatedImage irr = _offscreen.ptIrradiance();
        VulkanContext.AllocatedImage alb = _offscreen.ptAlbedo();
        VulkanContext.AllocatedImage nrm = _offscreen.ptNormalWrite();
        VulkanContext.AllocatedImage depth = _offscreen.depth();

        transitionColorLayout(cmd, irr, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        transitionColorLayout(cmd, alb, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        transitionColorLayout(cmd, nrm, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, _offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        try (MemoryStack stack = stackPush()) {
            VkRenderPassBeginInfo begin = VkRenderPassBeginInfo.calloc(stack)
                    .sType$Default()
                    .renderPass(_offscreen.ptGeomRenderPass())
                    .framebuffer(_offscreen.ptGeomWriteFramebuffer());
            begin.renderArea().offset().set(0, 0);
            begin.renderArea().extent().set(_outputFramebuffer.w(), _outputFramebuffer.h());
            vkCmdBeginRenderPass(cmd, begin, VK_SUBPASS_CONTENTS_INLINE);
            _inPtGeomRenderPass = true;
        }
    }

    private void endPtGeomRenderPass() {
        if (_inPtGeomRenderPass) {
            vkCmdEndRenderPass(_swapchain.commandBuffer(_frameIndex));
            _inPtGeomRenderPass = false;
        }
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
                    _offscreen.ptIrradiance(), _offscreen.ptAlbedo(), _offscreen.ptNormalWrite()}) {
                transitionColorLayout(cmd, img, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);
                vkCmdClearColorImage(cmd, img.image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, zero, range);
                transitionColorLayout(cmd, img, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            }
        }
    }

    private void finishFrameIfNeeded() {
        if (!_frameRecording)
            return;
        endPtGeomRenderPass();
        endMainRenderPass();
        VkCommandBuffer cmd = _swapchain.commandBuffer(_frameIndex);
        VulkanCheck.vkCheck(vkEndCommandBuffer(cmd), "vkEndCommandBuffer");
        try (MemoryStack stack = stackPush()) {
            VkSubmitInfo submit = VkSubmitInfo.calloc(stack)
                    .sType$Default()
                    .pCommandBuffers(stack.pointers(cmd));
            VulkanCheck.vkCheck(vkQueueSubmit(_ctx.graphicsQueue(), submit, _swapchain.inFlightFence(_frameIndex)),
                    "vkQueueSubmit");
            vkWaitForFences(_ctx.device(), stack.longs(_swapchain.inFlightFence(_frameIndex)), true, Long.MAX_VALUE);
        }
        _frameRecording = false;
        _swapchainAcquired = false;
        _overlayRenderedThisFrame = false;
        _rendered3dThisFrame = false;
    }

    private void submitOffscreenAndWait() {
        if (!_frameRecording)
            return;
        DrawTwodVerts();
        EndLines2D();
        EndTextNew();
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

    private void setFullScissor(VkCommandBuffer cmd) {
        try (MemoryStack stack = stackPush()) {
            VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
            scissor.offset().set(0, 0);
            scissor.extent().set(_outputFramebuffer.w(), _outputFramebuffer.h());
            vkCmdSetScissor(cmd, 0, scissor);
        }
    }

    private void setLogicalScissor(VkCommandBuffer cmd, Recti logicalRect) {
        Recti sc = scaleToTopDownRect(logicalRect, outputRender, _outputFramebuffer);
        int x0 = Math.clamp(sc.x(), 0, _outputFramebuffer.w());
        int y0 = Math.clamp(sc.y(), 0, _outputFramebuffer.h());
        int x1 = Math.clamp(sc.x() + sc.w(), x0, _outputFramebuffer.w());
        int y1 = Math.clamp(sc.y() + sc.h(), y0, _outputFramebuffer.h());
        try (MemoryStack stack = stackPush()) {
            VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
            scissor.offset().set(x0, y0);
            scissor.extent().set(Math.max(0, x1 - x0), Math.max(0, y1 - y0));
            vkCmdSetScissor(cmd, 0, scissor);
        }
    }

    public boolean isRayTracingSupported() {
        return _ctx != null && _ctx.supportsRayTracing();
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
        return _rayTracing;
    }

    private boolean fsr3Enabled() {
        return config.graphics.Fsr3NativeAA.value() && !_suppressJitter;
    }

    private void set3dProjectionAndViewport(VkCommandBuffer cmd) {
        Recti vp = scaleToTopDownRect(pViewport, outputRender, _outputFramebuffer);
        setNegativeViewport(cmd, vp);
        setLogicalScissor(cmd, pViewport);

        RendererCamera camera = RendererCamera.current();
        _projmat.setPerspective((float) Math.toRadians(camera.fov_y_deg()), camera.aspect(), camera.nearClip(),
                camera.farClip(), true);
        if (fsr3Enabled())
            VulkanUniforms.applyPerspectiveJitter(_projmat, _jitterPxX, _jitterPxY, vp.w(), vp.h());
    }

    private void set3dModelView() {
        RendererCamera camera = RendererCamera.current();
        Vec3f campos = camera.vCameraPos();
        float yaw = (float) (2.0 * Math.PI * camera._viewYaw() / 2048.0);
        float pitch = (float) (2.0 * Math.PI * -camera._viewPitch() / 2048.0);
        _viewmat.setLookAtLH(campos.x(), campos.y(), campos.z(),
                campos.x() - (float) Math.cos(yaw), campos.y() - (float) Math.sin(yaw),
                campos.z() - (float) Math.tan(pitch),
                0.0f, 0.0f, 1.0f);
    }

    private void setOrthoProjection(VkCommandBuffer cmd, boolean gameviewport) {
        setOrthoProjection(cmd, gameviewport, true);
    }

    private void setOrthoProjection(VkCommandBuffer cmd, boolean gameviewport, boolean allowJitter) {
        if (!gameviewport) {
            Recti full = new Recti(0, 0, _outputFramebuffer.w(), _outputFramebuffer.h());
            setNegativeViewport(cmd, full);
            setLogicalScissor(cmd, _clipRect);
            _projmat.setOrtho(0, outputRender.w(), outputRender.h(), 0, -1, 1, true);
        } else {
            Recti vp = scaleToTopDownRect(pViewport, outputRender, _outputFramebuffer);
            setNegativeViewport(cmd, vp);
            setLogicalScissor(cmd, pViewport);
            _projmat.setOrtho(pViewport.x(), pViewport.x() + pViewport.w() - 1, pViewport.y() + pViewport.h() - 1,
                    pViewport.y(), 1, -1, true);
            if (allowJitter && fsr3Enabled())
                VulkanUniforms.applyOrthoJitter(_projmat, _jitterPxX, _jitterPxY, vp.w(), vp.h());
        }
        _viewmat.identity();
    }

    // --- 3D & FSR 3 Native AA ---

    @Override
    public void BeginScene3D() {
        ensureMainRenderPass();

        if ((config.graphics.RayTracing.value() || config.graphics.PathTracing.value())
                && !isRayTracingSupported() && !_warnedUnsupportedRt) {
            MM_WARNING("Ray/path tracing enabled in config, but this GPU/driver does not support VK_KHR_ray_query; "
                    + "falling back to rasterization.");
            _warnedUnsupportedRt = true;
        }
        int mode = currentLightingMode();
        boolean ptDenoise = config.graphics.PathTracingDenoise.value();
        if (mode != _prevLightingMode || ptDenoise != _prevPtDenoise) {
            _offscreen.resetHistory();
            _offscreen.resetPtHistory();
            _ptHasPrevViewProj = false;
            _prevLightingMode = mode;
            _prevPtDenoise = ptDenoise;
        }

        if (!_suppressJitter && config.graphics.Fsr3NativeAA.value()) {
            _jitterPxX = VulkanUniforms.jitterOffsetX(_jitterFrameIndex);
            _jitterPxY = VulkanUniforms.jitterOffsetY(_jitterFrameIndex);
        } else {
            _jitterPxX = 0.0f;
            _jitterPxY = 0.0f;
        }

        // Capture unjittered view-proj for temporal reprojection.
        RendererCamera camera = RendererCamera.current();
        if (uCurrentlyLoadedLevelType != _prevLevelType
                || camera.vCameraPos().minus(_prevCameraPos).length() > 512.0f) {
            _hasPrevViewProj = false;
            _ptHasPrevViewProj = false;
            _offscreen.resetHistory();
            _offscreen.resetPtHistory();
        }
        _prevLevelType = uCurrentlyLoadedLevelType;
        _prevCameraPos = camera.vCameraPos();

        Matrix4f unjitteredProj = new Matrix4f().setPerspective((float) Math.toRadians(camera.fov_y_deg()),
                camera.aspect(), camera.nearClip(), camera.farClip(), true);
        set3dModelView();
        _unjitteredViewProj.set(unjitteredProj).mul(_viewmat);

        _clipRect = new Recti(new Vec2i(0, 0), outputRender);
        _ptGeometryDirty = false;
        if (mode == 2)
            clearPtBuffers();
        clearOffscreenColorAndDepth(0.0f, 0.0f, 0.0f, 0.0f);

        uNumBillboardsToDrawD3D = 0;
        setFogParameters();
        _gamma = 0.6f + 0.1f * config.graphics.Gamma.value();
        _rendered3dThisFrame = !_suppressJitter;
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
            rect.rect().extent().set(_outputFramebuffer.w(), _outputFramebuffer.h());
            rect.baseArrayLayer(0).layerCount(1);

            vkCmdClearAttachments(cmd, clears, rect);
        }
    }

    private void resolvePathTracingToColor() {
        if (!_ptGeometryDirty)
            return;
        _ptGeometryDirty = false;
        endPtGeomRenderPass();
        endMainRenderPass();

        VkCommandBuffer cmd = _swapchain.commandBuffer(_frameIndex);
        VulkanDynamicArena arena = _arenas[_frameIndex];
        int fbW = _outputFramebuffer.w();
        int fbH = _outputFramebuffer.h();
        Recti vp = scaleToTopDownRect(pViewport, outputRender, _outputFramebuffer);
        if (vp.w() <= 0 || vp.h() <= 0)
            return;

        float vpMinU = (float) vp.x() / fbW;
        float vpMinV = (float) vp.y() / fbH;
        float vpSizeU = (float) vp.w() / fbW;
        float vpSizeV = (float) vp.h() / fbH;
        float invFbW = 1.0f / fbW;
        float invFbH = 1.0f / fbH;

        VulkanContext.AllocatedImage currIrr = _offscreen.ptIrradiance();
        VulkanContext.AllocatedImage currAlb = _offscreen.ptAlbedo();
        VulkanContext.AllocatedImage currNormal = _offscreen.ptNormalWrite();
        VulkanContext.AllocatedImage depth = _offscreen.depth();
        VulkanContext.AllocatedImage color = _offscreen.color();

        transitionColorLayout(cmd, currIrr, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        transitionColorLayout(cmd, currAlb, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        transitionColorLayout(cmd, currNormal, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, _offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;

        VulkanContext.AllocatedImage compositeIrr = currIrr;

        if (config.graphics.PathTracingDenoise.value()) {
            Matrix4f currToPrev = new Matrix4f();
            if (_ptHasPrevViewProj)
                VulkanUniforms.computeCurrToPrev(_unjitteredViewProj, _ptPrevViewProj, currToPrev);

            VulkanContext.AllocatedImage histIrrRead = _offscreen.ptHistIrradianceRead();
            VulkanContext.AllocatedImage histIrrWrite = _offscreen.ptHistIrradianceWrite();
            VulkanContext.AllocatedImage histMomRead = _offscreen.ptHistMomentsRead();
            VulkanContext.AllocatedImage histMomWrite = _offscreen.ptHistMomentsWrite();
            VulkanContext.AllocatedImage prevNormal = _offscreen.ptNormalRead();
            VulkanContext.AllocatedImage denoiseA = _offscreen.ptDenoiseA();
            VulkanContext.AllocatedImage denoiseB = _offscreen.ptDenoiseB();

            transitionColorLayout(cmd, histIrrWrite, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
            transitionColorLayout(cmd, histMomWrite, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

            // Pass 1: SVGF temporal accumulation + depth/normal disocclusion + moments.
            try (MemoryStack stack = stackPush()) {
                VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.TAA_UBO_SIZE);
                VulkanUniforms.writeTaaUbo(ubo.bytes(), (int) ubo.offset(), currToPrev,
                        vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH,
                        _jitterPxX * invFbW, _jitterPxY * invFbH,
                        !_suppressJitter && _offscreen.isPtHistoryValid() && _ptHasPrevViewProj, 0.06f);

                long set = arena.allocateDescriptorSet(_pipelines.svgfTemporal.descriptorSetLayout());
                updateUbo6Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TAA_UBO_SIZE,
                        currIrr.view, _ctx.nearestClampSampler(),
                        currNormal.view, _ctx.nearestClampSampler(),
                        _offscreen.depthSampleView(), _ctx.nearestClampSampler(),
                        histIrrRead.view, _ctx.linearClampSampler(),
                        histMomRead.view, _ctx.nearestClampSampler(),
                        prevNormal.view, _ctx.nearestClampSampler());

                beginRenderPass(stack, cmd, _offscreen.svgfTemporalRenderPass(),
                        _offscreen.svgfTemporalWriteFramebuffer(), 0, 0, fbW, fbH, fbW, fbH);
                vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.svgfTemporal.pipeline());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.svgfTemporal.pipelineLayout(),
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
                long dstFb = toA ? _offscreen.svgfAtrousFramebufferA() : _offscreen.svgfAtrousFramebufferB();
                transitionColorLayout(cmd, dst, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);

                try (MemoryStack stack = stackPush()) {
                    VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.SVGF_ATROUS_UBO_SIZE);
                    VulkanUniforms.writeSvgfAtrousUbo(ubo.bytes(), (int) ubo.offset(),
                            vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH, steps[i], 4.0f);

                    long set = arena.allocateDescriptorSet(_pipelines.svgfAtrous.descriptorSetLayout());
                    updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.SVGF_ATROUS_UBO_SIZE,
                            src.view, _ctx.nearestClampSampler(),
                            currNormal.view, _ctx.nearestClampSampler(),
                            _offscreen.depthSampleView(), _ctx.nearestClampSampler());

                    beginRenderPass(stack, cmd, _offscreen.svgfAtrousRenderPass(),
                            dstFb, vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
                    vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.svgfAtrous.pipeline());
                    vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                            _pipelines.svgfAtrous.pipelineLayout(), 0, stack.longs(set), null);
                    vkCmdDraw(cmd, 3, 1, 0, 0);
                    vkCmdEndRenderPass(cmd);
                }

                transitionColorLayout(cmd, dst, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
                src = dst;
            }
            compositeIrr = src;

            if (!_suppressJitter) {
                _ptPrevViewProj.set(_unjitteredViewProj);
                _ptHasPrevViewProj = true;
                _offscreen.markPtHistoryValidAndSwap();
            }
        }

        // Composite denoised HDR irradiance * crisp albedo -> offscreen color (preserving sky).
        transitionColorLayout(cmd, color, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
        Colorf fogColor = (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) ? _fog.color : new Colorf();
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE);
            VulkanUniforms.writeSvgfCompositeUbo(ubo.bytes(), (int) ubo.offset(), fogColor, _gamma);

            long set = arena.allocateDescriptorSet(_pipelines.svgfComposite.descriptorSetLayout());
            updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE,
                    compositeIrr.view, _ctx.nearestClampSampler(),
                    currAlb.view, _ctx.nearestClampSampler(),
                    currIrr.view, _ctx.nearestClampSampler());

            beginPostPass(stack, cmd, _offscreen.colorPostFramebuffer(), vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.svgfComposite.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.svgfComposite.pipelineLayout(),
                    0, stack.longs(set), null);
            vkCmdDraw(cmd, 3, 1, 0, 0);
            vkCmdEndRenderPass(cmd);
        }

        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, _offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;
    }

    private static void transitionColorLayout(VkCommandBuffer cmd, VulkanContext.AllocatedImage img, int newLayout) {
        VulkanContext.transitionImageLayout(cmd, img.image, img.format, img.layout, newLayout,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        img.layout = newLayout;
    }

    private void runFsr3NativeAA() {
        if (!_rendered3dThisFrame || !config.graphics.Fsr3NativeAA.value())
            return;
        _rendered3dThisFrame = false;

        endMainRenderPass();
        VkCommandBuffer cmd = _swapchain.commandBuffer(_frameIndex);
        VulkanDynamicArena arena = _arenas[_frameIndex];

        int fbW = _outputFramebuffer.w();
        int fbH = _outputFramebuffer.h();
        Recti vp = scaleToTopDownRect(pViewport, outputRender, _outputFramebuffer);
        if (vp.w() <= 0 || vp.h() <= 0)
            return;

        float vpMinU = (float) vp.x() / fbW;
        float vpMinV = (float) vp.y() / fbH;
        float vpSizeU = (float) vp.w() / fbW;
        float vpSizeV = (float) vp.h() / fbH;
        float invFbW = 1.0f / fbW;
        float invFbH = 1.0f / fbH;

        Matrix4f currToPrev = new Matrix4f();
        if (_hasPrevViewProj)
            VulkanUniforms.computeCurrToPrev(_unjitteredViewProj, _prevViewProj, currToPrev);

        VulkanContext.AllocatedImage color = _offscreen.color();
        VulkanContext.AllocatedImage depth = _offscreen.depth();
        VulkanContext.AllocatedImage histRead = _offscreen.historyRead();
        VulkanContext.AllocatedImage histWrite = _offscreen.historyWrite();

        // Transition inputs for TAA resolve.
        VulkanContext.transitionImageLayout(cmd, color.image, color.format, color.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        color.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, 0, 1, 0, 1, _offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        VulkanContext.transitionImageLayout(cmd, histWrite.image, histWrite.format, histWrite.layout,
                VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        histWrite.layout = VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

        // Pass 1: FSR 3 Native AA Temporal Accumulation -> histWrite.
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = arena.allocateUniform(VulkanUniforms.TAA_UBO_SIZE);
            VulkanUniforms.writeTaaUbo(ubo.bytes(), (int) ubo.offset(), currToPrev,
                    vpMinU, vpMinV, vpSizeU, vpSizeV, invFbW, invFbH,
                    _jitterPxX * invFbW, _jitterPxY * invFbH,
                    _offscreen.isHistoryValid() && _hasPrevViewProj, 0.1f);

            long set = arena.allocateDescriptorSet(_pipelines.fsrTaa.descriptorSetLayout());
            updateUbo3Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TAA_UBO_SIZE,
                    color.view, _ctx.linearClampSampler(),
                    _offscreen.depthSampleView(), _ctx.nearestClampSampler(),
                    histRead.view, _ctx.linearClampSampler());

            beginPostPass(stack, cmd, _offscreen.historyWriteFramebuffer(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.fsrTaa.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.fsrTaa.pipelineLayout(), 0,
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

            long set = arena.allocateDescriptorSet(_pipelines.fsrRcas.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.RCAS_UBO_SIZE,
                    histWrite.view, _ctx.linearClampSampler());

            beginPostPass(stack, cmd, _offscreen.colorPostFramebuffer(), vp.x(), vp.y(), vp.w(), vp.h(), fbW, fbH);
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.fsrRcas.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.fsrRcas.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdDraw(cmd, 3, 1, 0, 0);
            vkCmdEndRenderPass(cmd);
        }

        // Restore depth back to attachment layout for subsequent frames.
        VulkanContext.transitionImageLayout(cmd, depth.image, depth.format, depth.layout,
                VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL, 0, 1, 0, 1, _offscreen.depthAspectMask());
        depth.layout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

        _prevViewProj.set(_unjitteredViewProj);
        _hasPrevViewProj = true;
        _offscreen.markHistoryValidAndSwap();
        _jitterFrameIndex = (_jitterFrameIndex + 1) % VulkanUniforms.HALTON_SEQUENCE_LENGTH;
    }

    private void beginPostPass(MemoryStack stack, VkCommandBuffer cmd, long fb, int fbW, int fbH) {
        beginPostPass(stack, cmd, fb, 0, 0, fbW, fbH, fbW, fbH);
    }

    private void beginPostPass(MemoryStack stack, VkCommandBuffer cmd, long fb, int scX, int scY, int scW, int scH,
            int fbW, int fbH) {
        beginRenderPass(stack, cmd, _offscreen.postRenderPass(), fb, scX, scY, scW, scH, fbW, fbH);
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
    public void BeginScene2D() {
        resolvePathTracingToColor();
        runFsr3NativeAA();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);
    }

    @Override
    public void ClearTarget() {
        clearOffscreenColorAndDepth(0.0f, 0.0f, 0.0f, 0.0f);
    }

    // --- Presentation & Overlays ---

    @Override
    public void flushAndScale() {
        resolvePathTracingToColor();
        runFsr3NativeAA();
        DrawTwodVerts();
        EndLines2D();
        EndTextNew();
        endMainRenderPass();

        VkCommandBuffer cmd = currentCmd();
        acquireSwapchainImage();
        if (!_swapchainAcquired)
            return;

        int sw = _swapchain.width();
        int sh = _swapchain.height();
        long dstImage = _swapchain.image(_acquiredImageIndex);
        VulkanContext.AllocatedImage src = _offscreen.color();

        VulkanContext.transitionImageLayout(cmd, src.image, src.format, src.layout,
                VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, 0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        src.layout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;

        VulkanContext.transitionImageLayout(cmd, dstImage, _swapchain.format(),
                _swapchain.imageLayout(_acquiredImageIndex), VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        _swapchain.setImageLayout(_acquiredImageIndex, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);

        try (MemoryStack stack = stackPush()) {
            VkClearColorValue black = VkClearColorValue.calloc(stack)
                    .float32(0, 0.0f).float32(1, 0.0f).float32(2, 0.0f).float32(3, 1.0f);
            VkImageSubresourceRange range = VkImageSubresourceRange.calloc(stack)
                    .aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1);
            vkCmdClearColorImage(cmd, dstImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, black, range);

            Recti rect = presentRect(new Sizei(sw, sh), outputRender);
            VkImageBlit.Buffer blit = VkImageBlit.calloc(1, stack);
            blit.srcSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).mipLevel(0).baseArrayLayer(0).layerCount(1);
            blit.srcOffsets(0).set(0, 0, 0);
            blit.srcOffsets(1).set(_outputFramebuffer.w(), _outputFramebuffer.h(), 1);
            blit.dstSubresource().aspectMask(VK_IMAGE_ASPECT_COLOR_BIT).mipLevel(0).baseArrayLayer(0).layerCount(1);
            blit.dstOffsets(0).set(rect.x(), rect.y(), 0);
            blit.dstOffsets(1).set(rect.x() + rect.w(), rect.y() + rect.h(), 1);

            int filter = config.graphics.RenderFilter.value() == 1 ? VK_FILTER_LINEAR : VK_FILTER_NEAREST;
            vkCmdBlitImage(cmd, src.image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    dstImage, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, blit, filter);
        }

        VulkanContext.transitionImageLayout(cmd, dstImage, _swapchain.format(),
                VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
        _swapchain.setImageLayout(_acquiredImageIndex, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL);
    }

    private void acquireSwapchainImage() {
        try (MemoryStack stack = stackPush()) {
            IntBuffer pIndex = stack.mallocInt(1);
            int res = vkAcquireNextImageKHR(_ctx.device(), _swapchain.handle(), Long.MAX_VALUE,
                    _swapchain.imageAvailableSemaphore(_frameIndex), VK_NULL_HANDLE, pIndex);
            if (res == VK_ERROR_OUT_OF_DATE_KHR) {
                recreateSwapchainFromWindow();
                return;
            }
            if (res != VK_SUCCESS && res != VK_SUBOPTIMAL_KHR)
                VulkanCheck.vkCheck(res, "vkAcquireNextImageKHR");
            _acquiredImageIndex = pIndex.get(0);
            _swapchainAcquired = true;
        }
    }

    private void recreateSwapchainFromWindow() {
        Sizei win = window.size();
        if (win.w() > 0 && win.h() > 0)
            _swapchain.recreate(win.w(), win.h(), config.graphics.VSync.value());
    }

    @Override
    public void beginOverlays() {
        if (_imgui != null)
            _imgui.newFrame(_swapchain.width(), _swapchain.height());
    }

    @Override
    public void endOverlays() {
        if (_imgui == null)
            return;
        ImGui.render();
        window.setTextInputEnabled(ImGui.getIO().getWantTextInput());
        if (_swapchainAcquired) {
            _imgui.render(currentCmd(), _swapchain, _acquiredImageIndex, _arenas[_frameIndex], ImGui.getDrawData());
            _overlayRenderedThisFrame = true;
        }
    }

    @Override
    public void swapBuffers() {
        if (!_frameRecording)
            return;

        VkCommandBuffer cmd = _swapchain.commandBuffer(_frameIndex);
        if (_swapchainAcquired) {
            if (!_overlayRenderedThisFrame) {
                long dstImage = _swapchain.image(_acquiredImageIndex);
                VulkanContext.transitionImageLayout(cmd, dstImage, _swapchain.format(),
                        _swapchain.imageLayout(_acquiredImageIndex), VulkanContext.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR,
                        0, 1, 0, 1, VK_IMAGE_ASPECT_COLOR_BIT);
                _swapchain.setImageLayout(_acquiredImageIndex, VulkanContext.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
            }

            VulkanCheck.vkCheck(vkEndCommandBuffer(cmd), "vkEndCommandBuffer");
            try (MemoryStack stack = stackPush()) {
                VkSubmitInfo submit = VkSubmitInfo.calloc(stack)
                        .sType$Default()
                        .waitSemaphoreCount(1)
                        .pWaitSemaphores(stack.longs(_swapchain.imageAvailableSemaphore(_frameIndex)))
                        .pWaitDstStageMask(stack.ints(VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT
                                | VK_PIPELINE_STAGE_TRANSFER_BIT))
                        .pCommandBuffers(stack.pointers(cmd))
                        .pSignalSemaphores(stack.longs(_swapchain.renderFinishedSemaphore(_frameIndex)));
                VulkanCheck.vkCheck(
                        vkQueueSubmit(_ctx.graphicsQueue(), submit, _swapchain.inFlightFence(_frameIndex)),
                        "vkQueueSubmit");

                VkPresentInfoKHR present = VkPresentInfoKHR.calloc(stack)
                        .sType$Default()
                        .pWaitSemaphores(stack.longs(_swapchain.renderFinishedSemaphore(_frameIndex)))
                        .swapchainCount(1)
                        .pSwapchains(stack.longs(_swapchain.handle()))
                        .pImageIndices(stack.ints(_acquiredImageIndex));
                int res = vkQueuePresentKHR(_ctx.presentQueue(), present);
                if (res == VK_ERROR_OUT_OF_DATE_KHR || res == VK_SUBOPTIMAL_KHR) {
                    recreateSwapchainFromWindow();
                } else {
                    VulkanCheck.vkCheck(res, "vkQueuePresentKHR");
                }
            }
        } else {
            finishFrameIfNeeded();
        }

        _frameRecording = false;
        _swapchainAcquired = false;
        _overlayRenderedThisFrame = false;
        _frameNumber++;
        _frameIndex = (_frameIndex + 1) % VulkanSwapchain.MAX_FRAMES_IN_FLIGHT;

        if (config.graphics.FPSLimit.value() > 0)
            _frameLimiter.tick(config.graphics.FPSLimit.value());
    }

    @Override
    public void Present() {
        flushAndScale();
        swapBuffers();
    }

    // --- Screenshots ---

    private RgbaImage readOffscreenTopDown() {
        resolvePathTracingToColor();
        submitOffscreenAndWait();
        VulkanContext.AllocatedImage src = _offscreen.color();
        int w = src.width;
        int h = src.height;
        long bytes = (long) w * h * Integer.BYTES;
        VulkanContext.AllocatedBuffer staging = _ctx.createBuffer(bytes, VK_BUFFER_USAGE_TRANSFER_DST_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        try {
            VkCommandBuffer cmd = _ctx.beginSingleTimeCommands();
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
            _ctx.endSingleTimeCommands(cmd);

            RgbaImage img = RgbaImage.uninitialized(w, h);
            ByteBuffer mapped = MemoryUtil.memByteBuffer(staging.mappedAddress, (int) bytes);
            mapped.asIntBuffer().get(img.pixels());
            return img;
        } finally {
            _ctx.destroyBuffer(staging);
        }
    }

    @Override
    public RgbaImage ReadScreenPixels() {
        return ImageFunctions.flipVertically(readOffscreenTopDown());
    }

    @Override
    public RgbaImage MakeFullScreenshot() {
        return readOffscreenTopDown();
    }

    @Override
    public RgbaImage MakeViewportScreenshot(int width, int height) {
        _suppressJitter = true;
        try {
            setCameraToParty();
            BeginScene3D();
            if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                pIndoor.Draw();
            } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                pOutdoor.Draw();
            }
            DrawBillboards_And_MaybeRenderSpecialEffects_And_EndScene();

            RgbaImage full = readOffscreenTopDown();
            Recti vp = scaleToTopDownRect(pViewport, outputRender, _outputFramebuffer);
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
            _suppressJitter = false;
        }
    }

    // --- Textures ---

    @Override
    public TextureRenderId CreateTexture(RgbaImage image) {
        assert image != null && !image.isEmpty();
        VulkanContext.AllocatedImage img = _ctx.createTexture2D(image);
        long id = _nextTextureId++;
        _textures.put(id, img);
        return new TextureRenderId(id);
    }

    @Override
    public void DeleteTexture(TextureRenderId id) {
        if (!id.isValid())
            return;
        VulkanContext.AllocatedImage img = _textures.remove(id.value());
        if (img != null)
            _deferredDeletes.addLast(new DeferredDelete(_frameNumber, img));
    }

    private void flushDeferredDeletes(boolean all) {
        while (!_deferredDeletes.isEmpty()) {
            DeferredDelete head = _deferredDeletes.peekFirst();
            if (!all && _frameNumber - head.frameNumber < VulkanSwapchain.MAX_FRAMES_IN_FLIGHT)
                break;
            _ctx.destroyImage(_deferredDeletes.removeFirst().image);
        }
    }

    private VulkanContext.AllocatedImage lookupTexture(long id) {
        VulkanContext.AllocatedImage img = _textures.get(id);
        return img != null ? img : _ctx.dummyWhite2D();
    }

    private VulkanContext.AllocatedImage ensurePaletteTexture() {
        if (_paletteTexture != null)
            return _paletteTexture;
        int[] palettes = new int[PALETTE_COUNT * 256];
        for (int paletteId = 0; paletteId < PALETTE_COUNT; paletteId++) {
            Color[] colors = engine.resources().palette(paletteId).colors;
            for (int i = 0; i < 256; i++)
                palettes[paletteId * 256 + i] = colors[i].c32();
        }
        RgbaImage img = RgbaImage.copy(palettes, 256, PALETTE_COUNT);
        _paletteTexture = _ctx.createTexture2D(img);
        return _paletteTexture;
    }

    // --- Descriptor write helpers ---

    private void updateUboOnly(MemoryStack stack, long set, long buffer, long offset, long range) {
        VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack)
                .buffer(buffer).offset(offset).range(range);
        VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack)
                .sType$Default().dstSet(set).dstBinding(0).descriptorCount(1)
                .descriptorType(VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).pBufferInfo(bufInfo);
        vkUpdateDescriptorSets(_ctx.device(), write, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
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
        vkUpdateDescriptorSets(_ctx.device(), writes, null);
    }

    private VulkanDynamicArena.Allocation uploadVertices(List<? extends OpenGLVertexBuffer.Vertex> vertices,
            int floatsPerVertex) {
        int byteSize = vertices.size() * floatsPerVertex * Float.BYTES;
        VulkanDynamicArena.Allocation alloc = _arenas[_frameIndex].allocateVertices(byteSize);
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
    public void SetUIClipRect(Recti rect) {
        _clipRect = rect;
        if (_inMainRenderPass)
            setLogicalScissor(_swapchain.commandBuffer(_frameIndex), rect);
    }

    @Override
    public void ResetUIClipRect() {
        SetUIClipRect(new Recti(new Vec2i(0, 0), outputRender));
    }

    @Override
    public void BeginLines2D() {
        DrawTwodVerts();
        _lineVertices.clear();
    }

    @Override
    public void EndLines2D() {
        if (_lineVertices.isEmpty())
            return;
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_lineVertices, 6);
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.MATRIX_UBO_SIZE);
            VulkanUniforms.writeMatrixUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat);

            long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.lines.descriptorSetLayout());
            updateUboOnly(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.MATRIX_UBO_SIZE);

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.lines.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.lines.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, _lineVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        _lineVertices.clear();
    }

    @Override
    public void RasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {
        _lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(a.x(), a.y()), acolor.toColorf()));
        _lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(b.x(), b.y()), bcolor.toColorf()));
    }

    @Override
    public void ScreenFade(Color color, float t) {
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
    public void BlendTextures(int x, int y, GraphicsImage imgin, GraphicsImage imgblend, int time, int start_opacity,
            int end_opacity) {
        if (imgin != null && imgblend != null) {
            RgbaImage dstImage = blendEnchantmentMask(imgin.rgba(), imgblend.rgba(), time);
            try (GraphicsImage temp = GraphicsImage.Create(dstImage)) {
                DrawQuad2D(temp, new Vec2i(x, y));
                DrawTwodVerts();
            }
        }
    }

    @Override
    public void DrawImage(GraphicsImage img, Recti rect, int paletteid, Color uColor32) {
        if (img == null) {
            MM_TRACE("Null img passed to DrawImage");
            return;
        }
        int x = rect.x();
        int y = rect.y();
        int z = rect.x() + rect.w();
        int w = rect.y() + rect.h();
        if (x >= outputRender.w() || y >= outputRender.h())
            return;

        Recti clippedRect = rect.and(_clipRect);
        if (clippedRect.isEmpty())
            return;

        Colorf cf = uColor32.toColorf();
        long texid = img.renderId().value();
        float drawx = clippedRect.x();
        float drawy = clippedRect.y();
        float drawz = clippedRect.x() + clippedRect.w();
        float draww = clippedRect.y() + clippedRect.h();
        float texx = (drawx - x) / (float) (z - x);
        float texy = (drawy - y) / (float) (w - y);
        float texz = (drawz - x) / (float) (z - x);
        float texw = (draww - y) / (float) (w - y);

        addTwodVertex(drawx, drawy, texx, texy, cf, texid, paletteid);
        addTwodVertex(drawz, drawy, texz, texy, cf, texid, paletteid);
        addTwodVertex(drawz, draww, texz, texw, cf, texid, paletteid);
        addTwodVertex(drawx, drawy, texx, texy, cf, texid, paletteid);
        addTwodVertex(drawz, draww, texz, texw, cf, texid, paletteid);
        addTwodVertex(drawx, draww, texx, texw, cf, texid, paletteid);
    }

    @Override
    public void DrawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        assert texture != null;
        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_2D_TEXTURE, texture.name());

        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;
        Recti clippedDst = dstRect.and(_clipRect);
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
        _twodVertices.add(new OpenGLShaderParams.TwoDVertex(new Vec3f(x, y, 0), new Vec2f(u, v), color, texid,
                paletteid));
    }

    @Override
    public void DrawTwodVerts() {
        if (_twodVertices.isEmpty())
            return;

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        Recti savedClip = _clipRect;
        _clipRect = new Recti(new Vec2i(0, 0), outputRender);
        setOrthoProjection(cmd, false);

        VulkanContext.AllocatedImage palette = ensurePaletteTexture();
        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_twodVertices, 11);
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.TWOD_UBO_SIZE);
            VulkanUniforms.writeTwoDUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat,
                    config.graphics.TextureUpscaling.value());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.twod.pipeline());
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < _twodVertices.size()) {
                OpenGLShaderParams.TwoDVertex first = _twodVertices.get(offset);
                float thistex = first.texid;
                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long sampler = first.paletteid != 0 ? _ctx.nearestClampSampler() : _ctx.linearClampSampler();

                long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.twod.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TWOD_UBO_SIZE,
                        tex.view, sampler, palette.view, _ctx.nearestClampSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.twod.pipelineLayout(), 0,
                        stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (6 * cnt) >= _twodVertices.size())
                        break;
                } while (_twodVertices.get(offset + (cnt * 6)).texid == thistex
                        && (_twodVertices.get(offset + (cnt * 6)).paletteid != 0) == (first.paletteid != 0));

                vkCmdDraw(cmd, 6 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 6 * cnt;
            }
        }

        _twodVertices.clear();
        _clipRect = savedClip;
    }

    @Override
    public void BeginTextNew(GraphicsImage texture) {
        if (!_twodVertices.isEmpty())
            DrawTwodVerts();
        if (texture.renderId().value() != _textTextureId)
            EndTextNew();
        _textTextureId = texture.renderId().value();
        _textAtlasSize = texture.size();
    }

    @Override
    public void EndTextNew() {
        if (_textVertices.isEmpty())
            return;
        if (!_twodVertices.isEmpty())
            DrawTwodVerts();

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, false);

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_textVertices, 21);
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.MATRIX_UBO_SIZE);
            VulkanUniforms.writeMatrixUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat);

            VulkanContext.AllocatedImage tex = lookupTexture(_textTextureId);
            long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.text.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.MATRIX_UBO_SIZE,
                    tex.view, _ctx.linearClampSampler());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.text.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.text.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, _textVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        _textVertices.clear();
    }

    @Override
    public void DrawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {
        Colorf[] cf = new Colorf[4];
        for (int i = 0; i < cf.length; i++) {
            cf[i] = colors.get(i).toColorf();
            if (cf[i].r() == 0.0f)
                cf[i] = new Colorf(0.00392f, cf[i].g(), cf[i].b(), cf[i].a());
        }
        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;
        Recti clippedDst = dstRect.and(_clipRect);
        if (clippedDst.isEmpty())
            return;

        float leftClip = (clippedDst.x() - dstRect.x()) / (float) dstRect.w();
        float topClip = (clippedDst.y() - dstRect.y()) / (float) dstRect.h();
        float rightClip = (clippedDst.x() + clippedDst.w() - dstRect.x()) / (float) dstRect.w();
        float bottomClip = (clippedDst.y() + clippedDst.h() - dstRect.y()) / (float) dstRect.h();

        float srcU1 = srcRect.x() / (float) _textAtlasSize.w();
        float srcV1 = srcRect.y() / (float) _textAtlasSize.h();
        float srcU2 = (srcRect.x() + srcRect.w()) / (float) _textAtlasSize.w();
        float srcV2 = (srcRect.y() + srcRect.h()) / (float) _textAtlasSize.h();

        float u1 = srcU1 + (srcU2 - srcU1) * leftClip;
        float v1 = srcV1 + (srcV2 - srcV1) * topClip;
        float u2 = srcU1 + (srcU2 - srcU1) * rightClip;
        float v2 = srcV1 + (srcV2 - srcV1) * bottomClip;

        float drawx = clippedDst.x();
        float drawy = clippedDst.y();
        float drawz = clippedDst.x() + clippedDst.w();
        float draww = clippedDst.y() + clippedDst.h();

        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, drawy, 0), new Vec2f(u1, v1), cf));
        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, drawy, 0), new Vec2f(u2, v1), cf));
        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, draww, 0), new Vec2f(u2, v2), cf));
        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, drawy, 0), new Vec2f(u1, v1), cf));
        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawz, draww, 0), new Vec2f(u2, v2), cf));
        _textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(drawx, draww, 0), new Vec2f(u1, v2), cf));
    }

    // --- 3D Decals, Projectiles, Sky, Billboards ---

    @Override
    public void BeginDecals() {
        _decalVertices.clear();
    }

    @Override
    public void EndDecals() {
        if (_decalVertices.isEmpty())
            return;
        resolvePathTracingToColor();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_decalVertices, 10);
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.DECAL_UBO_SIZE);
            VulkanUniforms.writeDecalUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat, 0.001f, _fog);

            GraphicsImage texture = assets.getBitmap("hwsplat04");
            VulkanContext.AllocatedImage tex = lookupTexture(texture.renderId().value());
            long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.decal.descriptorSetLayout());
            updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.DECAL_UBO_SIZE,
                    tex.view, _ctx.linearRepeatSampler());

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.decal.pipeline());
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.decal.pipelineLayout(), 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
            vkCmdDraw(cmd, _decalVertices.size(), 1, 0, 0);
            drawcalls++;
        }
        _decalVertices.clear();
    }

    @Override
    public void DrawDecal(Decal pDecal, float z_bias) {
        if (pDecal.uNumVertices < 3)
            return;
        float colorMult = pDecal.Fade_by_time();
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
        Colorf uTint = GetActorTintColor(pDecal.DimmingLevel, 0, source.vWorldViewPosition.x(), 0).toColorf();
        OpenGLShaderParams.DecalVertex v = new OpenGLShaderParams.DecalVertex();
        v.pos = source.vWorldPosition;
        v.texuv = new Vec2f(source.u, source.v);
        v.texunit = 0;
        v.color = new Colorf(uTint.r() * colorMult * decalColorMult.r(), uTint.g() * colorMult * decalColorMult.g(),
                uTint.b() * colorMult * decalColorMult.b(), 1.0f);
        _decalVertices.add(v);
    }

    @Override
    public void DrawProjectile(float srcX, float srcY, float srcworldview, float srcfovoworldview,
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
    public void DrawOutdoorSky() {
        RendererCamera camera = RendererCamera.current();
        double rotToRads = (2.0 * Math.PI) / 2048.0;
        float horizonOffset = (float) ((double) (camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / ((double) camera.ViewPlaneDistPixels() + camera.farClip()) + pViewport.center().y());
        float depthToFar = (float) (Math.cos(camera._viewPitch() * rotToRads) * camera.farClip());
        float heightToFar = (float) (Math.sin(camera._viewPitch() * rotToRads) * camera.farClip());
        float botYProj = (float) ((double) pViewport.center().y()
                - (double) camera.ViewPlaneDistPixels() / (depthToFar + 0.0000001)
                * (heightToFar - camera.vCameraPos().z()));

        if (pOutdoor.sky_texture == null)
            pOutdoor.sky_texture = assets.getBitmap("plansky3");
        if (pOutdoor.sky_texture == null)
            return;

        int dimming = (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) ? 31 : 0;
        float v18x = (float) -Math.sin((-camera._viewPitch() + 16) * rotToRads);
        float v18z = (float) -Math.cos((camera._viewPitch() + 16) * rotToRads);
        float left = pViewport.x();
        float top = pViewport.y();
        float right = pViewport.x() + pViewport.w() - 1;
        float bottom = botYProj + 1;

        _vertexRenderList[0].vWorldViewProj = new Vec2f(left, top);
        _vertexRenderList[1].vWorldViewProj = new Vec2f(left, bottom);
        _vertexRenderList[2].vWorldViewProj = new Vec2f(right, bottom);
        _vertexRenderList[3].vWorldViewProj = new Vec2f(right, top);

        float widthPerPixel = 1.0f / camera.ViewPlaneDistPixels();
        float time = animTimer.time().realtimeSecondsFloat();
        for (int i = 0; i < 4; i++) {
            float xDist = widthPerPixel * (pViewport.center().x() - _vertexRenderList[i].vWorldViewProj.x());
            float yDist = widthPerPixel * (horizonOffset - _vertexRenderList[i].vWorldViewProj.y());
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
            _vertexRenderList[i].u = (time + skyLeft * depth) / pOutdoor.sky_texture.width();
            _vertexRenderList[i].v = (time + skyFront * depth) / pOutdoor.sky_texture.height();
            _vertexRenderList[i].vWorldViewPosition = new Vec3f(camera.farClip(),
                    _vertexRenderList[i].vWorldViewPosition.y(), _vertexRenderList[i].vWorldViewPosition.z());
            _vertexRenderList[i]._rhw = depth;
        }

        if (config.graphics.Fog.value()) {
            float fogTop = botYProj - config.graphics.FogHorizon.value();
            float fogBottom = pViewport.y() + pViewport.h();
            _vertexRenderList[4].vWorldViewProj = new Vec2f(left, top);
            _vertexRenderList[5].vWorldViewProj = new Vec2f(left, fogTop);
            _vertexRenderList[6].vWorldViewProj = new Vec2f(right, fogTop);
            _vertexRenderList[7].vWorldViewProj = new Vec2f(right, top);
            _vertexRenderList[8].vWorldViewProj = new Vec2f(left, fogTop);
            _vertexRenderList[9].vWorldViewProj = new Vec2f(left, fogBottom);
            _vertexRenderList[10].vWorldViewProj = new Vec2f(right, fogBottom);
            _vertexRenderList[11].vWorldViewProj = new Vec2f(right, fogTop);
        }

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, true, false);

        float texid = pOutdoor.sky_texture.renderId().value();
        float solidId = solidFillTexture().renderId().value();
        Colorf tint = GetActorTintColor(dimming, 0, _vertexRenderList[0].vWorldViewPosition.x(), 1).toColorf();
        float scrspace = camera.farClip();

        for (int z = 0; z < 2; z++) {
            addForcePerVertex(new Vec3f(_vertexRenderList[0].vWorldViewProj.x(),
                    _vertexRenderList[0].vWorldViewProj.y(), 1.0f), _vertexRenderList[0]._rhw,
                    new Vec2f(_vertexRenderList[0].u, _vertexRenderList[0].v), 1.0f, scrspace, tint, texid);
            for (int i = 1; i < 3; i++) {
                RenderVertexSoft v = _vertexRenderList[z + i];
                addForcePerVertex(new Vec3f(v.vWorldViewProj.x(), v.vWorldViewProj.y(), 1.0f), v._rhw,
                        new Vec2f(v.u, v.v), 1.0f, scrspace, tint, texid);
            }
        }
        if (config.graphics.Fog.value()) {
            Colorf clearTint = new Colorf(tint.r(), tint.g(), tint.b(), 0.0f);
            for (int z = 4; z < 6; z++) {
                addForcePerVertex(new Vec3f(_vertexRenderList[4].vWorldViewProj.x(),
                        _vertexRenderList[4].vWorldViewProj.y(), 1.0f), 1.0f,
                        new Vec2f(0.5f, 0.5f), 1.0f, scrspace, clearTint, solidId);
                for (int i = 1; i < 3; i++) {
                    RenderVertexSoft v = _vertexRenderList[z + i];
                    Colorf c = (z + i == 7) ? clearTint : tint;
                    addForcePerVertex(new Vec3f(v.vWorldViewProj.x(), v.vWorldViewProj.y(), 1.0f), 1.0f,
                            new Vec2f(0.5f, 0.5f), 1.0f, scrspace, c, solidId);
                }
            }
            for (int z = 8; z < 10; z++) {
                addForcePerVertex(new Vec3f(_vertexRenderList[8].vWorldViewProj.x(),
                        _vertexRenderList[8].vWorldViewProj.y(), 1.0f), 1.0f,
                        new Vec2f(0.5f, 0.5f), 1.0f, scrspace, tint, solidId);
                for (int i = 1; i < 3; i++) {
                    RenderVertexSoft v = _vertexRenderList[z + i];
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
        _forcePerVertices.add(v);
    }

    private void drawForcePerVerts() {
        if (_forcePerVertices.isEmpty())
            return;

        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();

        OpenGLShaderParams.FogUniforms fpFog = new OpenGLShaderParams.FogUniforms();
        boolean outdoorFog = config.graphics.Fog.value() && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        Color fpfogcol = outdoorFog ? OutdoorLocation.GetLevelFogColor() : null;
        if (outdoorFog && !fpfogcol.equals(new Color())) {
            fpFog.weakDensity = 0.25f;
            fpFog.strongDensity = 0.85f;
            fpFog.weakDistance = _fog.weakDistance;
            fpFog.strongDistance = _fog.strongDistance;
            fpFog.clipDistance = _fog.clipDistance;
            fpFog.color = fpfogcol.toColorf();
        } else {
            float farClip = RendererCamera.current().farClip();
            fpFog.weakDistance = farClip;
            fpFog.strongDistance = farClip;
            fpFog.clipDistance = farClip;
            float fogVal = _forcePerVertices.get(0).color.r();
            fpFog.color = outdoorFog ? new Colorf(fogVal, fogVal, fogVal) : new Colorf();
        }

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_forcePerVertices, 12);
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.FORCEPER_UBO_SIZE);
            VulkanUniforms.writeForcePerUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat, fpFog);

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.forceper.pipeline());
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < _forcePerVertices.size()) {
                float thistex = _forcePerVertices.get(offset).texid;
                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.forceper.descriptorSetLayout());
                updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.FORCEPER_UBO_SIZE,
                        tex.view, _ctx.linearRepeatSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, _pipelines.forceper.pipelineLayout(), 0,
                        stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (3 * cnt) >= _forcePerVertices.size())
                        break;
                } while (_forcePerVertices.get(offset + (cnt * 3)).texid == thistex);

                vkCmdDraw(cmd, 3 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 3 * cnt;
            }
        }
        _forcePerVertices.clear();
    }

    @Override
    public void DoRenderBillboards_D3D() {
        resolvePathTracingToColor();
        VkCommandBuffer cmd = currentCmd();
        ensureMainRenderPass();
        setOrthoProjection(cmd, true);

        float gltexid = 0;
        RendererCamera camera = RendererCamera.current();
        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / camera.farClip();

        SortBillboards();

        for (int i = uNumBillboardsToDrawD3D - 1; i >= 0; i--) {
            RenderBillboardD3D billboard = pSortedBillboardRenderListD3D[i];
            int paletteId = billboard.paletteId;
            gltexid = billboard.texture != null
                    ? billboard.texture.renderId().value()
                    : spell_fx_renderer.effpar03.renderId().value();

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

        if (_billboardVertices.isEmpty())
            return;

        VulkanContext.AllocatedImage palette = ensurePaletteTexture();
        OpenGLShaderParams.FogUniforms noFog = new OpenGLShaderParams.FogUniforms();
        noFog.color = _fog.color;
        noFog.weakDensity = _fog.weakDensity;
        noFog.strongDensity = _fog.strongDensity;
        noFog.weakDistance = _fog.clipDistance;
        noFog.strongDistance = _fog.clipDistance;
        noFog.clipDistance = _fog.clipDistance;

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation vbo = uploadVertices(_billboardVertices, 12);
            VulkanDynamicArena.Allocation uboAlpha = _arenas[_frameIndex]
                    .allocateUniform(VulkanUniforms.BILLBOARD_UBO_SIZE);
            boolean upscaling = config.graphics.TextureUpscaling.value();
            VulkanUniforms.writeBillboardUbo(uboAlpha.bytes(), (int) uboAlpha.offset(), _projmat, _viewmat,
                    _fog, _gamma, upscaling);
            VulkanDynamicArena.Allocation uboAdd = _arenas[_frameIndex]
                    .allocateUniform(VulkanUniforms.BILLBOARD_UBO_SIZE);
            VulkanUniforms.writeBillboardUbo(uboAdd.bytes(), (int) uboAdd.offset(), _projmat, _viewmat,
                    noFog, _gamma, upscaling);

            vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));

            int offset = 0;
            while (offset < _billboardVertices.size()) {
                OpenGLShaderParams.BillboardVertex first = _billboardVertices.get(offset);
                float thistex = first.texid;
                float thisblend = first.blend;
                boolean additive = thisblend != 0.0f;

                vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                        additive ? _pipelines.billboardAdditive : _pipelines.billboardAlpha.pipeline());

                VulkanContext.AllocatedImage tex = lookupTexture((long) thistex);
                long sampler = first.paletteId != 0 ? _ctx.nearestClampSampler() : _ctx.linearClampSampler();
                VulkanDynamicArena.Allocation ubo = additive ? uboAdd : uboAlpha;
                long set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.billboardAlpha.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BILLBOARD_UBO_SIZE,
                        tex.view, sampler, palette.view, _ctx.nearestClampSampler());
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                        _pipelines.billboardAlpha.pipelineLayout(), 0, stack.longs(set), null);

                int cnt = 0;
                do {
                    cnt++;
                    if (offset + (3 * cnt) >= _billboardVertices.size())
                        break;
                } while (_billboardVertices.get(offset + (cnt * 3)).texid == thistex
                        && _billboardVertices.get(offset + (cnt * 3)).blend == thisblend
                        && (_billboardVertices.get(offset + (cnt * 3)).paletteId != 0) == (first.paletteId != 0));

                vkCmdDraw(cmd, 3 * cnt, 1, offset, 0);
                drawcalls++;
                offset += 3 * cnt;
            }
        }
        _billboardVertices.clear();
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
        _billboardVertices.add(v);
    }

    // --- Terrain, Outdoor Buildings, Indoor BSP ---

    @Override
    public void DrawOutdoorTerrain() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        VkCommandBuffer cmd = currentCmd();
        if (!_terrainBuilt)
            buildTerrain();
        if (usePt || useRt)
            _rayTracing.ensureOutdoorScene(_terrainVertices, pOutdoor);

        if (usePt) {
            ensurePtGeomRenderPass();
            _ptGeometryDirty = true;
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
            int ptFrame = _suppressJitter ? 0 : (int) (_frameNumber & 0xFF);
            int bounces = config.graphics.PathTracingBounces.value();
            rtFrameTime = (ptFrame & 0xFF) | ((bounces & 0xF) << 8) | (((flowMs >> 4) & 0xFFFFF) << 12);
        } else {
            int rtFrame = fsr3Enabled() ? (int) (_frameNumber & 0x3F) : 0;
            rtFrameTime = (rtFrame & 0xFF) | (((flowMs >> 4) & 0xFFFFFF) << 8);
        }

        try (MemoryStack stack = stackPush()) {
            VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex].allocateUniform(VulkanUniforms.TERRAIN_UBO_SIZE);
            VulkanUniforms.writeTerrainUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat,
                    RendererCamera.current().vCameraPos(), _gamma, waterAnimationFrame(), numLights,
                    config.graphics.TextureUpscaling.value(), _fog, sun, lights, rtFrameTime);

            VulkanContext.AllocatedImage arr0 = _terrainTextures[0] != null ? _terrainTextures[0] : _ctx.dummyArray2D();
            VulkanContext.AllocatedImage arr1 = _terrainTextures[1] != null ? _terrainTextures[1] : _ctx.dummyArray2D();
            long set;
            long pipeline;
            long pipeLayout;
            if (usePt) {
                set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.terrainPt.descriptorSetLayout());
                updateUbo2SamplersRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, _ctx.linearClampSampler(), arr1.view, _ctx.linearClampSampler(),
                        _rayTracing.outdoorScene());
                pipeline = config.debug.Terrain.value()
                        ? _pipelines.terrainPtWireframe : _pipelines.terrainPt.pipeline();
                pipeLayout = _pipelines.terrainPt.pipelineLayout();
            } else if (useRt) {
                set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.terrainRt.descriptorSetLayout());
                updateUbo2SamplersRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, _ctx.linearClampSampler(), arr1.view, _ctx.linearClampSampler(),
                        _rayTracing.outdoorScene());
                pipeline = config.debug.Terrain.value()
                        ? _pipelines.terrainRtWireframe : _pipelines.terrainRt.pipeline();
                pipeLayout = _pipelines.terrainRt.pipelineLayout();
            } else {
                set = _arenas[_frameIndex].allocateDescriptorSet(_pipelines.terrain.descriptorSetLayout());
                updateUbo2Samplers(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.TERRAIN_UBO_SIZE,
                        arr0.view, _ctx.linearClampSampler(), arr1.view, _ctx.linearClampSampler());
                pipeline = config.debug.Terrain.value() ? _pipelines.terrainWireframe : _pipelines.terrain.pipeline();
                pipeLayout = _pipelines.terrain.pipelineLayout();
            }

            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeLayout, 0,
                    stack.longs(set), null);
            vkCmdBindVertexBuffers(cmd, 0, stack.longs(_terrainBuffer.buffer()), stack.longs(0L));
            vkCmdDraw(cmd, _terrainVertexCount, 1, 0, 0);
            drawcalls++;
        }

        applyTerrainBloodsplats();
    }

    private void applyTerrainBloodsplats() {
        int numBloodsplats = decal_builder.bloodsplat_container.uNumBloodsplats;
        if (numBloodsplats == 0 || _terrainVertices == null)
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
                        _vertexRenderList[k].vWorldPosition = _terrainVertices[base + k].pos;

                    float worldMinZ = (float) pOutdoor.GetPolygonMinZ(_vertexRenderList, 6);
                    float worldMaxZ = (float) pOutdoor.GetPolygonMaxZ(_vertexRenderList, 6);
                    BBoxf square = new BBoxf(
                            _terrainVertices[base].pos.x(),
                            _terrainVertices[base + 1].pos.x(),
                            _terrainVertices[base + 1].pos.y(),
                            _terrainVertices[base].pos.y(),
                            worldMinZ,
                            worldMaxZ);
                    if (!square.intersectsCube(splat.pos, splat.radius))
                        continue;

                    boolean fading = pOutdoor.pTerrain.isWaterOrShoreByGrid(new Vec2i(loopx, loopy));
                    Vec3f[] normals = pOutdoor.pTerrain.normalsByGridUnsafe(new Vec2i(loopx, loopy));
                    applyTerrainTriangleBloodsplat(i, fading, normals[0],
                            Arrays.copyOfRange(_vertexRenderList, 0, 3));
                    applyTerrainTriangleBloodsplat(i, fading, normals[1],
                            Arrays.copyOfRange(_vertexRenderList, 3, 6));
                }
            }
        }
    }

    private void applyTerrainTriangleBloodsplat(int whichsplat, boolean fading, Vec3f norm,
            RenderVertexSoft[] triverts) {
        float f = norm.dot(pOutdoor.vSunlight);
        int dimmingLevel = Math.clamp((int) (20.0f - (float) Math.floor(20.0f * f + 0.5f)), 0, 31);
        DecalBuilder.TerrainSplatResult splat =
                decal_builder.ApplyBloodSplatToTerrain(fading, norm, triverts, whichsplat);
        if (decal_builder.uNumSplatsThisFace > 0) {
            decal_builder.BuildAndApplyDecals(31 - dimmingLevel, Flags.of(LocationFlag.LocationTerrain),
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
        _terrainTexSizes[0] = wtr.width();
        for (int buff = 0; buff < 7; buff++) {
            String name = String.format("HDWTR%03d", buff);
            _terrainTexMap.putIfAbsent(name, _terrainTexMap.size());
            _terrainTexLoaded[0]++;
        }

        _terrainVertices = new OpenGLShaderParams.ShaderVertex[127 * 127 * 6];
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
                _terrainVertices[base] = shaderVertex(xy, 0, 0, layer, normals[0], waterAttrib);
                _terrainVertices[base + 1] = shaderVertex(x1y1, 1, 1, layer, normals[0], waterAttrib);
                _terrainVertices[base + 2] = shaderVertex(x1y, 1, 0, layer, normals[0], waterAttrib);
                _terrainVertices[base + 3] = shaderVertex(xy, 0, 0, layer, normals[1], waterAttrib);
                _terrainVertices[base + 4] = shaderVertex(xy1, 0, 1, layer, normals[1], waterAttrib);
                _terrainVertices[base + 5] = shaderVertex(x1y1, 1, 1, layer, normals[1], waterAttrib);
            }
        }

        _terrainVertexCount = _terrainVertices.length;
        long bytes = (long) _terrainVertexCount * 10 * Float.BYTES;
        _terrainBuffer = _ctx.createBuffer(bytes, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT,
                VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT, true);
        FloatBuffer fb = MemoryUtil.memByteBuffer(_terrainBuffer.mappedAddress(), (int) bytes).asFloatBuffer();
        for (OpenGLShaderParams.ShaderVertex v : _terrainVertices)
            v.write(fb);

        for (int unit = 0; unit < 8; unit++) {
            if (_terrainTexLoaded[unit] == 0)
                continue;
            int size = _terrainTexSizes[unit];
            _terrainTextures[unit] = _ctx.createTexture2DArray(size, size, _terrainTexLoaded[unit]);
            for (Map.Entry<String, Integer> entry : _terrainTexMap.entrySet()) {
                int comb = entry.getValue();
                if (((comb & 0xFF00) >> 8) == unit) {
                    GraphicsImage tex = assets.getBitmap(entry.getKey(), entry.getKey().startsWith("generated"));
                    _ctx.uploadTexture2DArrayLayer(_terrainTextures[unit], comb & 0xFF, tex.rgba());
                }
            }
            _ctx.finishTexture2DArray(_terrainTextures[unit]);
        }
        _terrainBuilt = true;
    }

    private int terrainTextureLayer(TileData tile) {
        Integer unitlayer = _terrainTexMap.get(tile.textureName);
        if (unitlayer != null)
            return unitlayer & 0xFF;
        if (tile.textureName.equals("wtrtyl"))
            return 0;

        GraphicsImage tex = assets.getBitmap(tile.textureName, tile.flags.has(TileFlag.TILE_GENERATED_TRANSITION));
        int width = tex.width();
        int i;
        for (i = 0; i < 8; i++)
            if (_terrainTexSizes[i] == width || _terrainTexSizes[i] == 0)
                break;
        if (i == 8)
            return 0;
        if (_terrainTexSizes[i] == 0)
            _terrainTexSizes[i] = width;
        int layer = _terrainTexLoaded[i];
        if (layer >= 256)
            return 0;
        _terrainTexMap.put(tile.textureName, (i << 8) | layer);
        _terrainTexLoaded[i]++;
        return layer;
    }

    @Override
    public void DrawOutdoorBuildings() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        VkCommandBuffer cmd = currentCmd();
        if (!_outbuildBuilt)
            buildOutbuildTextures();
        if (usePt || useRt)
            _rayTracing.ensureOutdoorScene(_terrainVertices, pOutdoor);

        if (usePt) {
            ensurePtGeomRenderPass();
            _ptGeometryDirty = true;
        } else {
            ensureMainRenderPass();
        }
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        for (int i = 0; i < 16; i++)
            _outbuildVertices.get(i).clear();

        for (BSPModel model : pOutdoor.pBModels) {
            if (!Vis.IsBModelVisible(model, 256).visible())
                continue;
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.vertexIds.length < 3 || face.Invisible() || !is_face_faced_to_camera(face))
                    continue;
                if (face.IsAnimated() || face.texlayer == -1)
                    findFaceTexture(face, _outbuildTexMap);
                int attribs = faceAttribFlags(face);
                if (face.attributes.has(FaceAttribute.FACE_INDOOR_SKY))
                    attribs |= 0x400;
                addFaceVertices(_outbuildVertices.get(face.texunit), pOutdoor.vertices, face, face.texlayer, attribs);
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
                ? (_suppressJitter ? 0 : (int) (_frameNumber & 0xFF))
                : (fsr3Enabled() ? (int) (_frameNumber & 0x3F) : 0);
        int ptBounces = usePt ? config.graphics.PathTracingBounces.value() : 0;

        long pipeline = usePt
                ? (config.debug.Terrain.value() ? _pipelines.outbuildPtWireframe : _pipelines.outbuildPt.pipeline())
                : (useRt
                        ? (config.debug.Terrain.value()
                                ? _pipelines.outbuildRtWireframe : _pipelines.outbuildRt.pipeline())
                        : (config.debug.Terrain.value()
                                ? _pipelines.outbuildWireframe : _pipelines.outbuild.pipeline()));
        long pipeLayout = usePt
                ? _pipelines.outbuildPt.pipelineLayout()
                : (useRt ? _pipelines.outbuildRt.pipelineLayout() : _pipelines.outbuild.pipelineLayout());
        long setLayout = usePt
                ? _pipelines.outbuildPt.descriptorSetLayout()
                : (useRt ? _pipelines.outbuildRt.descriptorSetLayout() : _pipelines.outbuild.descriptorSetLayout());
        try (MemoryStack stack = stackPush()) {
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            for (int unit = 0; unit < 16; unit++) {
                List<OpenGLShaderParams.ShaderVertex> verts = _outbuildVertices.get(unit);
                if (verts.isEmpty())
                    continue;
                VulkanDynamicArena.Allocation vbo = uploadVertices(verts, 10);
                VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex]
                        .allocateUniform(VulkanUniforms.OUTBUILD_UBO_SIZE);
                VulkanUniforms.writeOutBuildUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat,
                        RendererCamera.current().vCameraPos(), _gamma, waterframe, flowtimer, flowtimerms,
                        unit == 0 ? 1 : 0, numLights, config.graphics.TextureUpscaling.value(), _fog, sun, lights,
                        rtFrame, ptBounces);

                VulkanContext.AllocatedImage arr = _outbuildTextures[unit] != null
                        ? _outbuildTextures[unit] : _ctx.dummyArray2D();
                long set = _arenas[_frameIndex].allocateDescriptorSet(setLayout);
                if (usePt || useRt) {
                    updateUbo1SamplerRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.OUTBUILD_UBO_SIZE,
                            arr.view, _ctx.linearRepeatSampler(), _rayTracing.outdoorScene());
                } else {
                    updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.OUTBUILD_UBO_SIZE,
                            arr.view, _ctx.linearRepeatSampler());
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
                if (face.Invisible())
                    continue;

                float f1 = face.facePlane.normal().dot(pOutdoor.vSunlight);
                int dimmingLevel = Math.clamp((int) (20.0 - Math.floor(20.0 * f1 + 0.5f)), 0, 31);

                for (int i = 0; i < face.vertexIds.length; i++)
                    _buildingSplatScratch[i].vWorldPosition = pOutdoor.vertices.get(face.vertexIds[i]);

                for (int i = 0; i < face.vertexIds.length; i++) {
                    _vertexRenderList[i] = _buildingSplatScratch[i].copy();
                    _vertexRenderList[i]._rhw =
                            (float) (1.0 / (_buildingSplatScratch[i].vWorldViewPosition.x() + 0.0000001));
                }

                decal_builder.ApplyBloodsplatDecalsToFace(face);
                if (decal_builder.uNumSplatsThisFace > 0) {
                    decal_builder.BuildAndApplyDecals(31 - dimmingLevel,
                            Flags.of(LocationFlag.LocationBuildings), face.facePlane, face.vertexIds.length,
                            _vertexRenderList, (byte) 0, -1);
                }
            }
        }
    }

    private void buildOutbuildTextures() {
        reserveWaterLayers(_outbuildTexWidths, _outbuildTexHeights, _outbuildTexLoaded, _outbuildTexMap);
        for (BSPModel model : pOutdoor.pBModels) {
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (!face.Invisible())
                    addFaceTextures(face, _outbuildTexWidths, _outbuildTexHeights, _outbuildTexLoaded,
                            _outbuildTexMap, "draw outdoor buildings");
            }
        }
        createFaceTextureArrays(_outbuildTextures, _outbuildTexWidths, _outbuildTexHeights, _outbuildTexLoaded,
                _outbuildTexMap);
        _outbuildBuilt = true;
    }

    @Override
    public void DrawIndoorFaces() {
        boolean usePt = isPathTracingActive();
        boolean useRt = isRayTracingActive();
        VkCommandBuffer cmd = currentCmd();
        if (!_bspBuilt)
            buildBspTextures();
        if (usePt || useRt)
            _rayTracing.ensureIndoorScene(pIndoor, _frameNumber);

        if (usePt) {
            ensurePtGeomRenderPass();
            _ptGeometryDirty = true;
        } else {
            ensureMainRenderPass();
        }
        set3dProjectionAndViewport(cmd);
        set3dModelView();

        BspView bsp = bspRenderer();
        for (int i = 0; i < 16; i++)
            _bspVertices.get(i).clear();

        for (int uFaceID : bsp.faceIds()) {
            BLVFace face = pIndoor.faces.get(uFaceID);
            float skymodtimex = 0;
            float skymodtimey = 0;
            if (face.Indoor_sky()) {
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
            if (face.IsAnimated() || face.texlayer == -1)
                findFaceTexture(face, _bspTexMap);

            List<OpenGLShaderParams.ShaderVertex> verts = _bspVertices.get(face.texunit);
            int first = verts.size();
            addFaceVertices(verts, pIndoor.vertices, face, face.texlayer, faceAttribFlags(face));
            if (face.Indoor_sky()) {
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
                ? (_suppressJitter ? 0 : (int) (_frameNumber & 0xFF))
                : (fsr3Enabled() ? (int) (_frameNumber & 0x3F) : 0);
        int ptBounces = usePt ? config.graphics.PathTracingBounces.value() : 0;

        long pipeline = usePt
                ? (config.debug.Terrain.value() ? _pipelines.bspPtWireframe : _pipelines.bspPt.pipeline())
                : (useRt
                        ? (config.debug.Terrain.value() ? _pipelines.bspRtWireframe : _pipelines.bspRt.pipeline())
                        : (config.debug.Terrain.value() ? _pipelines.bspWireframe : _pipelines.bsp.pipeline()));
        long pipeLayout = usePt
                ? _pipelines.bspPt.pipelineLayout()
                : (useRt ? _pipelines.bspRt.pipelineLayout() : _pipelines.bsp.pipelineLayout());
        long setLayout = usePt
                ? _pipelines.bspPt.descriptorSetLayout()
                : (useRt ? _pipelines.bspRt.descriptorSetLayout() : _pipelines.bsp.descriptorSetLayout());
        try (MemoryStack stack = stackPush()) {
            vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            for (int unit = 0; unit < 16; unit++) {
                List<OpenGLShaderParams.ShaderVertex> verts = _bspVertices.get(unit);
                if (verts.isEmpty())
                    continue;
                VulkanDynamicArena.Allocation vbo = uploadVertices(verts, 10);
                VulkanDynamicArena.Allocation ubo = _arenas[_frameIndex]
                        .allocateUniform(VulkanUniforms.BSP_UBO_SIZE);
                VulkanUniforms.writeBspUbo(ubo.bytes(), (int) ubo.offset(), _projmat, _viewmat,
                        RendererCamera.current().vCameraPos(), _gamma, waterframe, flowtimer, flowtimerms,
                        unit == 0 ? 1 : 0, numLights, config.graphics.TextureUpscaling.value(), sun, lights,
                        rtFrame, ptBounces);

                VulkanContext.AllocatedImage arr = _bspTextures[unit] != null ? _bspTextures[unit] : _ctx.dummyArray2D();
                long set = _arenas[_frameIndex].allocateDescriptorSet(setLayout);
                if (usePt || useRt) {
                    updateUbo1SamplerRt(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BSP_UBO_SIZE,
                            arr.view, _ctx.linearRepeatSampler(), _rayTracing.indoorScene());
                } else {
                    updateUbo1Sampler(stack, set, ubo.buffer(), ubo.offset(), VulkanUniforms.BSP_UBO_SIZE,
                            arr.view, _ctx.linearRepeatSampler());
                }
                vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeLayout, 0,
                        stack.longs(set), null);
                vkCmdBindVertexBuffers(cmd, 0, stack.longs(vbo.buffer()), stack.longs(vbo.offset()));
                vkCmdDraw(cmd, verts.size(), 1, 0, 0);
                drawcalls++;
            }
        }

        if (!_forcePerVertices.isEmpty()) {
            resolvePathTracingToColor();
            ensureMainRenderPass();
            setOrthoProjection(cmd, true);
            SkyBillboard.CalcSkyFrustumVec(1, 0, 0, 0, 1, 0);
            drawForcePerVerts();
            set3dProjectionAndViewport(cmd);
            set3dModelView();
        }

        applyIndoorBloodsplats(bsp, ambientLevel);
    }

    private void drawIndoorSky(int uFaceID) {
        BLVFace face = pIndoor.faces.get(uFaceID);
        if (face.vertexIds.length == 0 || face.GetTexture() == null)
            return;

        RendererCamera camera = RendererCamera.current();
        double rotToRads = (2.0 * Math.PI) / 2048.0;
        float horizonOffset = (camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / (camera.ViewPlaneDistPixels() + camera.farClip())
                + pBLVRenderParams.viewportRect.center().y();
        float v18x = (float) -Math.sin((-camera._viewPitch() + 16) * rotToRads);
        float v18z = (float) -Math.cos((camera._viewPitch() + 16) * rotToRads);
        float invViewPlaneDist = 1.0f / camera.ViewPlaneDistPixels();

        RenderVertexSoft[] originalVertices = vertexArray(50);
        for (int i = 0; i < face.vertexIds.length; i++) {
            originalVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
            originalVertices[i].u = face.textureUs[i];
            originalVertices[i].v = face.textureVs[i];
        }

        int numVertices = ClipFaceToFrustum(originalVertices, face.vertexIds.length, _vertexRenderList,
                bspRenderer().nodeFrustums()[0]);
        if (numVertices == 0)
            return;

        ViewTransformAndProject(_vertexRenderList, numVertices);

        GraphicsImage texture = face.GetTexture();
        float time = animTimer.time().realtimeSecondsFloat();
        for (int i = 0; i < numVertices; i++) {
            float xDist = invViewPlaneDist
                    * (pBLVRenderParams.viewportRect.center().x() - _vertexRenderList[i].vWorldViewProj.x());
            float yDist = invViewPlaneDist * (horizonOffset - _vertexRenderList[i].vWorldViewProj.y());
            float skyLeft = SkyBillboard.CamVecLeft_X * xDist + SkyBillboard.CamVecLeft_Z * yDist
                    + SkyBillboard.CamVecLeft_Y;
            float skyFront = SkyBillboard.CamVecFront_X * xDist + SkyBillboard.CamVecFront_Z * yDist
                    + SkyBillboard.CamVecFront_Y;
            float newX = v18x + v18z * yDist;
            float worldviewdepth = -512.0f / newX;
            _vertexRenderList[i].u = (time + (skyLeft * worldviewdepth) / 16.0f) / texture.width();
            _vertexRenderList[i].v = (time + (skyFront * worldviewdepth) / 16.0f) / texture.height();
            _vertexRenderList[i]._rhw = worldviewdepth;
        }

        drawIndoorSkyPolygon(numVertices, texture, 0);
    }

    private void drawIndoorSkyPolygon(int numVertices, GraphicsImage texture, int dimmingLevel) {
        RendererCamera camera = RendererCamera.current();
        int texid = (int) texture.renderId().value();
        Colorf tint = GetActorTintColor(dimmingLevel, 0, _vertexRenderList[0].vWorldViewPosition.x(), 1).toColorf();
        float scrspace = camera.farClip();
        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / camera.farClip();

        for (int z = 0; z < numVertices - 2; z++) {
            addIndoorSkyVertex(_vertexRenderList[0], oneon, oneof, scrspace, tint, texid);
            for (int i = 1; i < 3; i++)
                addIndoorSkyVertex(_vertexRenderList[z + i], oneon, oneof, scrspace, tint, texid);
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
            if (face.isPortal() || face.GetTexture() == null)
                continue;
            if (!contains(bsp.visibleSectorIds(), face.sectorId))
                continue;
            decal_builder.ApplyBloodsplatDecalsToFace(face);
            if (decal_builder.uNumSplatsThisFace == 0)
                continue;
            for (int i = 0; i < face.vertexIds.length; i++) {
                staticVertices[i].vWorldPosition = pIndoor.vertices.get(face.vertexIds[i]);
                staticVertices[i].u = face.textureUs[i];
                staticVertices[i].v = face.textureVs[i];
            }
            decal_builder.BuildAndApplyDecals(ambientLevel, Flags.of(LocationFlag.LocationIndoors),
                    face.facePlane, face.vertexIds.length, staticVertices, (byte) 0, face.sectorId);
        }
    }

    private void buildBspTextures() {
        reserveWaterLayers(_bspTexWidths, _bspTexHeights, _bspTexLoaded, _bspTexMap);
        for (BLVFace face : pIndoor.faces) {
            if (!face.isPortal())
                addFaceTextures(face, _bspTexWidths, _bspTexHeights, _bspTexLoaded, _bspTexMap, "draw indoor faces");
        }
        createFaceTextureArrays(_bspTextures, _bspTexWidths, _bspTexHeights, _bspTexLoaded, _bspTexMap);
        _bspBuilt = true;
    }

    private void createFaceTextureArrays(VulkanContext.AllocatedImage[] target, int[] widths, int[] heights,
            int[] loaded, Map<String, Integer> texmap) {
        for (int unit = 0; unit < 16; unit++) {
            if (loaded[unit] == 0)
                continue;
            target[unit] = _ctx.createTexture2DArray(widths[unit], heights[unit], loaded[unit]);
            for (Map.Entry<String, Integer> entry : texmap.entrySet()) {
                int comb = entry.getValue();
                if (((comb & 0xFF00) >> 8) == unit) {
                    GraphicsImage tex = assets.getBitmap(entry.getKey());
                    _ctx.uploadTexture2DArrayLayer(target[unit], comb & 0xFF, tex.rgba());
                }
            }
            _ctx.finishTexture2DArray(target[unit]);
        }
    }

    @Override
    public void ReleaseTerrain() {
        if (_rayTracing != null)
            _rayTracing.releaseOutdoor(_frameNumber);
        _terrainBuilt = false;
        _terrainTexMap.clear();
        if (_terrainBuffer != null && _ctx != null) {
            _ctx.destroyBuffer(_terrainBuffer);
            _terrainBuffer = null;
        }
        _terrainVertexCount = 0;
        for (int i = 0; i < 8; i++) {
            if (_terrainTextures[i] != null && _ctx != null) {
                _ctx.destroyImage(_terrainTextures[i]);
                _terrainTextures[i] = null;
            }
            _terrainTexLoaded[i] = 0;
            _terrainTexSizes[i] = 0;
        }

        _outbuildBuilt = false;
        _outbuildTexMap.clear();
        for (int i = 0; i < 16; i++) {
            if (_outbuildTextures[i] != null && _ctx != null) {
                _ctx.destroyImage(_outbuildTextures[i]);
                _outbuildTextures[i] = null;
            }
            _outbuildTexLoaded[i] = 0;
            _outbuildTexWidths[i] = 0;
            _outbuildTexHeights[i] = 0;
            _outbuildVertices.get(i).clear();
        }
    }

    @Override
    public void ReleaseBSP() {
        if (_rayTracing != null)
            _rayTracing.releaseIndoor(_frameNumber);
        _bspBuilt = false;
        _bspTexMap.clear();
        for (int i = 0; i < 16; i++) {
            if (_bspTextures[i] != null && _ctx != null) {
                _ctx.destroyImage(_bspTextures[i]);
                _bspTextures[i] = null;
            }
            _bspTexLoaded[i] = 0;
            _bspTexWidths[i] = 0;
            _bspTexHeights[i] = 0;
            _bspVertices.get(i).clear();
        }
    }

    private void setFogParameters() {
        boolean outdoorFog = config.graphics.Fog.value() && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        float farClip = RendererCamera.current().farClip();
        if (outdoorFog) {
            Color fogcol = OutdoorLocation.GetLevelFogColor();
            if (!fogcol.equals(new Color())) {
                _fog.weakDensity = 0.25f;
                _fog.strongDensity = 0.85f;
                _fog.weakDistance = pOutdoor.weather.fogWeakDistance;
                _fog.strongDistance = pOutdoor.weather.fogStrongDistance;
                _fog.clipDistance = farClip;
                _fog.color = fogcol.toColorf();
            } else {
                _fog.weakDensity = 0.0f;
                _fog.strongDensity = 0.0f;
                _fog.weakDistance = farClip * config.graphics.FogDepthRatio.value();
                _fog.strongDistance = farClip * (1.0f + config.graphics.FogDepthRatio.value()) * 0.5f;
                _fog.clipDistance = farClip;
                Color uTint = GetActorTintColor(31, 0, _fog.clipDistance, 1);
                _fog.color = uTint.toColorf();
            }
        } else {
            _fog.weakDensity = 0.0f;
            _fog.strongDensity = 0.0f;
            _fog.weakDistance = farClip;
            _fog.strongDistance = farClip;
            _fog.clipDistance = farClip;
            _fog.color = new Colorf();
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
