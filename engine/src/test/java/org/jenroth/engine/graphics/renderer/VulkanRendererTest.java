package org.jenroth.engine.graphics.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorBuff;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.library.color.Color;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.image.Palette;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

class VulkanRendererTest {
    private static final int SPIRV_MAGIC = 0x07230203;
    private static final List<String> ALL_SHADERS = List.of(
            "terrain.vert.spv", "terrain.frag.spv", "terrain_rt.frag.spv", "terrain_pt.frag.spv",
            "outbuild.vert.spv", "outbuild.frag.spv", "outbuild_rt.frag.spv", "outbuild_pt.frag.spv",
            "bsp.vert.spv", "bsp.frag.spv", "bsp_rt.frag.spv", "bsp_pt.frag.spv",
            "decal.vert.spv", "decal.frag.spv",
            "forceper.vert.spv", "forceper.frag.spv",
            "billboard.vert.spv", "billboard.frag.spv",
            "twod.vert.spv", "twod.frag.spv",
            "text.vert.spv", "text.frag.spv",
            "lines.vert.spv", "lines.frag.spv",
            "fullscreen.vert.spv",
            "fsr_taa.frag.spv", "svgf_temporal.frag.spv", "svgf_atrous.frag.spv", "svgf_composite.frag.spv",
            "fsr_rcas.frag.spv",
            "imgui.vert.spv", "imgui.frag.spv");

    @Test
    void vulkanIsDefaultRendererAndFsr3NativeAAIsEnabled() {
        GameConfig config = new GameConfig();

        assertEquals(RendererType.RENDERER_VULKAN, config.graphics.Renderer.value());
        assertEquals("Vulkan", RendererType.SERIALIZER.serialize(RendererType.RENDERER_VULKAN));
        assertEquals(RendererType.RENDERER_VULKAN, RendererType.SERIALIZER.deserialize("vulkan"));
        assertTrue(config.graphics.Fsr3NativeAA.value());
        assertEquals(0.5f, config.graphics.Fsr3Sharpness.value());
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_GPU, config.graphics.TextureUpscaling.value());
        config.graphics.TextureUpscaling.setValue(TextureUpscalingMode.TEXTURE_UPSCALING_OFF);
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_OFF, config.graphics.TextureUpscaling.value());
        config.graphics.TextureUpscaling.setValue(TextureUpscalingMode.TEXTURE_UPSCALING_JSCYL);
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_JSCYL, config.graphics.TextureUpscaling.value());
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_GPU,
                TextureUpscalingMode.SERIALIZER.tryDeserialize("true").orElseThrow());
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_OFF,
                TextureUpscalingMode.SERIALIZER.tryDeserialize("false").orElseThrow());
        assertEquals(TextureUpscalingMode.TEXTURE_UPSCALING_JSCYL,
                TextureUpscalingMode.SERIALIZER.tryDeserialize("jscyl").orElseThrow());
        assertTrue(config.graphics.JscylVulkan.value());
        config.graphics.TextureUpscaling.setValue(TextureUpscalingMode.TEXTURE_UPSCALING_GPU);

        assertEquals(false, config.graphics.RayTracing.value());
        config.graphics.RayTracing.setValue(true);
        assertTrue(config.graphics.RayTracing.value());
        config.graphics.RayTracing.setValue(false);

        assertEquals(false, config.graphics.PathTracing.value());
        config.graphics.PathTracing.setValue(true);
        assertTrue(config.graphics.PathTracing.value());
        config.graphics.PathTracing.setValue(false);
        assertEquals(3, config.graphics.PathTracingBounces.value());
        config.graphics.PathTracingBounces.setValue(0);
        assertEquals(1, config.graphics.PathTracingBounces.value());
        config.graphics.PathTracingBounces.setValue(99);
        assertEquals(6, config.graphics.PathTracingBounces.value());
        config.graphics.PathTracingBounces.setValue(3);

        assertTrue(config.graphics.PathTracingDenoise.value());
        config.graphics.PathTracingDenoise.setValue(false);
        assertEquals(false, config.graphics.PathTracingDenoise.value());
        config.graphics.PathTracingDenoise.setValue(true);

        config.graphics.Fsr3Sharpness.setValue(-1.0f);
        assertEquals(0.0f, config.graphics.Fsr3Sharpness.value());
        config.graphics.Fsr3Sharpness.setValue(2.0f);
        assertEquals(1.0f, config.graphics.Fsr3Sharpness.value());
    }

    @Test
    void rendererFactoryCreatesVulkanRenderer() {
        GameConfig config = new GameConfig();
        Renderer renderer = RendererFactory.createRenderer(RendererType.RENDERER_VULKAN, config,
                new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()), new Vis());
        try {
            assertInstanceOf(VulkanRenderer.class, renderer);
        } finally {
            renderer.close();
        }
    }

    @Test
    void allSpirvShadersLoadWithValidMagicNumber() throws IOException {
        for (String shader : ALL_SHADERS) {
            String path = "/shaders/vulkan/" + shader;
            try (InputStream in = VulkanRendererTest.class.getResourceAsStream(path)) {
                assertNotNull(in, "Missing SPIR-V resource: " + path);
                byte[] bytes = in.readAllBytes();
                assertTrue(bytes.length >= 20 && bytes.length % 4 == 0, "Invalid SPIR-V size for " + path);
                int magic = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt(0);
                assertEquals(SPIRV_MAGIC, magic, "Invalid SPIR-V magic in " + path);
            }
        }
    }

    @Test
    void uniformBufferLayoutsMatchStd140Sizes() {
        assertEquals(128, VulkanUniforms.MATRIX_UBO_SIZE);
        assertEquals(144, VulkanUniforms.TWOD_UBO_SIZE);
        assertEquals(1536, VulkanUniforms.TERRAIN_UBO_SIZE);
        assertEquals(1552, VulkanUniforms.OUTBUILD_UBO_SIZE);
        assertEquals(2800, VulkanUniforms.BSP_UBO_SIZE);
        assertEquals(176, VulkanUniforms.DECAL_UBO_SIZE);
        assertEquals(160, VulkanUniforms.FORCEPER_UBO_SIZE);
        assertEquals(176, VulkanUniforms.BILLBOARD_UBO_SIZE);
        assertEquals(112, VulkanUniforms.TAA_UBO_SIZE);
        assertEquals(16, VulkanUniforms.RCAS_UBO_SIZE);
        assertEquals(32, VulkanUniforms.SVGF_ATROUS_UBO_SIZE);
        assertEquals(16, VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE);

        ByteBuffer buf = ByteBuffer.allocate(VulkanUniforms.TERRAIN_UBO_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        OpenGLShaderParams.FogUniforms fog = new OpenGLShaderParams.FogUniforms();
        fog.color = new Colorf(0.1f, 0.2f, 0.3f);
        fog.weakDensity = 0.4f;
        fog.strongDensity = 0.8f;
        fog.weakDistance = 100.0f;
        fog.strongDistance = 200.0f;
        fog.clipDistance = 300.0f;

        OpenGLShaderParams.SunLightUniform sun = new OpenGLShaderParams.SunLightUniform();
        sun.direction = new Vec3f(1.0f, 2.0f, 3.0f);
        OpenGLShaderParams.PointLightUniform[] lights = {new OpenGLShaderParams.PointLightUniform()};
        lights[0].type = 2.0f;
        lights[0].radius = 500.0f;

        VulkanUniforms.writeTerrainUbo(buf, 0, new Matrix4f(), new Matrix4f(), new Vec3f(4, 5, 6),
                1.25f, 3, 1, true, fog, sun, lights, 0x1234);
        assertEquals(4.0f, buf.getFloat(128));
        assertEquals(1.25f, buf.getFloat(140));
        assertEquals(3, buf.getInt(144));
        assertEquals(1, buf.getInt(148));
        assertEquals(1, buf.getInt(152));
        assertEquals(0x1234, buf.getInt(156));
        assertEquals(0.4f, buf.getFloat(172)); // fog.colorWeak.a
        assertEquals(300.0f, buf.getFloat(188)); // fog.densitiesDistances.w
        assertEquals(2.0f, buf.getFloat(256 + 12)); // pointLights[0].posType.w
        assertEquals(500.0f, buf.getFloat(256 + 28)); // pointLights[0].ambientRadius.w

        ByteBuffer outBuf = ByteBuffer.allocate(VulkanUniforms.OUTBUILD_UBO_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        VulkanUniforms.writeOutBuildUbo(outBuf, 0, new Matrix4f(), new Matrix4f(), new Vec3f(1, 2, 3),
                1.0f, 0, 1, 2, 1, 0, true, fog, sun, lights, 7, 4);
        assertEquals(7, outBuf.getInt(168)); // counts.z = rtFrame
        assertEquals(4, outBuf.getInt(172)); // counts.w = ptBounces

        ByteBuffer bspBuf = ByteBuffer.allocate(VulkanUniforms.BSP_UBO_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        VulkanUniforms.writeBspUbo(bspBuf, 0, new Matrix4f(), new Matrix4f(), new Vec3f(1, 2, 3),
                1.0f, 0, 1, 2, 1, 0, true, sun, lights, 11, 5);
        assertEquals(11, bspBuf.getInt(168)); // counts.z = rtFrame
        assertEquals(5, bspBuf.getInt(172)); // counts.w = ptBounces

        ByteBuffer atrousBuf = ByteBuffer.allocate(VulkanUniforms.SVGF_ATROUS_UBO_SIZE)
                .order(ByteOrder.LITTLE_ENDIAN);
        VulkanUniforms.writeSvgfAtrousUbo(atrousBuf, 0, 0.1f, 0.2f, 0.7f, 0.6f, 0.001f, 0.002f, 4, 4.0f);
        assertEquals(0.1f, atrousBuf.getFloat(0));
        assertEquals(4.0f, atrousBuf.getFloat(24)); // stepSize
        assertEquals(4.0f, atrousBuf.getFloat(28)); // sigmaL

        ByteBuffer compBuf = ByteBuffer.allocate(VulkanUniforms.SVGF_COMPOSITE_UBO_SIZE)
                .order(ByteOrder.LITTLE_ENDIAN);
        VulkanUniforms.writeSvgfCompositeUbo(compBuf, 0, new Colorf(0.2f, 0.3f, 0.4f), 1.1f);
        assertEquals(0.2f, compBuf.getFloat(0));
        assertEquals(1.1f, compBuf.getFloat(12));
    }

    @Test
    void haltonJitterStaysWithinHalfPixelAndShiftsNdcConsistently() {
        assertEquals(0.5f, VulkanUniforms.halton(1, 2));
        assertEquals(0.25f, VulkanUniforms.halton(2, 2));
        assertEquals(0.75f, VulkanUniforms.halton(3, 2));
        assertEquals(1.0f / 3.0f, VulkanUniforms.halton(1, 3), 1e-6f);

        for (int i = 0; i < VulkanUniforms.HALTON_SEQUENCE_LENGTH; i++) {
            float jx = VulkanUniforms.jitterOffsetX(i);
            float jy = VulkanUniforms.jitterOffsetY(i);
            assertTrue(jx >= -0.5f && jx <= 0.5f);
            assertTrue(jy >= -0.5f && jy <= 0.5f);
        }

        // Verify perspective and ortho jitter shift NDC by identical amounts and preserve z.
        Matrix4f persp = new Matrix4f().setPerspective((float) Math.toRadians(60), 4.0f / 3.0f, 1.0f, 100.0f, true);
        Matrix4f perspJ = new Matrix4f(persp);
        VulkanUniforms.applyPerspectiveJitter(perspJ, 0.25f, -0.25f, 1280, 960);

        Vector4f pBase = new Vector4f(0.0f, 0.0f, -10.0f, 1.0f).mul(persp);
        Vector4f pJit = new Vector4f(0.0f, 0.0f, -10.0f, 1.0f).mul(perspJ);
        assertEquals(pBase.z / pBase.w, pJit.z / pJit.w, 1e-6f);
        assertNotEquals(pBase.x / pBase.w, pJit.x / pJit.w);
        assertEquals((2.0f * 0.25f) / 1280.0f, (pJit.x / pJit.w) - (pBase.x / pBase.w), 1e-6f);
        assertEquals((-2.0f * -0.25f) / 960.0f, (pJit.y / pJit.w) - (pBase.y / pBase.w), 1e-6f);

        Matrix4f ortho = new Matrix4f().setOrtho(0, 640, 480, 0, -1, 1, true);
        Matrix4f orthoJ = new Matrix4f(ortho);
        VulkanUniforms.applyOrthoJitter(orthoJ, 0.25f, -0.25f, 1280, 960);
        Vector4f oBase = new Vector4f(320.0f, 240.0f, 0.0f, 1.0f).mul(ortho);
        Vector4f oJit = new Vector4f(320.0f, 240.0f, 0.0f, 1.0f).mul(orthoJ);
        assertEquals(oBase.z / oBase.w, oJit.z / oJit.w, 1e-6f);
        assertEquals((2.0f * 0.25f) / 1280.0f, (oJit.x / oJit.w) - (oBase.x / oBase.w), 1e-6f);
        assertEquals((-2.0f * -0.25f) / 960.0f, (oJit.y / oJit.w) - (oBase.y / oBase.w), 1e-6f);
    }

    @Test
    void currToPrevReprojectsStaticAndMovingCamerasAccurately() {
        Matrix4f proj = new Matrix4f().setPerspective((float) Math.toRadians(60), 4.0f / 3.0f, 1.0f, 16000.0f, true);
        Matrix4f prevView = new Matrix4f().setLookAtLH(100.0f, 200.0f, 50.0f, 101.0f, 200.0f, 50.0f, 0.0f, 0.0f, 1.0f);
        Matrix4f prevVP = new Matrix4f(proj).mul(prevView);

        Matrix4f staticMat = VulkanUniforms.computeCurrToPrev(prevVP, prevVP, new Matrix4f());
        assertTrue(staticMat.equals(new Matrix4f().identity(), 1e-6f));

        Matrix4f currView = new Matrix4f().setLookAtLH(104.0f, 202.0f, 50.0f, 105.0f, 202.5f, 49.8f, 0.0f, 0.0f, 1.0f);
        Matrix4f currVP = new Matrix4f(proj).mul(currView);
        Matrix4f currToPrev = VulkanUniforms.computeCurrToPrev(currVP, prevVP, new Matrix4f());

        Vector4f world = new Vector4f(300.0f, 220.0f, 48.0f, 1.0f);
        Vector4f currClip = new Vector4f(world).mul(currVP);
        Vector4f currNdc = new Vector4f(currClip.x / currClip.w, currClip.y / currClip.w, currClip.z / currClip.w, 1.0f);
        Vector4f reprojected = new Vector4f(currNdc).mul(currToPrev);
        Vector4f expected = new Vector4f(world).mul(prevVP);

        assertEquals(expected.x / expected.w, reprojected.x / reprojected.w, 1e-4f);
        assertEquals(expected.y / expected.w, reprojected.y / reprojected.w, 1e-4f);
        assertEquals(expected.z / expected.w, reprojected.z / reprojected.w, 1e-4f);
    }

    @Test
    void writeVerticesUsesNativeLittleEndianOrderAfterDuplicate() {
        ByteBuffer target = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder());
        List<OpenGLShaderParams.TwoDVertex> verts = List.of(
                new OpenGLShaderParams.TwoDVertex(new Vec3f(123.5f, 456.25f, 0.0f), new Vec2f(0.25f, 0.75f),
                        new Colorf(1.0f, 0.5f, 0.25f, 1.0f), 7.0f, 3.0f));
        VulkanRenderer.writeVerticesToBuffer(target, 0, verts, 11);

        ByteBuffer raw = target.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(Float.floatToRawIntBits(123.5f), raw.getInt(0));
        assertEquals(Float.floatToRawIntBits(456.25f), raw.getInt(4));
        assertEquals(Float.floatToRawIntBits(0.25f), raw.getInt(12));
        assertEquals(Float.floatToRawIntBits(3.0f), raw.getInt(40));
    }

    @Test
    void topDownRectScalingMatchesFramebufferBounds() {
        Recti vp = OpenGLRenderer.scaleToTopDownRect(new Recti(8, 8, 461, 345),
                new Sizei(640, 480), new Sizei(1280, 960));
        assertEquals(new Recti(16, 16, 922, 690), vp);

        Recti vp1080 = OpenGLRenderer.scaleToTopDownRect(new Recti(8, 8, 461, 345),
                new Sizei(640, 480), new Sizei(1440, 1080));
        assertEquals(new Recti(18, 18, 1037, 776), vp1080);
    }

    @Test
    void liveVulkanDrawsQuadAndScreenshot() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);

            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();

            renderer.beginScene2D();
            renderer.resetUIClipRect();
            renderer.clearTarget();
            Color green = new Color(0, 255, 0);
            renderer.fillRect(new Recti(10, 20, 30, 40), green);
            renderer.drawTwodVerts();

            RgbaImage screen = renderer.makeFullScreenshot();
            assertEquals(new Sizei(1280, 960), screen.size());
            assertEquals(green, screen.get(40, 60));
            assertEquals(new Color(0, 0, 0, 0), screen.get(0, 0));
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void liveVulkanRayTracingBuildsAccelerationStructures() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);

            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.RayTracing.setValue(true);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();
            assumeTrue(renderer.isRayTracingSupported(), "GPU/driver does not support VK_KHR_ray_query");

            assertTrue(renderer.isRayTracingActive());
            VulkanRayTracing rt = renderer.rayTracing();
            assertNotNull(rt);

            // Receiver floor triangle + floating occluder triangle.
            float[] positions = {
                -100.0f, -100.0f, 0.0f, 100.0f, -100.0f, 0.0f, 0.0f, 100.0f, 0.0f,
                -20.0f, -20.0f, 50.0f, 20.0f, -20.0f, 50.0f, 0.0f, 20.0f, 50.0f
            };
            float[] normals = {
                0.0f, 0.0f, 1.0f,
                0.0f, 0.0f, -1.0f
            };
            float[] albedos = {
                0.5f, 0.6f, 0.4f,
                0.8f, 0.3f, 0.2f
            };
            VulkanRayTracing.SceneHandle scene = rt.buildTestScene(positions, normals, albedos);
            assertNotEquals(0L, scene.tlasHandle());
            assertNotEquals(0L, scene.triBuffer());
            assertEquals(64L, scene.triBufferSize());

            renderer.beginScene2D();
            renderer.resetUIClipRect();
            renderer.clearTarget();
            Color blue = new Color(0, 128, 255);
            renderer.fillRect(new Recti(10, 20, 30, 40), blue);
            renderer.drawTwodVerts();

            RgbaImage screen = renderer.makeFullScreenshot();
            assertEquals(blue, screen.get(40, 60));
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void liveVulkanPathTracingBuildsAndTakesPrecedence() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);

            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.RayTracing.setValue(true);
            config.graphics.PathTracing.setValue(true);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();
            assumeTrue(renderer.isRayTracingSupported(), "GPU/driver does not support VK_KHR_ray_query");

            assertTrue(renderer.isPathTracingActive());
            assertEquals(false, renderer.isRayTracingActive());

            VulkanRayTracing rt = renderer.rayTracing();
            assertNotNull(rt);
            float[] positions = {
                -100.0f, -100.0f, 0.0f, 100.0f, -100.0f, 0.0f, 0.0f, 100.0f, 0.0f,
                -20.0f, -20.0f, 50.0f, 20.0f, -20.0f, 50.0f, 0.0f, 20.0f, 50.0f
            };
            float[] normals = {0.0f, 0.0f, 1.0f, 0.0f, 0.0f, -1.0f};
            float[] albedos = {0.5f, 0.6f, 0.4f, 0.8f, 0.3f, 0.2f};
            VulkanRayTracing.SceneHandle scene = rt.buildTestScene(positions, normals, albedos);
            assertNotEquals(0L, scene.tlasHandle());
            assertNotEquals(0L, scene.triBuffer());
            assertEquals(64L, scene.triBufferSize());

            renderer.beginScene2D();
            renderer.resetUIClipRect();
            renderer.clearTarget();
            Color amber = new Color(255, 160, 32);
            renderer.fillRect(new Recti(10, 20, 30, 40), amber);
            renderer.drawTwodVerts();

            RgbaImage screen = renderer.makeFullScreenshot();
            assertEquals(amber, screen.get(40, 60));
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void actorShadowProxyFiltersStatesAndAppliesScaling() {
        VulkanRayTracing.ProxyMesh mesh = VulkanRayTracing.buildActorProxyMesh();
        assertEquals(100, mesh.triangleCount());
        assertEquals(mesh.triangleCount() * 9, mesh.positions().length);
        assertEquals(mesh.triangleCount() * 3, mesh.normals().length);
        for (int i = 0; i < mesh.triangleCount(); i++) {
            float nx = mesh.normals()[i * 3];
            float ny = mesh.normals()[i * 3 + 1];
            float nz = mesh.normals()[i * 3 + 2];
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            assertEquals(1.0f, len, 1e-4f);
            for (int v = 0; v < 3; v++) {
                float z = mesh.positions()[i * 9 + v * 3 + 2];
                assertTrue(z >= 0.02f - 1e-5f && z <= 1.0f + 1e-5f, "z out of range: " + z);
            }
        }

        Actor npc = new Actor();
        npc.aiState = AIState.Standing;
        npc.pos = new Vec3f(10.0f, 20.0f, 30.0f);
        npc.radius = 24;
        npc.height = 100;

        Actor enemy = new Actor();
        enemy.aiState = AIState.Pursuing;
        enemy.pos = new Vec3f(50.0f, 60.0f, 0.0f);
        enemy.radius = 30;
        enemy.height = 120;
        enemy.buffs.get(ActorBuff.ACTOR_BUFF_SHRINK).power = 2;
        enemy.buffs.get(ActorBuff.ACTOR_BUFF_SHRINK).expireTime =
                org.jenroth.core.time.Time.fromTicks(1000);

        Actor dead = new Actor();
        dead.aiState = AIState.Dead;
        dead.pos = new Vec3f(0.0f, 0.0f, 0.0f);
        dead.radius = 20;
        dead.height = 100;

        Actor dying = new Actor();
        dying.aiState = AIState.Dying;
        dying.pos = new Vec3f(5.0f, 5.0f, 5.0f);
        dying.radius = 20;
        dying.height = 100;
        dying.currentActionLength = Duration.fromTicks(100);
        dying.currentActionTime = Duration.fromTicks(50);

        Actor removed = new Actor();
        removed.aiState = AIState.Removed;
        Actor disabled = new Actor();
        disabled.aiState = AIState.Disabled;
        Actor materializing = new Actor();
        materializing.aiState = AIState.Materializing;

        List<VulkanRayTracing.ActorShadowProxy> proxies = VulkanRayTracing.collectActorShadowProxies(
                List.of(npc, enemy, dead, dying, removed, disabled, materializing));
        assertEquals(4, proxies.size());

        // NPC (Standing)
        assertEquals(10.0f, proxies.get(0).x());
        assertEquals(24.0f, proxies.get(0).radius());
        assertEquals(100.0f, proxies.get(0).height());

        // Enemy (Pursuing + Shrink power 2)
        assertEquals(15.0f, proxies.get(1).radius(), 1e-4f);
        assertEquals(60.0f, proxies.get(1).height(), 1e-4f);

        // Dead corpse
        assertEquals(22.0f, proxies.get(2).radius(), 1e-4f);
        assertEquals(14.0f, proxies.get(2).height(), 1e-4f);

        // Dying at 50%
        assertEquals(21.0f, proxies.get(3).radius(), 1e-4f);
        assertEquals(57.0f, proxies.get(3).height(), 1e-4f);

        long h1 = VulkanRayTracing.computeActorHash(proxies);
        assertEquals(h1, VulkanRayTracing.computeActorHash(proxies));
        npc.pos = new Vec3f(11.0f, 20.0f, 30.0f);
        long h2 = VulkanRayTracing.computeActorHash(
                VulkanRayTracing.collectActorShadowProxies(List.of(npc, enemy, dead, dying)));
        assertNotEquals(h1, h2);
    }

    @Test
    void liveVulkanActorShadowProxyTlasBuilds() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);

            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.RayTracing.setValue(true);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();
            assumeTrue(renderer.isRayTracingSupported(), "GPU/driver does not support VK_KHR_ray_query");

            Actor npc = new Actor();
            npc.aiState = AIState.Standing;
            npc.pos = new Vec3f(0.0f, 0.0f, 0.0f);
            npc.radius = 28;
            npc.height = 110;

            Actor enemy = new Actor();
            enemy.aiState = AIState.Pursuing;
            enemy.pos = new Vec3f(80.0f, 40.0f, 0.0f);
            enemy.radius = 36;
            enemy.height = 130;

            float[] positions = {
                -200.0f, -200.0f, 0.0f, 200.0f, -200.0f, 0.0f, 0.0f, 200.0f, 0.0f
            };
            float[] normals = {0.0f, 0.0f, 1.0f};
            float[] albedos = {0.5f, 0.6f, 0.4f};

            VulkanRayTracing rt = renderer.rayTracing();
            VulkanRayTracing.SceneHandle scene = rt.buildTestSceneWithActors(
                    positions, normals, albedos, List.of(npc, enemy));
            assertNotEquals(0L, scene.tlasHandle());
            assertNotEquals(0L, scene.triBuffer());
            assertEquals((1 + 100) * 32L, scene.triBufferSize());
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void widescreenConfigDefaultsToAnchoredHudAndParsesAliases() {
        GameConfig config = new GameConfig();
        assertEquals(WidescreenMode.WIDESCREEN_ANCHORED_HUD, config.graphics.WidescreenMode.value());

        assertEquals(WidescreenMode.WIDESCREEN_CLASSIC_4_3, WidescreenMode.SERIALIZER.tryDeserialize("classic").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_CLASSIC_4_3, WidescreenMode.SERIALIZER.tryDeserialize("4:3").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_CLASSIC_4_3, WidescreenMode.SERIALIZER.tryDeserialize("off").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_ANCHORED_HUD, WidescreenMode.SERIALIZER.tryDeserialize("anchored_hud").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_ANCHORED_HUD, WidescreenMode.SERIALIZER.tryDeserialize("1a").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_ANCHORED_HUD, WidescreenMode.SERIALIZER.tryDeserialize("native").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_FLOATING_HUD, WidescreenMode.SERIALIZER.tryDeserialize("floating_hud").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_FLOATING_HUD, WidescreenMode.SERIALIZER.tryDeserialize("1b").orElseThrow());
        assertEquals(WidescreenMode.WIDESCREEN_FLOATING_HUD, WidescreenMode.SERIALIZER.tryDeserialize("minimal").orElseThrow());
    }

    @Test
    void widescreenLayoutAndHorPlusCameraMath() {
        // 4:3 preserves exact vanilla 640x480 logical size in all modes.
        assertEquals(new Sizei(640, 480), BaseRenderer.computeLogicalRenderSize(
                new Sizei(1280, 960), 640, 480, 2, WidescreenMode.WIDESCREEN_ANCHORED_HUD));
        assertEquals(new Sizei(640, 480), BaseRenderer.computeLogicalRenderSize(
                new Sizei(1280, 720), 640, 480, 2, WidescreenMode.WIDESCREEN_CLASSIC_4_3));

        // 16:9 expands logical width while keeping height 480.
        Sizei wide = BaseRenderer.computeLogicalRenderSize(
                new Sizei(1280, 720), 640, 480, 2, WidescreenMode.WIDESCREEN_ANCHORED_HUD);
        assertEquals(new Sizei(853, 480), wide);
        assertEquals(new Sizei(1280, 720), BaseRenderer.computeLogicalRenderSize(
                new Sizei(1280, 720), 640, 480, 0, WidescreenMode.WIDESCREEN_ANCHORED_HUD));

        // Viewports & HUD layouts.
        assertEquals(new Recti(8, 8, 461, 345),
                BaseRenderer.computeViewport(new Sizei(640, 480), WidescreenMode.WIDESCREEN_CLASSIC_4_3, 8, 8, 172, 128));
        assertEquals(new Recti(8, 8, 674, 345),
                BaseRenderer.computeViewport(wide, WidescreenMode.WIDESCREEN_ANCHORED_HUD, 8, 8, 172, 128));
        assertEquals(new Recti(0, 0, 853, 480),
                BaseRenderer.computeViewport(wide, WidescreenMode.WIDESCREEN_FLOATING_HUD, 8, 8, 172, 128));

        assertEquals(HudLayout.CLASSIC,
                BaseRenderer.computeHudLayout(new Sizei(640, 480), WidescreenMode.WIDESCREEN_ANCHORED_HUD));
        assertEquals(new HudLayout(true, false, 213, 106, 681),
                BaseRenderer.computeHudLayout(wide, WidescreenMode.WIDESCREEN_ANCHORED_HUD));
        assertEquals(new HudLayout(true, true, 213, 106, 681),
                BaseRenderer.computeHudLayout(wide, WidescreenMode.WIDESCREEN_FLOATING_HUD));

        // Hor+ keeps vertical focal distance equal to vanilla 461x345 viewport height ratio.
        float fovRad = (float) Math.toRadians(75.0);
        float vanillaDist = org.jenroth.engine.graphics.Camera3D.computeViewPlaneDist(461, 345, fovRad, false);
        float wide1aDist = org.jenroth.engine.graphics.Camera3D.computeViewPlaneDist(674, 345, fovRad, true);
        float wide1bDist = org.jenroth.engine.graphics.Camera3D.computeViewPlaneDist(853, 480, fovRad, true);
        assertEquals(vanillaDist, wide1aDist, 1e-3f);
        assertEquals(vanillaDist * (480.0f / 345.0f), wide1bDist, 1e-2f);
    }

    @Test
    void liveVulkanWidescreenModesRenderAtNativeAspect() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        org.jenroth.gui.ScreenType prevScreen = org.jenroth.gui.GUIWindow.current_screen_type;
        org.jenroth.gui.MenuType prevMenu = org.jenroth.gui.GUIWindow.getCurrentMenuID();
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);
            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 720));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.WidescreenMode.setValue(WidescreenMode.WIDESCREEN_ANCHORED_HUD);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_GAME;
            org.jenroth.gui.GUIWindow.setCurrentMenuID(org.jenroth.gui.MenuType.MENU_NONE);

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();

            assertEquals(new Sizei(853, 480), renderer.getRenderDimensions());
            assertEquals(new Recti(8, 8, 674, 345), org.jenroth.engine.graphics.Viewport.pViewport);
            assertTrue(renderer.isWidescreenActive());
            assertEquals(0, renderer.activeUiOffsetX());

            // Switching to a static 4:3 screen centers the 640x480 UI inside 853x480.
            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_OPTIONS;
            assertEquals(106, renderer.activeUiOffsetX());
            assertEquals(new Sizei(640, 480), renderer.getUiDimensions());
            assertEquals(new Sizei(640, 480), renderer.getClassicDimensions());
            assertEquals(HudLayout.CLASSIC, renderer.hudLayout());

            // NPC dialogue / house screens clamp pViewport to classic 4:3 and offset screenViewport.
            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_NPC_DIALOGUE;
            renderer.syncViewport();
            assertEquals(new Recti(8, 8, 461, 345), org.jenroth.engine.graphics.Viewport.pViewport);
            assertEquals(new Recti(114, 8, 461, 345), renderer.screenViewport());

            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_HOUSE;
            renderer.syncViewport();
            assertEquals(new Recti(8, 8, 461, 345), org.jenroth.engine.graphics.Viewport.pViewport);
            assertEquals(new Recti(114, 8, 461, 345), renderer.screenViewport());

            // Constructing a 4:3 GUIWindow normalizes frameRect to 640x480 and sets classic pViewport;
            // closing it after returning to SCREEN_GAME restores the widescreen viewport.
            org.jenroth.gui.GUIWindow dlg = new org.jenroth.gui.GUIWindow(
                    org.jenroth.gui.WindowType.WINDOW_DIALOGUE,
                    new org.jenroth.library.geometry.Vec2i(0, 0), renderer.getRenderDimensions());
            assertEquals(new Recti(0, 0, 640, 480), dlg.frameRect);
            assertEquals(new Recti(8, 8, 461, 345), org.jenroth.engine.graphics.Viewport.pViewport);
            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_GAME;
            dlg.close();
            assertEquals(new Recti(8, 8, 674, 345), org.jenroth.engine.graphics.Viewport.pViewport);

            // Render a frame in 1a and verify full 1280x720 screenshot & pixel color.
            renderer.beginScene2D();
            renderer.resetUIClipRect();
            renderer.fillRect(new Recti(0, 0, 853, 480), new Color(0, 200, 0, 255));
            renderer.drawTwodVerts();
            RgbaImage img1a = renderer.readScreenPixels();
            assertEquals(1280, img1a.width());
            assertEquals(720, img1a.height());
            assertEquals(new Color(0, 200, 0, 255), img1a.get(1200, 360));

            // Switch to 1b at runtime and verify reinit expands viewport to full 853x480.
            config.graphics.WidescreenMode.setValue(WidescreenMode.WIDESCREEN_FLOATING_HUD);
            renderer.beginScene2D();
            assertEquals(new Recti(0, 0, 853, 480), org.jenroth.engine.graphics.Viewport.pViewport);
            assertTrue(renderer.hudLayout().floating());
            renderer.resetUIClipRect();
            renderer.fillRect(new Recti(0, 0, 853, 480), new Color(0, 120, 220, 255));
            renderer.drawTwodVerts();
            RgbaImage img1b = renderer.readScreenPixels();
            assertEquals(1280, img1b.width());
            assertEquals(720, img1b.height());
            assertEquals(new Color(0, 120, 220, 255), img1b.get(1200, 360));
        } finally {
            org.jenroth.gui.GUIWindow.current_screen_type = prevScreen;
            org.jenroth.gui.GUIWindow.setCurrentMenuID(prevMenu);
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void treeDecorationProfileExtractsTrunkCanopyAndFoliageColor() {
        RgbaImage img = RgbaImage.solid(new Color(0, 0, 0, 0), 64, 128);
        // Wide green canopy at top (rows 4..83).
        for (int y = 4; y <= 83; y++) {
            for (int x = 6; x <= 57; x++)
                img.set(x, y, new Color(40, 140, 36, 255));
        }
        // Narrow brown trunk at bottom (rows 84..127).
        for (int y = 84; y <= 127; y++) {
            for (int x = 28; x <= 35; x++)
                img.set(x, y, new Color(96, 62, 34, 255));
        }

        VulkanRayTracing.DecorationProfile profile = VulkanRayTracing.extractDecorationProfile(img, 4.0f);
        assertNotNull(profile);
        assertEquals(7, profile.zLevels().length);
        assertTrue(profile.radii()[0] < profile.radii()[4],
                "trunk radius should be narrower than canopy radius");
        assertTrue(profile.height() >= 480.0f && profile.height() <= 500.0f,
                "height should match scaled opaque span: " + profile.height());
        assertTrue(profile.avgColor().g() > profile.avgColor().r()
                        && profile.avgColor().g() > profile.avgColor().b(),
                "green canopy should dominate average color");
    }

    @Test
    void decorationShadowFilteringExcludesInvisibleMarkersAndLights() {
        org.jenroth.engine.objects.LevelDecoration tree = new org.jenroth.engine.objects.LevelDecoration();
        tree.uDecorationDescID = org.jenroth.engine.data.DecorationId.DECORATION_TREE_56;
        org.jenroth.engine.data.DecorationData desc = new org.jenroth.engine.data.DecorationData();
        desc.internalName = "tree01";
        assertTrue(VulkanRayTracing.shouldCastDecorationShadow(tree, desc));

        org.jenroth.engine.objects.LevelDecoration invisible = new org.jenroth.engine.objects.LevelDecoration();
        invisible.uDecorationDescID = org.jenroth.engine.data.DecorationId.DECORATION_TREE_56;
        invisible.uFlags = org.jenroth.utility.Flags.of(
                org.jenroth.engine.objects.LevelDecorationFlag.LEVEL_DECORATION_INVISIBLE);
        assertFalse(VulkanRayTracing.shouldCastDecorationShadow(invisible, desc));

        org.jenroth.engine.data.DecorationData dontDraw = new org.jenroth.engine.data.DecorationData();
        dontDraw.uFlags = org.jenroth.utility.Flags.of(
                org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_DONT_DRAW);
        assertFalse(VulkanRayTracing.shouldCastDecorationShadow(tree, dontDraw));

        org.jenroth.engine.data.DecorationData marker = new org.jenroth.engine.data.DecorationData();
        marker.uFlags = org.jenroth.utility.Flags.of(
                org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_MARKER);
        assertFalse(VulkanRayTracing.shouldCastDecorationShadow(tree, marker));

        org.jenroth.engine.data.DecorationData fire = new org.jenroth.engine.data.DecorationData();
        fire.uFlags = org.jenroth.utility.Flags.of(
                org.jenroth.engine.data.DecorationDataFlag.DECORATION_DATA_EMITS_FIRE);
        assertFalse(VulkanRayTracing.shouldCastDecorationShadow(tree, fire));

        org.jenroth.engine.data.DecorationData light = new org.jenroth.engine.data.DecorationData();
        light.uLightRadius = 256;
        assertFalse(VulkanRayTracing.shouldCastDecorationShadow(tree, light));
    }

    @Test
    void liveVulkanTreeDecorationShadowsBuild() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);
            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.RayTracing.setValue(true);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();
            assumeTrue(renderer.isRayTracingSupported(), "GPU/driver does not support VK_KHR_ray_query");

            float[] positions = {
                -500.0f, -500.0f, 0.0f, 500.0f, -500.0f, 0.0f, 0.0f, 500.0f, 0.0f
            };
            float[] normals = {0.0f, 0.0f, 1.0f};
            float[] albedos = {0.4f, 0.6f, 0.3f};
            VulkanRayTracing.DecorationProfile treeProfile = VulkanRayTracing.fallbackTreeProfile(120.0f, 420.0f);

            VulkanRayTracing rt = renderer.rayTracing();
            VulkanRayTracing.SceneHandle scene = rt.buildTestSceneWithDecorations(
                    positions, normals, albedos,
                    List.of(new Vec3f(-100.0f, 0.0f, 0.0f), new Vec3f(120.0f, 80.0f, 0.0f)),
                    treeProfile);
            assertNotEquals(0L, scene.tlasHandle());
            assertNotEquals(0L, scene.triBuffer());
            // 1 ground tri + 2 trees * (8 segs * 2 * 6 bands + 8 top + 8 bottom = 112 tris each)
            assertEquals((1 + 2 * 112) * 32L, scene.triBufferSize());
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void decorationProfileResolvesPalettedSpriteAlbedo() {
        // Paletted sprites store the palette index in R with G=0, B=0, A=255.
        RgbaImage sprite = RgbaImage.solid(new Color(0, 0, 0, 0), 16, 32);
        int foliageIndex = 180;
        for (int y = 4; y < 28; y++) {
            for (int x = 4; x < 12; x++) {
                sprite.set(x, y, new Color(foliageIndex, 0, 0, 255));
            }
        }
        Color[] palette = new Color[256];
        palette[foliageIndex] = new Color(34, 139, 34, 255);

        VulkanRayTracing.DecorationProfile profile = VulkanRayTracing.extractDecorationProfile(sprite, 2.0f, palette);
        assertNotNull(profile);
        assertEquals(34.0f / 255.0f, profile.avgColor().r(), 1e-4f);
        assertEquals(139.0f / 255.0f, profile.avgColor().g(), 1e-4f);
        assertEquals(34.0f / 255.0f, profile.avgColor().b(), 1e-4f);
    }

    @Test
    void internalResolutionAbove640x480KeepsLogical480pUiAndScalesFramebuffer() {
        // Supersampling above present size scales the framebuffer while preserving aspect ratio.
        Sizei logicalWide = BaseRenderer.computeLogicalRenderSize(
                new Sizei(1280, 720), BaseRenderer.CLASSIC_WIDTH, BaseRenderer.CLASSIC_HEIGHT, 2,
                WidescreenMode.WIDESCREEN_ANCHORED_HUD);
        assertEquals(new Sizei(853, 480), logicalWide);
        assertEquals(new Sizei(1280, 720), OpenGLRenderer.framebufferSize(new Sizei(1280, 720), logicalWide, 1280, 720));
        Sizei superFb = OpenGLRenderer.framebufferSize(new Sizei(1280, 720), logicalWide, 2560, 1440);
        assertTrue(superFb.w() >= 2560 && superFb.h() >= 1440);

        // Live renderer with RenderWidth/RenderHeight > 640x480 keeps logical UI at 480p height.
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            application = new PlatformApplication(platform, true);
            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 720));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;

            GameConfig config = new GameConfig();
            config.graphics.RenderWidth.setValue(1280);
            config.graphics.RenderHeight.setValue(960);
            config.graphics.WidescreenMode.setValue(WidescreenMode.WIDESCREEN_ANCHORED_HUD);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();

            assertEquals(new Sizei(853, 480), renderer.getRenderDimensions());
            assertEquals(new Sizei(640, 480), renderer.getClassicDimensions());
            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_OPTIONS;
            assertEquals(106, renderer.activeUiOffsetX());
            assertEquals(new Sizei(640, 480), renderer.getUiDimensions());

            // Fullscreen loading screen stays centered even when current_screen_type is SCREEN_GAME and MENU_NONE.
            org.jenroth.gui.MenuType prevMenu = org.jenroth.gui.GUIWindow.getCurrentMenuID();
            org.jenroth.gui.GUIProgressBar prevBar = org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar;
            try {
                org.jenroth.gui.GUIWindow.setCurrentMenuID(org.jenroth.gui.MenuType.MENU_NONE);
                org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_GAME;
                assertEquals(0, renderer.activeUiOffsetX());
                org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar = new org.jenroth.gui.GUIProgressBar() {
                    @Override
                    public boolean isFullscreenActive() {
                        return true;
                    }
                };
                assertEquals(106, renderer.activeUiOffsetX());
                assertEquals(new Sizei(640, 480), renderer.getUiDimensions());
            } finally {
                org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar = prevBar;
                org.jenroth.gui.GUIWindow.setCurrentMenuID(prevMenu);
            }
        } finally {
            org.jenroth.gui.GUIWindow.current_screen_type = org.jenroth.gui.ScreenType.SCREEN_GAME;
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    @Test
    void jscylUpscalerUpscalesBitmapsPalettedSpritesAndCachesToDisk() throws Exception {
        MemoryFileSystem userFs = new MemoryFileSystem("ufs");
        EngineFileSystem.ufs = userFs;
        try (JscylTextureUpscaler upscaler = new JscylTextureUpscaler(false, "")) {
            assertTrue(upscaler.isAvailable(), "Bundled jscyl ncnn model should initialize");
            assertEquals(4, upscaler.scaleFactor());
            assertEquals("realesr-animevideov3-x4", upscaler.modelTag());

            // 1. Opaque bitmap upscaling + disk cache write/read
            RgbaImage tile = RgbaImage.uninitialized(16, 16);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    tile.set(x, y, (x + y) % 2 == 0 ? new Color(40, 140, 60, 255) : new Color(80, 180, 90, 255));
                }
            }
            RgbaImage up1 = upscaler.upscale(tile);
            assertEquals(64, up1.width());
            assertEquals(64, up1.height());
            String cacheFile = "cache/jscyl/" + upscaler.modelTag() + "/" + JscylTextureUpscaler.contentHash(tile) + ".jsyl";
            assertTrue(userFs.exists(cacheFile), "Upscaled texture should be cached in ufs");

            // Second call should hit cache and return identical dimensions/pixels.
            RgbaImage decoded = JscylTextureUpscaler.decodeCacheBlob(userFs.read(cacheFile).toByteArray());
            assertNotNull(decoded);
            assertEquals(up1.size(), decoded.size());

            // 2. Paletted sprite decoding + binary cutout alpha sharpening
            RgbaImage indexed = RgbaImage.solid(new Color(0, 0, 0, 0), 16, 16);
            for (int y = 4; y < 12; y++) {
                for (int x = 4; x < 12; x++) {
                    indexed.set(x, y, new Color(42, 0, 0, 255));
                }
            }
            Color[] palette = new Color[256];
            palette[42] = new Color(30, 160, 50, 255);

            RgbaImage decodedSprite = JscylTextureUpscaler.decodePalettedSprite(indexed, palette);
            assertTrue(JscylTextureUpscaler.hasBinaryCutoutAlpha(decodedSprite));

            RgbaImage upSprite = upscaler.upscalePalettedSprite(indexed, palette);
            assertEquals(64, upSprite.width());
            assertEquals(64, upSprite.height());
            // Corner stays transparent, center is green (not raw palette-index red).
            assertEquals(0, upSprite.get(0, 0).a());
            Color center = upSprite.get(32, 32);
            assertTrue(center.a() > 200, "Center of upscaled sprite should remain opaque");
            assertTrue(center.g() > center.r() && center.g() > center.b(),
                    "Center of upscaled paletted sprite should preserve green palette color, got " + center);

            // Sharpened cutout alpha should eliminate soft edge pixels outside the smoothstep(0.35, 0.65) band.
            RgbaImage rawAlphaRamp = RgbaImage.uninitialized(256, 1);
            for (int x = 0; x < 256; x++)
                rawAlphaRamp.set(x, 0, new Color(30, 160, 50, x));
            assertTrue(!JscylTextureUpscaler.hasBinaryCutoutAlpha(rawAlphaRamp));
            JscylTextureUpscaler.sharpenCutoutAlpha(rawAlphaRamp);
            assertEquals(0, rawAlphaRamp.get(80, 0).a()); // below 0.35 (~89)
            assertEquals(255, rawAlphaRamp.get(180, 0).a()); // above 0.65 (~166)
            assertEquals(30, rawAlphaRamp.get(80, 0).r()); // bled RGB preserved

            // Smooth alpha input should NOT be snapped by cutout sharpening during upscale.
            RgbaImage smooth = RgbaImage.uninitialized(16, 16);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++)
                    smooth.set(x, y, new Color(30, 160, 50, 128));
            }
            assertTrue(!JscylTextureUpscaler.hasBinaryCutoutAlpha(smooth));
            RgbaImage upSmooth = upscaler.upscale(smooth);
            int smoothCenterA = upSmooth.get(32, 32).a();
            assertTrue(smoothCenterA > 100 && smoothCenterA < 156,
                    "Smooth alpha should be preserved, got " + smoothCenterA);

            // Check paletted sprite edge sharpening yields binary alpha for most edge pixels.
            int softCount = 0;
            for (int p : upSprite.pixels()) {
                int a = (p >>> 24) & 0xFF;
                if (a > 0 && a < 255)
                    softCount++;
            }
            assertTrue(softCount < 256,
                    "Expected steep cutout alpha sharpening on 64x64 sprite, got " + softCount + " soft pixels");
        } finally {
            EngineFileSystem.ufs = null;
        }

        // 3. Selecting bundled 2x model by name works cleanly.
        try (JscylTextureUpscaler x2 = new JscylTextureUpscaler(false, "realesr-animevideov3-x2")) {
            assertTrue(x2.isAvailable(), "Bundled 2x jscyl model should initialize by name");
            assertEquals(2, x2.scaleFactor());
            assertEquals("realesr-animevideov3-x2", x2.modelTag());
        }
    }

    @Test
    void liveVulkanJscylUpscalerWorksWithVulkanAndRenderer() {
        Platform platform = Platform.createStandardPlatform();
        PlatformApplication application = null;
        VulkanRenderer renderer = null;
        try {
            try (PlatformWindow probe = platform.createVulkanWindow()) {
                assumeTrue(probe != null, "SDL can't create a Vulkan window here");
            }
            assumeTrue(!platform.vulkanInstanceExtensions().isEmpty(), "No Vulkan instance extensions available");

            // 1. Verify jscyl Vulkan compute backend directly (used by UpscaleTool / OpenGL mode).
            try (JscylTextureUpscaler gpuUpscaler = new JscylTextureUpscaler(true, "")) {
                assertTrue(gpuUpscaler.isAvailable(), "jscyl Vulkan upscaler should initialize on Linux GPU");
                assertEquals(4, gpuUpscaler.scaleFactor());
                RgbaImage src = RgbaImage.solid(new Color(40, 140, 60, 255), 16, 16);
                RgbaImage dst = gpuUpscaler.upscale(src);
                assertEquals(64, dst.width());
                assertEquals(64, dst.height());
                Color c = dst.get(32, 32);
                assertTrue(c.g() > c.r() && c.g() > c.b(), "Expected green upscaled pixel, got " + c);
            }

            // 2. Verify jscyl coexists cleanly with live VulkanRenderer when TEXTURE_UPSCALING_JSCYL is enabled.
            application = new PlatformApplication(platform, true);
            EngineGlobals.application = application;
            EngineGlobals.platform = application.platform();
            EngineGlobals.window = application.window();
            application.window().resize(new Sizei(1280, 960));

            MemoryFileSystem data = new MemoryFileSystem("data");
            Palette pal = new Palette();
            pal.colors[0] = new Color(255, 0, 0);
            writeLod(data, "events.lod", Map.of());
            writeLod(data, "icons.lod", Map.of());
            writeLod(data, "bitmaps.lod", Map.of("pal001", LodFormats.encodePaletteMm6(pal)));
            writeLod(data, "sprites.lod", Map.of());
            data.write("resource_mask_table.json", Blob.fromString("{}"));
            MountingFileSystem dfs = new MountingFileSystem("dfs");
            dfs.mount("data", data);
            dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
            EngineFileSystem.dfs = dfs;
            EngineFileSystem.ufs = new MemoryFileSystem("ufs");

            GameConfig config = new GameConfig();
            config.graphics.TextureUpscaling.setValue(TextureUpscalingMode.TEXTURE_UPSCALING_JSCYL);
            Engine.engine = new Engine(config);
            Engine.engine.resources().open();

            renderer = new VulkanRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()),
                    new Vis());
            Renderer.render = renderer;
            renderer.initialize();

            RgbaImage tex = RgbaImage.solid(new Color(0, 180, 40, 255), 16, 16);
            TextureRenderId tid = renderer.createAssetTexture(tex);
            assertTrue(tid.isValid());
            try (org.jenroth.engine.graphics.GraphicsImage img =
                    org.jenroth.engine.graphics.GraphicsImage.create(
                            RgbaImage.solid(new Color(0, 180, 40, 255), 16, 16))) {
                renderer.beginScene2D();
                renderer.resetUIClipRect();
                renderer.drawQuad2D(img, new Recti(0, 0, 16, 16), new Recti(0, 0, 640, 480));
                renderer.drawTwodVerts();
                RgbaImage shot = renderer.readScreenPixels();
                Color px = shot.get(shot.width() / 2, shot.height() / 2);
                assertTrue(px.g() > px.r() && px.g() > px.b(), "Expected green rendered pixel, got " + px);
            } finally {
                renderer.deleteTexture(tid);
            }
        } finally {
            if (renderer != null)
                renderer.close();
            if (application != null)
                application.close();
            platform.close();
            Renderer.render = null;
            Engine.engine = null;
            EngineFileSystem.dfs = null;
            EngineFileSystem.ufs = null;
            EngineGlobals.application = null;
            EngineGlobals.platform = null;
            EngineGlobals.window = null;
        }
    }

    private static void writeLod(MemoryFileSystem fs, String path, Map<String, Blob> entries) {
        LodInfo info = new LodInfo();
        info.version = LodVersion.LOD_VERSION_MM7;
        info.rootName = "data";
        try (BlobOutputStream stream = new BlobOutputStream(blob -> fs.write(path, blob), path);
                LodWriter writer = new LodWriter(stream, info)) {
            entries.forEach(writer::write);
        }
    }
}
