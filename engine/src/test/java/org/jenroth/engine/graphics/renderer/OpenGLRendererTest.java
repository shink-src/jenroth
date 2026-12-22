package org.jenroth.engine.graphics.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.jenroth.engine.graphics.Viewport.pViewport;

import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.EngineGlobals;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.graphics.DecalBuilder;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.ParticleEngine;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.library.color.Color;
import org.jenroth.library.filesystem.embedded.EmbeddedFileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.filesystem.mounting.MountingFileSystem;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.Palette;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lod.LodInfo;
import org.jenroth.library.lod.LodVersion;
import org.jenroth.library.lod.LodWriter;
import org.jenroth.library.lodformats.LodFormats;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformOpenGLProfile;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.application.PlatformApplication;
import org.jenroth.library.platform.proxy.ProxyBase;
import org.jenroth.library.platform.proxy.ProxyPlatform;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.BlobOutputStream;

// Runs the renderer on a real OpenGL context, skipped where there is none.
class OpenGLRendererTest {
    private static final Color RED = new Color(255, 0, 0);
    private static final Color GREEN = new Color(0, 255, 0);
    private static final Color BLUE = new Color(0, 0, 255);
    private static final Color CLEAR = new Color(0, 0, 0, 0);

    private static Platform platform;
    private static PlatformApplication application;
    private static OpenGLRenderer renderer;

    // Turns the modal message box for shader compilation failures into a test failure.
    private static final class FailingMessageBox implements ProxyPlatform {
        private final ProxyBase<Platform> _proxy = new ProxyBase<>();

        @Override
        public ProxyBase<Platform> platformProxy() {
            return _proxy;
        }

        @Override
        public void showMessageBox(String title, String message) {
            throw new AssertionError(title + ": " + message);
        }
    }

    @BeforeAll
    static void setUp() {
        platform = Platform.createStandardPlatform();
        assumeTrue(hasOpenGL(), "No OpenGL 4.1 here");

        application = new PlatformApplication(platform);
        application.installComponent(new FailingMessageBox());
        EngineGlobals.application = application;
        EngineGlobals.platform = application.platform();
        EngineGlobals.window = application.window();
        EngineGlobals.openGLContext = application.openGLContext();

        MemoryFileSystem data = new MemoryFileSystem("data");
        writeLod(data, "events.lod", Map.of());
        writeLod(data, "icons.lod", Map.of());
        writeLod(data, "bitmaps.lod", Map.of("pal001", palette(RED, RED, GREEN)));
        writeLod(data, "sprites.lod", Map.of());
        data.write("resource_mask_table.json", Blob.fromString("{}"));
        MountingFileSystem dfs = new MountingFileSystem("dfs");
        dfs.mount("data", data);
        dfs.mount("shaders", new EmbeddedFileSystem("shaders", "shaders"));
        EngineFileSystem.dfs = dfs;

        GameConfig config = new GameConfig();
        Engine.engine = new Engine(config);
        Engine.engine.resources().open();

        renderer = new OpenGLRenderer(config, new DecalBuilder(), new SpellFxRenderer(new ParticleEngine()), new Vis());
        Renderer.render = renderer;
        renderer.Initialize(); // Compiles all shaders.
    }

    @AfterAll
    static void tearDown() {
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
        EngineGlobals.openGLContext = null;
    }

    @BeforeEach
    void beginFrame() {
        renderer.BeginScene2D();
        renderer.ResetUIClipRect();
        renderer.ClearTarget();
    }

    @Test
    void shadersReload() {
        assertTrue(renderer.ReloadShaders());
    }

    @Test
    void drawsQuadsTopDown() {
        GraphicsImage image = GraphicsImage.Create(RgbaImage.solid(RED, 4, 4));

        renderer.DrawQuad2D(image, new Recti(0, 0, 4, 4), new Recti(10, 20, 30, 40));
        renderer.DrawTwodVerts();

        RgbaImage screen = renderer.MakeFullScreenshot();
        assertEquals(renderer.GetRenderDimensions(), screen.size());
        assertEquals(RED, screen.get(10, 20));
        assertEquals(RED, screen.get(39, 59));
        assertEquals(CLEAR, screen.get(9, 20));
        assertEquals(CLEAR, screen.get(10, 19));
        assertEquals(CLEAR, screen.get(40, 59));
        assertEquals(CLEAR, screen.get(39, 60));

        image.close();
    }

    @Test
    void clipRectLimitsDrawing() {
        GraphicsImage image = GraphicsImage.Create(RgbaImage.solid(BLUE, 4, 4));

        renderer.SetUIClipRect(new Recti(100, 100, 10, 10));
        renderer.DrawQuad2D(image, new Vec2i(98, 98));
        renderer.FillRect(new Recti(105, 105, 100, 100), GREEN);
        renderer.DrawTwodVerts();

        RgbaImage screen = renderer.MakeFullScreenshot();
        assertEquals(CLEAR, screen.get(99, 99));
        assertEquals(BLUE, screen.get(100, 100));
        assertEquals(GREEN, screen.get(109, 109));
        assertEquals(CLEAR, screen.get(110, 110));

        image.close();
    }

    @Test
    void drawImageLooksUpPaletteByRedChannel() {
        GraphicsImage image = GraphicsImage.Create(RgbaImage.solid(new Color(2, 0, 0), 4, 4));

        renderer.DrawImage(image, new Recti(10, 20, 4, 4), 1);
        renderer.DrawImage(image, new Recti(30, 20, 4, 4));
        renderer.DrawTwodVerts();

        RgbaImage screen = renderer.MakeFullScreenshot();
        assertEquals(GREEN, screen.get(11, 21));
        assertEquals(new Color(2, 0, 0), screen.get(31, 21));

        image.close();
    }

    @Test
    void drawsTextWithPerChannelColors() {
        GraphicsImage font = GraphicsImage.Create(RgbaImage.solid(new Color(0, 255, 0, 0), 4, 4));

        renderer.BeginTextNew(font);
        renderer.DrawTextNew(new Recti(0, 0, 4, 4), new Recti(10, 20, 4, 4), new TextColors(RED, new Color(10, 20, 30)));
        renderer.EndTextNew();

        assertEquals(new Color(10, 20, 30), renderer.MakeFullScreenshot().get(11, 21));

        font.close();
    }

    @Test
    void drawsLines() {
        renderer.BeginLines2D();
        renderer.RasterLine2D(new Vec2i(10, 50), new Vec2i(100, 50), GREEN);
        renderer.EndLines2D();

        RgbaImage screen = renderer.MakeFullScreenshot();
        int greenRows = 0;
        for (int y = 45; y < 55; y++)
            if (screen.get(50, y).equals(GREEN))
                greenRows++;
        assertEquals(1, greenRows);
    }

    @Test
    void screenFadeCoversViewport() {
        renderer.ScreenFade(RED, 1.0f);
        renderer.DrawTwodVerts();

        RgbaImage screen = renderer.MakeFullScreenshot();
        assertEquals(RED, screen.get(pViewport.x(), pViewport.y()));
        assertEquals(CLEAR, screen.get(pViewport.x() + pViewport.w(), pViewport.y()));
    }

    @Test
    void presentKeepsTheRenderTarget() {
        assumeTrue(!renderer.GetRenderDimensions().equals(renderer.GetPresentDimensions()),
                "The window has the render resolution");
        renderer.FillRect(new Recti(new Vec2i(), renderer.GetRenderDimensions()), GREEN);

        renderer.Present(); // Scales the render target into the window.

        assertEquals(GREEN, renderer.MakeFullScreenshot().get(100, 100));
    }

    private static boolean hasOpenGL() {
        try (PlatformWindow window = platform.createWindow()) {
            if (window == null)
                return false;

            PlatformOpenGLOptions options = new PlatformOpenGLOptions();
            options.versionMajor = 4;
            options.versionMinor = 1;
            options.profile = PlatformOpenGLProfile.GL_PROFILE_CORE;
            try (PlatformOpenGLContext context = window.createOpenGLContext(options)) {
                return context != null;
            }
        }
    }

    // A palette with `colors` at its start.
    private static Blob palette(Color... colors) {
        Palette result = new Palette();
        System.arraycopy(colors, 0, result.colors, 0, colors.length);
        return LodFormats.encodePaletteMm6(result);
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
