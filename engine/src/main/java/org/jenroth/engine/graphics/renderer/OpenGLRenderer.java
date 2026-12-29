package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.opengl.GL41C.*;
import static org.jenroth.engine.graphics.renderer.Gl.glActiveTexture;
import static org.jenroth.engine.graphics.renderer.Gl.glBindBuffer;
import static org.jenroth.engine.graphics.renderer.Gl.glBindFramebuffer;
import static org.jenroth.engine.graphics.renderer.Gl.glBindTexture;
import static org.jenroth.engine.graphics.renderer.Gl.glBlendFunc;
import static org.jenroth.engine.graphics.renderer.Gl.glBlitFramebuffer;
import static org.jenroth.engine.graphics.renderer.Gl.glCheckFramebufferStatus;
import static org.jenroth.engine.graphics.renderer.Gl.glClear;
import static org.jenroth.engine.graphics.renderer.Gl.glClearColor;
import static org.jenroth.engine.graphics.renderer.Gl.glClearDepthf;
import static org.jenroth.engine.graphics.renderer.Gl.glCullFace;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteFramebuffers;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteTextures;
import static org.jenroth.engine.graphics.renderer.Gl.glDepthFunc;
import static org.jenroth.engine.graphics.renderer.Gl.glDepthMask;
import static org.jenroth.engine.graphics.renderer.Gl.glDisable;
import static org.jenroth.engine.graphics.renderer.Gl.glDrawArrays;
import static org.jenroth.engine.graphics.renderer.Gl.glEnable;
import static org.jenroth.engine.graphics.renderer.Gl.glFramebufferTexture2D;
import static org.jenroth.engine.graphics.renderer.Gl.glFrontFace;
import static org.jenroth.engine.graphics.renderer.Gl.glGenFramebuffers;
import static org.jenroth.engine.graphics.renderer.Gl.glGenTextures;
import static org.jenroth.engine.graphics.renderer.Gl.glGenerateMipmap;
import static org.jenroth.engine.graphics.renderer.Gl.glGetError;
import static org.jenroth.engine.graphics.renderer.Gl.glGetInteger;
import static org.jenroth.engine.graphics.renderer.Gl.glGetString;
import static org.jenroth.engine.graphics.renderer.Gl.glReadPixels;
import static org.jenroth.engine.graphics.renderer.Gl.glScissor;
import static org.jenroth.engine.graphics.renderer.Gl.glTexImage2D;
import static org.jenroth.engine.graphics.renderer.Gl.glTexImage3D;
import static org.jenroth.engine.graphics.renderer.Gl.glTexParameteri;
import static org.jenroth.engine.graphics.renderer.Gl.glTexSubImage3D;
import static org.jenroth.engine.graphics.renderer.Gl.glUniform1f;
import static org.jenroth.engine.graphics.renderer.Gl.glUniform1i;
import static org.jenroth.engine.graphics.renderer.Gl.glViewport;
import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.application;
import static org.jenroth.engine.EngineGlobals.openGLContext;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.animTimer;
import static org.jenroth.engine.graphics.BLVRenderParams.pBLVRenderParams;
import static org.jenroth.engine.graphics.BspRenderer.pBspRenderer;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.Lighting.pMobileLightsStack;
import static org.jenroth.engine.graphics.Lighting.pStationaryLightsStack;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.Weather.pWeather;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.library.logger.Logger.mmInfo;
import static org.jenroth.library.logger.Logger.mmTrace;
import static org.jenroth.library.logger.Logger.mmWarning;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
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
import org.jenroth.engine.graphics.Lighting;
import org.jenroth.engine.graphics.LightsStack;
import org.jenroth.engine.graphics.LocationFlag;
import org.jenroth.engine.graphics.OutdoorLocation;
import org.jenroth.engine.graphics.OutdoorTerrain;
import org.jenroth.engine.graphics.PolygonType;
import org.jenroth.engine.graphics.RenderBillboardD3D;
import org.jenroth.engine.graphics.RenderVertexD3D3;
import org.jenroth.engine.graphics.RenderVertexSoft;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.tables.TextureFrameTable;
import org.jenroth.library.color.Color;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.filesystem.sub.SubFileSystem;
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
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformOpenGLProfile;
import org.jenroth.library.platform.PlatformVSyncMode;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.math.MathUtils;

import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.ImGuiStyle;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiConfigFlags;
import imgui.gl3.ImGuiImplGl3;
import imgui.sdl3.ImGuiImplSdl3;

public class OpenGLRenderer extends BaseRenderer {
    private static final int PALETTE_TEXTURE_UNIT = 1;
    private static final int PALETTE_COUNT = 1000; // pal000 to pal999 in bitmaps.lod.
    private static final int DEFAULT_AMBIENT_LIGHT_LEVEL = 0;

    // TODO(pskelton): Combine and contain
    private static final RenderVertexSoft[] array_73D150 = vertexArray(20);
    private static final RenderVertexSoft[] VertexRenderList = vertexArray(50);

    private static int framebuffer = 0;
    private static final int[] framebufferTextures = {0, 0};
    private Sizei outputFramebuffer = new Sizei(0, 0);
    private static boolean OpenGLES = false;

    private final FrameLimiter frameLimiter = new FrameLimiter();
    private ImGuiImplSdl3 imguiPlatform;
    private ImGuiImplGl3 imguiRenderer;

    // these are the view and projection matrices for submission to shaders
    private final Matrix4f projmat = new Matrix4f();
    private final Matrix4f viewmat = new Matrix4f();

    private Recti clipRect = new Recti();

    private final OpenGLShader terrainshader = new OpenGLShader();
    private final OpenGLShader outbuildshader = new OpenGLShader();
    private final OpenGLShader bspshader = new OpenGLShader();
    private final OpenGLShader textshader = new OpenGLShader();
    private final OpenGLShader lineshader = new OpenGLShader();
    private final OpenGLShader twodshader = new OpenGLShader();
    private final OpenGLShader billbshader = new OpenGLShader();
    private final OpenGLShader decalshader = new OpenGLShader();
    private final OpenGLShader forcepershader = new OpenGLShader();

    // terrain shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex> terrainBuffer = new OpenGLVertexBuffer<>();
    private OpenGLShaderParams.ShaderVertex[] terrainVertices;
    // all terrain textures are square
    private final int[] terraintextures = new int[8];
    private final int[] numterraintexloaded = new int[8];
    private final int[] terraintexturesizes = new int[8];
    private final Map<String, Integer> terraintexmap = new TreeMap<>();

    // outside building shader
    private final List<OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex>> outbuildBuffers = bufferList(16);
    private final List<List<OpenGLShaderParams.ShaderVertex>> outbuildVertices = vertexLists(16);
    private final int[] outbuildtextures = new int[16];
    private final int[] numoutbuildtexloaded = new int[16];
    private final int[] outbuildtexturewidths = new int[16];
    private final int[] outbuildtextureheights = new int[16];
    private final Map<String, Integer> outbuildtexmap = new TreeMap<>();

    // indoors bsp shader
    private final List<OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex>> bspBuffers = bufferList(16);
    private final List<List<OpenGLShaderParams.ShaderVertex>> bspVertices = vertexLists(16);
    private final int[] bsptextures = new int[16];
    private final int[] bsptexloaded = new int[16];
    private final int[] bsptexturewidths = new int[16];
    private final int[] bsptextureheights = new int[16];
    private final Map<String, Integer> bsptexmap = new TreeMap<>();

    // TODO(captainurist): reserve the buffers here, then adjust the flush checks to use reserved size?

    // line shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.LineVertex> lineBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.LineVertex> lineVertices = new ArrayList<>();

    // forced perspective shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.ForcePerVertex> forcePerBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.ForcePerVertex> forcePerVertices = new ArrayList<>();

    // two d shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.TwoDVertex> twodBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.TwoDVertex> twodVertices = new ArrayList<>();

    // text shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.TextVertex> textBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.TextVertex> textVertices = new ArrayList<>();
    private int textTexture = 0;
    private Sizei textAtlasSize = new Sizei(0, 0);

    // billboards shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.BillboardVertex> billboardBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.BillboardVertex> billboardVertices = new ArrayList<>();
    private int paltex2D = 0;

    // decal shader
    private final OpenGLVertexBuffer<OpenGLShaderParams.DecalVertex> decalBuffer = new OpenGLVertexBuffer<>();
    private final List<OpenGLShaderParams.DecalVertex> decalVertices = new ArrayList<>();

    private final OpenGLShaderParams.FogUniforms fog = new OpenGLShaderParams.FogUniforms();

    private float gamma = 0;

    private final List<Integer> texturesForDeletion = new ArrayList<>();

    public OpenGLRenderer(GameConfig config, DecalBuilder decal_builder, SpellFxRenderer spellfx, Vis vis) {
        super(config, decal_builder, spellfx, vis);
    }

    @Override
    public void close() {
        mmInfo("RenderGl - Destructor");
        releaseUpscaledPalettedSprites();
        closeJscylUpscaler();
        releaseSolidFillTexture();
        shutdownImGui();
        releaseBuffersAndShaders();
        super.close();
    }

    private void releaseBuffersAndShaders() {
        for (OpenGLShader shader : List.of(terrainshader, outbuildshader, bspshader, textshader, lineshader,
                twodshader, billbshader, decalshader, forcepershader))
            shader.close();

        for (OpenGLVertexBuffer<?> buffer : List.of(terrainBuffer, lineBuffer, forcePerBuffer, twodBuffer,
                textBuffer, billboardBuffer, decalBuffer))
            buffer.close();
        outbuildBuffers.forEach(OpenGLVertexBuffer::close);
        bspBuffers.forEach(OpenGLVertexBuffer::close);
    }

    @Override
    public RgbaImage readScreenPixels() {
        int w = outputFramebuffer.w();
        int h = outputFramebuffer.h();
        boolean offscreen = !outputRender.equals(outputPresent);
        if (offscreen)
            glBindFramebuffer(GL_READ_FRAMEBUFFER, framebuffer);
        IntBuffer pixels = MemoryUtil.memAllocInt(w * h);
        try {
            glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            RgbaImage result = RgbaImage.uninitialized(w, h);
            pixels.get(result.pixels());
            return result;
        } finally {
            MemoryUtil.memFree(pixels);
            if (offscreen)
                glBindFramebuffer(GL_READ_FRAMEBUFFER, 0);
        }
    }

    @Override
    public void clearTarget() {
        /* TODO(Gerark) Should we bind to the framebuffer before clearing?
        if (outputRender != outputPresent) {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, framebuffer);
        }
        */

        glClearColor(0, 0, 0, 0/*0.9f, 0.5f, 0.1f, 1.0f*/);
        glClearDepthf(1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    @Override
    public void beginLines2D() {
        if (!lineVertices.isEmpty())
            mmTrace("BeginLines with points still stored in buffer");

        drawTwodVerts();

        if (!lineBuffer.isValid())
            lineBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.LineVertex.LAYOUT);
    }

    @Override
    public void endLines2D() {
        if (lineVertices.isEmpty())
            return;

        lineBuffer.update(lineVertices);
        lineBuffer.bind();

        lineshader.use();

        OpenGLShaderParams.LineUniforms uniforms = new OpenGLShaderParams.LineUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.submit(lineshader);

        glDrawArrays(GL_LINES, 0, lineVertices.size());
        drawcalls++;

        lineshader.unuse();
        OpenGLVertexBuffer.unbind();

        lineVertices.clear();
        checkGlErrors("EndLines2D");
    }

    @Override
    public void rasterLine2D(Vec2i a, Vec2i b, Color acolor, Color bcolor) {
        lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(a.x(), a.y()), acolor.toColorf()));
        lineVertices.add(new OpenGLShaderParams.LineVertex(new Vec2f(b.x(), b.y()), bcolor.toColorf()));
    }

    @Override
    public void beginScene3D() {
        // Setup for 3D

        if (!outputRender.equals(outputPresent)) {
            bindRenderFramebuffer();
            checkGlFramebuffer("BeginScene3D");
        }
        resetUIClipRect();

        glDepthMask(true);
        glEnable(GL_DEPTH_TEST);

        glClearColor(0, 0, 0, 0/*0.9f, 0.5f, 0.1f, 1.0f*/);
        glClearDepthf(1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        uNumBillboardsToDrawD3D = 0; // moved from drawbillboards - cant reset this until mouse picking finished

        setFogParametersGL();
        gamma = 0.6f + 0.1f * config.graphics.Gamma.value();
    }

    @Override
    public void drawProjectile(float srcX, float srcY, float srcworldview, float srcfovoworldview,
            float dstX, float dstY, float dstworldview, float dstfovoworldview,
            GraphicsImage texture) {
        // billboards projectile - lightning bolt
        RendererCamera camera = RendererCamera.current();

        int xDifference = (int) MathUtils.round(dstX - srcX);
        int yDifference = (int) MathUtils.round(dstY - srcY);
        int distapprox = new Vec2i(xDifference, yDifference).length();

        float v16 = 1.0f / (float) distapprox;
        float srcxmod = (float) yDifference * v16 * srcfovoworldview;
        float srcymod = (float) xDifference * v16 * srcfovoworldview;

        float v20 = srcworldview * 4000.0f / camera.nearClip() / camera.farClip();
        float v25 = dstworldview * 4000.0f / camera.nearClip() / camera.farClip();
        float srcrhw = 1.0f / srcworldview;
        float dstxmod = (float) yDifference * v16 * dstfovoworldview;
        float dstymod = (float) xDifference * v16 * dstfovoworldview;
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
        Vec2f[] texcoord = {new Vec2f(1, 0), new Vec2f(1, 1), new Vec2f(0, 1), new Vec2f(0, 0)};

        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE);

        glDepthMask(false);
        glDisable(GL_CULL_FACE);

        int texid = 0;

        if (texture != null)
            texid = (int) texture.renderId().value();

        // load up poly
        for (int z = 0; z < 2; z++) {
            // 123, 134, 145, 156..
            // copy first
            addForcePerVertex(pos[0], 1.0f, texcoord[0], rhw[0], srcworldview, colorTable.White.toColorf(), texid);

            // copy other two (z+1)(z+2)
            for (int i = 1; i < 3; ++i) {
                addForcePerVertex(pos[z + i], 1.0f, texcoord[z + i], rhw[z + i],
                        (z + i == 3) ? srcworldview : dstworldview, colorTable.White.toColorf(), texid);
            }
        }

        // TODO(pskelton): do these need batching?
        drawForcePerVerts();

        glDisable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ZERO);

        glDepthMask(true);
        glEnable(GL_CULL_FACE);
    }

    @Override
    public void screenFade(Color color, float t) {
        Colorf base = color.toColorf();
        Colorf cf = new Colorf(base.r(), base.g(), base.b(), Math.clamp(t, 0.0f, 1.0f));

        float drawx = pViewport.x();
        float drawy = pViewport.y();
        float drawz = pViewport.x() + pViewport.w() - 1;
        float draww = pViewport.y() + pViewport.h() - 1;

        float gltexid = solidFillTexture().renderId().value();

        // 0 1 2 / 0 2 3
        Vec2f uv = new Vec2f(0.5f, 0.5f);
        addTwodVertex(drawx, drawy, uv, cf, gltexid, 0);
        addTwodVertex(drawz, drawy, uv, cf, gltexid, 0);
        addTwodVertex(drawz, draww, uv, cf, gltexid, 0);

        addTwodVertex(drawx, drawy, uv, cf, 0, 0);
        addTwodVertex(drawz, draww, uv, cf, gltexid, 0);
        addTwodVertex(drawx, draww, uv, cf, gltexid, 0);
    }

    @Override
    public void drawImage(GraphicsImage img, Recti rect, int paletteid, Color uColor32) {
        if (img == null) {
            mmTrace("Null img passed to DrawImage");
            return;
        }

        Colorf cf = uColor32.toColorf();

        int x = rect.x();
        int y = rect.y();
        int z = rect.x() + rect.w();
        int w = rect.y() + rect.h();

        // check bounds
        if (x >= outputRender.w() || y >= outputRender.h())
            return;

        // check for overlap
        Recti clippedRect = clipRect == null ? rect : rect.and(clipRect);
        if (clippedRect.isEmpty())
            return;

        float gltexid = img.renderId().value();

        float drawx = clippedRect.x();
        float drawy = clippedRect.y();
        float drawz = clippedRect.x() + clippedRect.w();
        float draww = clippedRect.y() + clippedRect.h();

        float texx = (drawx - x) / (float) (z - x);
        float texy = (drawy - y) / (float) (w - y);
        float texz = (drawz - x) / (float) (z - x);
        float texw = (draww - y) / (float) (w - y);

        // 0 1 2 / 0 2 3
        addTwodVertex(drawx, drawy, new Vec2f(texx, texy), cf, gltexid, paletteid);
        addTwodVertex(drawz, drawy, new Vec2f(texz, texy), cf, gltexid, paletteid);
        addTwodVertex(drawz, draww, new Vec2f(texz, texw), cf, gltexid, paletteid);

        addTwodVertex(drawx, drawy, new Vec2f(texx, texy), cf, gltexid, paletteid);
        addTwodVertex(drawz, draww, new Vec2f(texz, texw), cf, gltexid, paletteid);
        addTwodVertex(drawx, draww, new Vec2f(texx, texw), cf, gltexid, paletteid);
    }

    // TODO(pskelton): sort this - forcing the draw is slow
    // TODO(pskelton): stencil masking with opacity would be a better way to do this
    @Override
    public void blendTextures(int x, int y, GraphicsImage imgin, GraphicsImage imgblend, int time, int start_opacity,
            int end_opacity) {
        // thrown together as a crude estimate of the enchaintg effects
        // leaves gap where it shouldnt on dark pixels currently
        // doesnt use opacity params

        if (imgin != null && imgblend != null) { // 2 images to blend
            RgbaImage dstImage = blendEnchantmentMask(imgin.rgba(), imgblend.rgba(), time);

            // draw image
            try (GraphicsImage temp = GraphicsImage.create(dstImage)) {
                drawQuad2D(temp, new Vec2i(x, y));
                drawTwodVerts();
            }
        }
    }

    static RgbaImage blendEnchantmentMask(RgbaImage itemImage, RgbaImage maskImage, int time) {
        RgbaImage dstImage = RgbaImage.solid(new Color(), itemImage.size());

        Color c = Color.fromC32(maskImage.pixels()[2700]); // guess at brightest pixel
        int rmax = c.r();
        int gmax = c.g();
        int bmax = c.b();

        int bmin = bmax / 10;
        int gmin = gmax / 10;
        int rmin = rmax / 10;

        int bstep = (bmax - bmin) / 128;
        int gstep = (gmax - gmin) / 128;
        int rstep = (rmax - rmin) / 128;

        int w = itemImage.width();
        int h = itemImage.height();
        for (int ydraw = 0; ydraw < h; ++ydraw) {
            for (int xdraw = 0; xdraw < w; ++xdraw) {
                // should go blue -> black -> blue reverse
                // patchy -> solid -> patchy

                if (!itemImage.get(xdraw, ydraw).equals(new Color())) { // check orig item not got blakc pixel
                    Color pixcol = maskImage.get(xdraw % maskImage.width(), ydraw % maskImage.height());

                    int rcur = pixcol.r();
                    int gcur = pixcol.g();
                    int bcur = pixcol.b();

                    int steps = time % 128;

                    if (time % 256 >= 128) { // step down
                        bcur += bstep * (128 - steps);
                        gcur += gstep * (128 - steps);
                        rcur += rstep * (128 - steps);
                    } else { // step up
                        bcur += bstep * steps;
                        gcur += gstep * steps;
                        rcur += rstep * steps;
                    }

                    bcur = Math.clamp(bcur, bmin, bmax);
                    gcur = Math.clamp(gcur, gmin, gmax);
                    rcur = Math.clamp(rcur, rmin, rmax);

                    dstImage.set(xdraw, ydraw, new Color(rcur, gcur, bcur));
                }
            }
        }

        return dstImage;
    }

    // TODO(pskelton): renderbase
    private void drawIndoorSky(int uFaceID) {
        BLVFace pFace = pIndoor.faces.get(uFaceID);
        if (pFace.vertexIds.length == 0)
            return;

        // TODO(yoctozepto, pskelton): we should probably try to handle these faces as they are otherwise marked as
        //                             visible (see also BSPRenderer)
        if (pFace.getTexture() == null)
            return;

        int dimming_level = 0;
        int uNumVertices = pFace.vertexIds.length;

        RendererCamera camera = RendererCamera.current();

        // TODO(pskelton): repeated maths could be saved when calculating sky planes
        double rot_to_rads = ((2 * Math.PI) / 2048);

        // lowers clouds as party goes up
        float blv_horizon_height_offset = ((camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / (camera.ViewPlaneDistPixels() + camera.farClip())
                + (pBLVRenderParams.viewportRect.center().y()));

        // rotation vec for sky plane - pitch
        float v_18x = (float) -Math.sin((-camera.viewPitch() + 16) * rot_to_rads);
        float v_18y = 0.0f;
        float v_18z = (float) -Math.cos((camera.viewPitch() + 16) * rot_to_rads);

        float inv_viewplanedist = 1.0f / camera.ViewPlaneDistPixels();

        RenderVertexSoft[] originalVertices = vertexArray(50);

        // copy to buff in
        for (int i = 0; i < pFace.vertexIds.length; ++i) {
            originalVertices[i].vWorldPosition = pIndoor.vertices.get(pFace.vertexIds[i]);
            originalVertices[i].u = pFace.textureUs[i];
            originalVertices[i].v = pFace.textureVs[i];
        }

        // clip accurately to camera
        uNumVertices = clipFaceToFrustum(originalVertices, uNumVertices, VertexRenderList,
                bspRenderer().nodeFrustums()[0]);
        if (uNumVertices == 0)
            return;

        viewTransformAndProject(VertexRenderList, uNumVertices);

        GraphicsImage texture = pFace.getTexture();
        float time = animTimer.time().realtimeSecondsFloat();
        for (int i = 0; i < uNumVertices; i++) {
            // outbound screen x dist
            float x_dist = inv_viewplanedist
                    * (pBLVRenderParams.viewportRect.center().x() - VertexRenderList[i].vWorldViewProj.x());
            // outbound screen y dist
            float y_dist = inv_viewplanedist * (blv_horizon_height_offset - VertexRenderList[i].vWorldViewProj.y());

            // rotate vectors to cam facing
            float skyfinalleft = (SkyBillboard.CamVecLeft_X * x_dist) + (SkyBillboard.CamVecLeft_Z * y_dist)
                    + SkyBillboard.CamVecLeft_Y;
            float skyfinalfront = (SkyBillboard.CamVecFront_X * x_dist) + (SkyBillboard.CamVecFront_Z * y_dist)
                    + SkyBillboard.CamVecFront_Y;

            // pitch rotate sky to get top projection
            float newX = v_18x + v_18y + (v_18z * y_dist);
            float worldviewdepth = -512.0f / newX;

            // offset tex coords
            float texoffset_U = time + ((skyfinalleft * worldviewdepth) / 16.0f);
            VertexRenderList[i].u = texoffset_U / texture.width();
            float texoffset_V = time + ((skyfinalfront * worldviewdepth) / 16.0f);
            VertexRenderList[i].v = texoffset_V / texture.height();

            // this basically acts as texture perspective correction
            VertexRenderList[i]._rhw = worldviewdepth;
        }

        drawIndoorSkyPolygon(uNumVertices, texture, dimming_level);
    }

    private void drawIndoorSkyPolygon(int uNumVertices, GraphicsImage texture, int dimmingLevel) {
        RendererCamera camera = RendererCamera.current();
        int texid = (int) texture.renderId().value();

        Colorf uTint = getActorTintColor(dimmingLevel, 0, VertexRenderList[0].vWorldViewPosition.x(), 1).toColorf();
        float scrspace = camera.farClip();

        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / camera.farClip();

        // load up poly
        for (int z = 0; z < (uNumVertices - 2); z++) {
            // 123, 134, 145, 156..
            // copy first
            addIndoorSkyVertex(VertexRenderList[0], oneon, oneof, scrspace, uTint, texid);

            // copy other two (z+1)(z+2)
            for (int i = 1; i < 3; ++i)
                addIndoorSkyVertex(VertexRenderList[z + i], oneon, oneof, scrspace, uTint, texid);
        }
    }

    private void addIndoorSkyVertex(RenderVertexSoft vertex, float oneon, float oneof, float scrspace, Colorf tint,
            float texid) {
        float oneoz = 1.0f / vertex.vWorldViewPosition.x();
        float thisdepth = (oneoz - oneon) / (oneof - oneon);
        addForcePerVertex(new Vec3f(vertex.vWorldViewProj.x(), vertex.vWorldViewProj.y(), thisdepth), vertex._rhw,
                new Vec2f(vertex.u, vertex.v), 1.0f, scrspace, tint, texid);
    }

    @Override
    public RgbaImage makeViewportScreenshot(int width, int height) {
        // TODO(pskelton): should this call drawworld instead??

        setCameraToParty();

        beginScene3D();
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            pIndoor.draw();
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            pOutdoor.draw();
        }
        drawBillboardsAndMaybeRenderSpecialEffectsAndEndScene();

        // TODO(captainurist): subImage().scale()
        RgbaImage sPixels = readScreenPixels();
        Recti vp = scaleToFramebuffer(screenViewport(), outputRender, outputFramebuffer);
        float interval_x = (float) vp.w() / width;
        float interval_y = (float) vp.h() / height;

        RgbaImage pPixels = RgbaImage.solid(new Color(), width, height);

        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_NULL) {
            for (int y = 0; y < height; ++y) {
                for (int x = 0; x < width; ++x) {
                    int sourceX = Math.clamp((int) (x * interval_x + vp.x()), 0, sPixels.width() - 1);
                    int sourceY = Math.clamp((int) (vp.y() + vp.h() - (y + 1) * interval_y), 0, sPixels.height() - 1);
                    pPixels.set(x, y, sPixels.get(sourceX, sourceY));
                }
            }
        }

        return pPixels;
    }

    @Override
    public RgbaImage makeFullScreenshot() {
        return ImageFunctions.flipVertically(readScreenPixels());
    }

    @Override
    public void beginDecals() {
        glDisable(GL_CULL_FACE);
        glDepthMask(false);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE);

        // gen buffers

        if (!decalBuffer.isValid())
            decalBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.DecalVertex.LAYOUT);

        decalVertices.clear();
    }

    @Override
    public void endDecals() {
        if (decalVertices.isEmpty())
            return;

        decalBuffer.update(decalVertices);

        set3dProjectionMatrix();
        set3dModelviewMatrix();

        decalshader.use();

        OpenGLShaderParams.DecalUniforms uniforms = new OpenGLShaderParams.DecalUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        copyFog(uniforms.fog);
        uniforms.submit(decalshader);

        glActiveTexture(GL_TEXTURE0);

        GraphicsImage texture = assets.getBitmap("hwsplat04");
        glBindTexture(GL_TEXTURE_2D, (int) texture.renderId().value());

        decalBuffer.bind();
        glDrawArrays(GL_TRIANGLES, 0, decalVertices.size());
        drawcalls++;

        // unload
        decalshader.unuse();
        OpenGLVertexBuffer.unbind();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);

        glEnable(GL_CULL_FACE);
        glDepthMask(true);
        glDisable(GL_BLEND);
        checkGlErrors("EndDecals");
    }

    @Override
    public void drawDecal(Decal pDecal, float z_bias) {
        if (pDecal.uNumVertices < 3) {
            mmWarning("Decal has < 3 vertices");
            return;
        }

        float color_mult = pDecal.fadeByTime();
        if (color_mult == 0.0f)
            return;

        // temp - bloodsplat persistance
        // color_mult = 1;

        // load into buffer
        Colorf decalColorMult = pDecal.uColorMultiplier.toColorf();

        for (int z = 0; z < (pDecal.uNumVertices - 2); z++) {
            // 123, 134, 145, 156..
            // copy first
            addDecalVertex(pDecal, pDecal.pVertices[0], color_mult, decalColorMult);

            // copy other two (z+1)(z+2)
            for (int i = 1; i < 3; ++i)
                addDecalVertex(pDecal, pDecal.pVertices[z + i], color_mult, decalColorMult);
        }
    }

    private void addDecalVertex(Decal pDecal, RenderVertexSoft source, float color_mult, Colorf decalColorMult) {
        Colorf uTint = getActorTintColor(pDecal.DimmingLevel, 0, source.vWorldViewPosition.x(), 0).toColorf();

        OpenGLShaderParams.DecalVertex v = new OpenGLShaderParams.DecalVertex();
        v.pos = source.vWorldPosition;
        v.texuv = new Vec2f(source.u, source.v);
        v.texunit = 0;
        v.color = new Colorf(uTint.r() * color_mult * decalColorMult.r(), uTint.g() * color_mult * decalColorMult.g(),
                uTint.b() * color_mult * decalColorMult.b(), 1.0f);
        decalVertices.add(v);
    }

    @Override
    public TextureRenderId createTexture(RgbaImage image) {
        assert image != null && !image.isEmpty();

        int glId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, glId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, image.width(), image.height(), 0, GL_RGBA, GL_UNSIGNED_BYTE,
                image.pixels());
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        glBindTexture(GL_TEXTURE_2D, 0);

        return new TextureRenderId(glId);
    }

    @Override
    public void deleteTexture(TextureRenderId id) {
        if (!id.isValid())
            return;
        onTextureDeleted(id);

        // Texture ids will be released after swapBuffers(). We might have the passed id saved in the render lists, so
        // can't release it yet.
        texturesForDeletion.add((int) id.value());
    }

    static Recti presentRect(Sizei present, Sizei render) {
        if (present.w() <= 0 || present.h() <= 0 || render.w() <= 0 || render.h() <= 0)
            return new Recti(0, 0, Math.max(1, render.w()), Math.max(1, render.h()));

        float ratioWidth = (float) present.w() / render.w();
        float ratioHeight = (float) present.h() / render.h();
        float ratio = Math.min(ratioWidth, ratioHeight);
        int w = Math.max(1, (int) MathUtils.round(render.w() * ratio));
        int h = Math.max(1, (int) MathUtils.round(render.h() * ratio));
        int x = (int) MathUtils.round((present.w() - w) / 2.0f);
        int y = (int) MathUtils.round((present.h() - h) / 2.0f);
        return new Recti(x, y, w, h);
    }

    static Sizei framebufferSize(Sizei present, Sizei render) {
        return framebufferSize(present, render, render.w(), render.h());
    }

    static Sizei framebufferSize(Sizei present, Sizei render, int minWidth, int minHeight) {
        Recti rect = presentRect(present, render);
        int rw = Math.max(1, render.w());
        int rh = Math.max(1, render.h());
        int baseW = Math.max(rw, rect.w());
        int baseH = Math.max(rh, rect.h());
        if (minWidth <= baseW && minHeight <= baseH)
            return new Sizei(baseW, baseH);
        double aspect = (double) rw / rh;
        int targetW = Math.max(baseW, minWidth);
        int targetH = Math.max(baseH, minHeight);
        int scaledW = Math.max(targetW, (int) MathUtils.round(targetH * aspect));
        int scaledH = Math.max(targetH, (int) MathUtils.round(scaledW / aspect));
        return new Sizei(scaledW, scaledH);
    }

    static Recti scaleToFramebuffer(Recti rect, Sizei render, Sizei fb) {
        int x0 = (int) MathUtils.round((double) rect.x() * fb.w() / render.w());
        int x1 = (int) MathUtils.round((double) (rect.x() + rect.w()) * fb.w() / render.w());
        int y0 = (int) MathUtils.round((double) (render.h() - rect.y() - rect.h()) * fb.h() / render.h());
        int y1 = (int) MathUtils.round((double) (render.h() - rect.y()) * fb.h() / render.h());
        return new Recti(x0, y0, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
    }

    private void setGameViewport() {
        Recti vp = scaleToFramebuffer(screenViewport(), outputRender, outputFramebuffer);
        glViewport(vp.x(), vp.y(), vp.w(), vp.h());
    }

    // TODO(pskelton): to camera?
    private void set3dProjectionMatrix() {
        setGameViewport();
        RendererCamera camera = RendererCamera.current();

        projmat.setPerspective((float) Math.toRadians(camera.fov_y_deg()), camera.aspect(), camera.nearClip(),
                camera.farClip());
    }

    // TODO(pskelton): to camera?
    private void set3dModelviewMatrix() {
        RendererCamera camera = RendererCamera.current();
        Vec3f campos = camera.vCameraPos();
        float yaw = (float) (2.0 * Math.PI * camera.viewYaw() / 2048.0);
        float pitch = (float) (2.0 * Math.PI * -camera.viewPitch() / 2048.0);

        viewmat.setLookAtLH(campos.x(), campos.y(), campos.z(),
                campos.x() - (float) Math.cos(yaw), campos.y() - (float) Math.sin(yaw),
                campos.z() - (float) Math.tan(pitch),
                0.0f, 0.0f, 1.0f);
    }

    // TODO(pskelton): to camera?
    private void setOrthoProjection(boolean gameviewport) {
        if (!gameviewport) { // project over entire window
            int ox = activeUiOffsetX();
            glViewport(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
            projmat.setOrtho(-ox, outputRender.w() - ox, outputRender.h(), 0, -1, 1);
        } else { // project to game viewport
            setGameViewport();
            projmat.setOrtho(pViewport.x(), pViewport.x() + pViewport.w() - 1, pViewport.y() + pViewport.h() - 1,
                    pViewport.y(), 1, -1);
        }
    }

    // TODO(pskelton): to camera?
    private void setOrthoModelview() {
        // load identity matrix
        viewmat.identity();
    }

    // ---------------------- terrain -----------------------
    @Override
    public void drawOutdoorTerrain() {
        // shader version
        // draws entire terrain in one go at the moment
        // textures must all be square and same size
        // terrain is static and verts only submitted once on VAO creation

        // face culling
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glFrontFace(GL_CCW);

        // camera matrices
        set3dProjectionMatrix();
        set3dModelviewMatrix();

        // TODO(pskelton): move this to map loading
        // generate array and populate data
        if (!terrainBuffer.isValid())
            buildTerrain();

/////////////////////////////////////////////////////
        // actual drawing

        // terrain debug
        beginWireframe();

        // load texture arrays in - we only use unit 0 for water and unit 1 for tiles for time being
        for (int unit = 0; unit < 8; unit++) {
            // skip if textures are empty
            if (numterraintexloaded[unit] > 0) {
                glActiveTexture(GL_TEXTURE0 + unit);
                glBindTexture(GL_TEXTURE_2D_ARRAY, terraintextures[unit]);
            }
        }

        // load terrain verts
        terrainBuffer.bind();

        // use the terrain shader
        terrainshader.use();

        // set base uniforms
        OpenGLShaderParams.TerrainUniforms uniforms = new OpenGLShaderParams.TerrainUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.cameraPos = RendererCamera.current().vCameraPos();
        copyFog(uniforms.fog);
        uniforms.gamma = gamma;
        uniforms.waterframe = waterAnimationFrame();

        // sun lighting stuff
        setOutdoorSunlight(uniforms.sun);

        // TODO(pskelton): this should be a separate function
        // rest of lights stacking
        uniforms.numPointLights = setOutdoorPointLights(uniforms.pointLights);
        uniforms.submit(terrainshader);

        // actually draw the whole terrain
        glDrawArrays(GL_TRIANGLES, 0, (127 * 127 * 6));
        drawcalls++;

        // unload
        terrainshader.unuse();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);

        //end terrain debug
        endWireframe();
        checkGlErrors("DrawOutdoorTerrain");

        applyTerrainBloodsplats();
    }

    private void buildTerrain() {
        Vec3f[] pTerrainVertices = new Vec3f[128 * 128];

        // generate vertex locations
        for (int y = 0; y < 128; ++y) {
            for (int x = 0; x < 128; ++x) {
                Vec3i vertex = pOutdoor.pTerrain.vertexByGridUnsafe(new Vec2i(x, y));
                pTerrainVertices[y * 128 + x] = new Vec3f(vertex.x(), vertex.y(), vertex.z());
            }
        }

        // reserve first 7 layers for water tiles in unit 0
        GraphicsImage wtrtexture = assets.getBitmap("HDWTR000");
        terraintexturesizes[0] = wtrtexture.width();

        for (int buff = 0; buff < 7; buff++) {
            String container_name = String.format("HDWTR%03d", buff);
            terraintexmap.putIfAbsent(container_name, terraintexmap.size());
            numterraintexloaded[0]++;
        }

        terrainVertices = new OpenGLShaderParams.ShaderVertex[127 * 127 * 6];
        for (int y = 0; y < 127; ++y) {
            for (int x = 0; x < 127; ++x) {
                // map is 127 x 127 squares - each square has two triangles - each tri has 3 verts

                // first find all required textures for terrain and add to map
                TileData tile = pOutdoor.pTerrain.tileDataByGrid(new Vec2i(x, y));
                int tilelayer = terrainTextureLayer(tile);
                boolean isWater = tile.textureName.equals("wtrtyl");

                // next calculate all vertices vertices
                Vec3f[] normals = pOutdoor.pTerrain.normalsByGridUnsafe(new Vec2i(x, y));
                Vec3f norm = normals[0];
                Vec3f norm2 = normals[1];

                float waterAttrib = isWater ? 1 : 0;

                Vec3f xy = pTerrainVertices[y * 128 + x];
                Vec3f x1y = pTerrainVertices[y * 128 + x + 1];
                Vec3f xy1 = pTerrainVertices[(y + 1) * 128 + x];
                Vec3f x1y1 = pTerrainVertices[(y + 1) * 128 + x + 1];

                // calc each vertex
                // [0] - x,y        n1
                int base = 6 * (x + (127 * y));
                terrainVertices[base] = terrainVertex(xy, 0, 0, tilelayer, norm, waterAttrib);
                // [1] - x+1,y+1    n1
                terrainVertices[base + 1] = terrainVertex(x1y1, 1, 1, tilelayer, norm, waterAttrib);
                // [2] - x+1,y      n1
                terrainVertices[base + 2] = terrainVertex(x1y, 1, 0, tilelayer, norm, waterAttrib);
                // [3] - x,y        n2
                terrainVertices[base + 3] = terrainVertex(xy, 0, 0, tilelayer, norm2, waterAttrib);
                // [4] - x,y+1      n2
                terrainVertices[base + 4] = terrainVertex(xy1, 0, 1, tilelayer, norm2, waterAttrib);
                // [5] - x+1,y+1    n2
                terrainVertices[base + 5] = terrainVertex(x1y1, 1, 1, tilelayer, norm2, waterAttrib);
            }
        }

        // generate VAO/VBO
        terrainBuffer.reset(GL_STATIC_DRAW, OpenGLShaderParams.ShaderVertex.LAYOUT);
        terrainBuffer.update(terrainVertices, 0, terrainVertices.length);

        // texture set up - load in all previously found
        for (int unit = 0; unit < 8; unit++) {
            assert numterraintexloaded[unit] <= 256;
            // skip if textures are empty
            if (numterraintexloaded[unit] == 0)
                continue;

            int size = terraintexturesizes[unit];
            terraintextures[unit] = createTextureArray(size, size, numterraintexloaded[unit]);

            // loop through texture map
            for (Map.Entry<String, Integer> entry : terraintexmap.entrySet()) {
                int comb = entry.getValue();
                int tlayer = comb & 0xFF;
                int tunit = (comb & 0xFF00) >> 8;

                if (tunit == unit) {
                    // get texture
                    // TODO(captainurist): terrible, terrible hack, redo this.
                    GraphicsImage texture = assets.getBitmap(entry.getKey(), entry.getKey().startsWith("generated"));
                    uploadTextureArrayLayer(tlayer, texture.rgba(), size, size);
                }
            }

            // last texture setups
            finishTextureArray(GL_CLAMP_TO_EDGE);
        }
    }

    /**
     * @return                              Texture array layer for {@code tile}, loading its texture into
     *                                      {@code terraintexmap} if needed. Water tiles get layer 0.
     */
    private int terrainTextureLayer(TileData tile) {
        // check if tile->name is already in list
        Integer unitlayer = terraintexmap.get(tile.textureName);
        if (unitlayer != null)
            return unitlayer & 0xFF;
        if (tile.textureName.equals("wtrtyl"))
            return 0; // water tile

        // else need to add it
        GraphicsImage thistexture = assets.getBitmap(tile.textureName,
                tile.flags.has(TileFlag.TILE_GENERATED_TRANSITION));
        int width = thistexture.width();
        // check size to see what unit it needs
        int i;
        for (i = 0; i < 8; i++)
            if (terraintexturesizes[i] == width || terraintexturesizes[i] == 0)
                break;

        if (i == 8) {
            mmWarning("Texture unit full - draw terrain!");
            return 0;
        }

        if (terraintexturesizes[i] == 0)
            terraintexturesizes[i] = width;
        int tilelayer = numterraintexloaded[i];
        if (tilelayer >= 256) {
            mmWarning("Texture layer full - draw terrain!");
            return 0;
        }

        // encode unit and layer together
        terraintexmap.put(tile.textureName, (i << 8) | tilelayer);
        numterraintexloaded[i]++;
        return tilelayer;
    }

    private static OpenGLShaderParams.ShaderVertex terrainVertex(Vec3f pos, float u, float v, int layer, Vec3f normal,
            float attribs) {
        OpenGLShaderParams.ShaderVertex result = new OpenGLShaderParams.ShaderVertex();
        result.pos = pos;
        result.texuv = new Vec2f(u, v);
        result.texturelayer = layer;
        result.normal = normal;
        result.attribs = attribs;
        return result;
    }

    // stack new decals onto terrain faces
    // TODO(pskelton): clean up and move to seperate function in decal builder
    private void applyTerrainBloodsplats() {
        int NumBloodsplats = decal_builder.bloodsplat_container.uNumBloodsplats;

        // loop over blood to lay
        for (int i = 0; i < NumBloodsplats; ++i) {
            Bloodsplat splat = decal_builder.bloodsplat_container.pBloodsplats_to_apply[i];

            // approx location of bloodsplat
            Vec2i gridPos = OutdoorTerrain.worldToGrid(splat.pos);
            // use terrain squares in block surrounding to try and stack faces

            int scope = (int) Math.ceil(splat.radius / 512);

            for (int loopy = (gridPos.y() - scope); loopy <= (gridPos.y() + scope); ++loopy) {
                for (int loopx = (gridPos.x() - scope); loopx <= (gridPos.x() + scope); ++loopx) {
                    if (loopy < 0 || loopy > 127 || loopx < 0 || loopx > 127)
                        continue;

                    // top tri: (x, y), (x + 1, y + 1), (x + 1, y). bottom tri: (x, y), (x, y + 1), (x + 1, y + 1).
                    int base = 6 * (loopx + (127 * loopy));
                    for (int k = 0; k < 6; k++)
                        VertexRenderList[k].vWorldPosition = terrainVertices[base + k].pos;

                    float WorldMinZ = (float) pOutdoor.getPolygonMinZ(VertexRenderList, 6);
                    float WorldMaxZ = (float) pOutdoor.getPolygonMaxZ(VertexRenderList, 6);

                    // TODO(pskelton): terrain and boxes should be saved for easier retrieval
                    // test expanded box against bloodsplat
                    BBoxf thissquare = new BBoxf(terrainVertices[base].pos.x(),
                            terrainVertices[base + 1].pos.x(),
                            terrainVertices[base + 1].pos.y(),
                            terrainVertices[base].pos.y(),
                            WorldMinZ,
                            WorldMaxZ);

                    // skip this square if no splat over lap
                    if (!thissquare.intersectsCube(splat.pos, splat.radius))
                        continue;

                    // splat hits this square of terrain
                    boolean fading = pOutdoor.pTerrain.isWaterOrShoreByGrid(new Vec2i(loopx, loopy));

                    Vec3f[] normals = pOutdoor.pTerrain.normalsByGridUnsafe(new Vec2i(loopx, loopy));

                    applyTerrainTriangleBloodsplat(i, fading, normals[0], Arrays.copyOfRange(VertexRenderList, 0, 3));
                    applyTerrainTriangleBloodsplat(i, fading, normals[1], Arrays.copyOfRange(VertexRenderList, 3, 6));
                }
            }
        }
    }

    private void applyTerrainTriangleBloodsplat(int whichsplat, boolean fading, Vec3f norm,
            RenderVertexSoft[] triverts) {
        float _f = norm.dot(pOutdoor.vSunlight);
        int dimming_level = Math.clamp((int) (20.0f - (float) Math.floor(20.0f * _f + 0.5f)), 0, 31);

        DecalBuilder.TerrainSplatResult splat =
                decal_builder.applyBloodSplatToTerrain(fading, norm, triverts, whichsplat);
        if (decal_builder.uNumSplatsThisFace > 0) {
            decal_builder.buildAndApplyDecals(31 - dimming_level, Flags.of(LocationFlag.LocationTerrain),
                    new Planef(norm, splat.tridotdist()), 3, triverts, (byte) 0, -1);
        }
    }

    // TODO(pskelton): renderbase
    @Override
    public void drawOutdoorSky() {
        RendererCamera camera = RendererCamera.current();
        double rot_to_rads = ((2 * Math.PI) / 2048);

        // lowers clouds as party goes up
        float horizon_height_offset = (float) ((double) (camera.ViewPlaneDistPixels() * camera.vCameraPos().z())
                / ((double) camera.ViewPlaneDistPixels() + camera.farClip())
                + (double) (pViewport.center().y()));

        float depth_to_far_clip = (float) (Math.cos(camera.viewPitch() * rot_to_rads) * camera.farClip());
        float height_to_far_clip = (float) (Math.sin(camera.viewPitch() * rot_to_rads) * camera.farClip());

        float bot_y_proj = (float) ((double) (pViewport.center().y()) -
                (double) camera.ViewPlaneDistPixels() /
                (depth_to_far_clip + 0.0000001) *
                (height_to_far_clip - (double) camera.vCameraPos().z()));

        if (pOutdoor.sky_texture == null)
            pOutdoor.sky_texture = assets.getBitmap("plansky3"); // TODO(pskelton): do we need this?

        if (pOutdoor.sky_texture != null) {
            int dimming_level = (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) ? 31 : 0;
            int uNumVertices = 4;

            // plane of sky polygon rotation vector - pitch rotation around y
            float v18x = (float) -Math.sin((-camera.viewPitch() + 16) * rot_to_rads);
            float v18y = 0;
            float v18z = (float) -Math.cos((camera.viewPitch() + 16) * rot_to_rads);

            // Sky position on screen.
            //                X
            // 0._____________________________.3
            //  |8,8                    468,8 |
            //  |                             |
            //  |                             |
            // Y|                             |
            //  |                             |
            //  |8,351                468,351 |
            // 1._____________________________.2
            //
            float left = pViewport.x(); // 8
            float top = pViewport.y(); // 8
            float right = pViewport.x() + pViewport.w() - 1; // 468
            float bottom = bot_y_proj + 1; // 247

            VertexRenderList[0].vWorldViewProj = new Vec2f(left, top);
            VertexRenderList[1].vWorldViewProj = new Vec2f(left, bottom);
            VertexRenderList[2].vWorldViewProj = new Vec2f(right, bottom);
            VertexRenderList[3].vWorldViewProj = new Vec2f(right, top);

            float widthperpixel = 1 / camera.ViewPlaneDistPixels();
            float time = animTimer.time().realtimeSecondsFloat();

            for (int i = 0; i < uNumVertices; ++i) {
                // outbound screen X dist
                float x_dist = widthperpixel * (pViewport.center().x() - VertexRenderList[i].vWorldViewProj.x());
                // outbound screen y dist
                float y_dist = widthperpixel * (horizon_height_offset - VertexRenderList[i].vWorldViewProj.y());

                // rotate vectors to cam facing
                float skyfinalleft = (SkyBillboard.CamVecLeft_X * x_dist) + (SkyBillboard.CamVecLeft_Z * y_dist)
                        + SkyBillboard.CamVecLeft_Y;
                float skyfinalfront = (SkyBillboard.CamVecFront_X * x_dist) + (SkyBillboard.CamVecFront_Z * y_dist)
                        + SkyBillboard.CamVecFront_Y;

                // pitch rotate sky to get top
                float top_y_proj = v18x + v18y + v18z * y_dist;
                if (top_y_proj > 0.0f)
                    top_y_proj = -0.0000001f;

                float worldviewdepth = (float) (-64.0 / top_y_proj);
                if (worldviewdepth < 0)
                    worldviewdepth = camera.farClip();

                // offset tex coords
                float texoffset_U = time + (skyfinalleft * worldviewdepth);
                VertexRenderList[i].u = texoffset_U / pOutdoor.sky_texture.width();
                float texoffset_V = time + (skyfinalfront * worldviewdepth);
                VertexRenderList[i].v = texoffset_V / pOutdoor.sky_texture.height();

                VertexRenderList[i].vWorldViewPosition = new Vec3f(camera.farClip(),
                        VertexRenderList[i].vWorldViewPosition.y(), VertexRenderList[i].vWorldViewPosition.z());

                // this basically acts as texture perspective correction
                VertexRenderList[i]._rhw = worldviewdepth;
            }

            if (config.graphics.Fog.value()) {
                float fogTop = bot_y_proj - config.graphics.FogHorizon.value();
                float fogBottom = pViewport.y() + pViewport.h() - 1 + 1;

                // fade sky
                VertexRenderList[4].vWorldViewProj = new Vec2f(left, top);
                VertexRenderList[5].vWorldViewProj = new Vec2f(left, fogTop);
                VertexRenderList[6].vWorldViewProj = new Vec2f(right, fogTop);
                VertexRenderList[7].vWorldViewProj = new Vec2f(right, top);

                // sub sky
                VertexRenderList[8].vWorldViewProj = new Vec2f(left, fogTop);
                VertexRenderList[9].vWorldViewProj = new Vec2f(left, fogBottom);
                VertexRenderList[10].vWorldViewProj = new Vec2f(right, fogBottom);
                VertexRenderList[11].vWorldViewProj = new Vec2f(right, fogTop);
            }

            setOrthoProjection(true);
            setOrthoModelview();
            drawOutdoorSkyPolygon(uNumVertices, pOutdoor.sky_texture, dimming_level);
        }
    }

    //----- (004A2DA3) --------------------------------------------------------
    private void drawOutdoorSkyPolygon(int numVertices, GraphicsImage texture, int dimmingLevel) {
        float texid = texture.renderId().value();

        float texidsolid = solidFillTexture().renderId().value();

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);

        Color uTint = getActorTintColor(dimmingLevel, 0, VertexRenderList[0].vWorldViewPosition.x(), 1);
        Colorf tint = uTint.toColorf();
        float scrspace = RendererCamera.current().farClip();

        // load up poly
        for (int z = 0; z < (numVertices - 2); z++) {
            // 123, 134, 145, 156..
            // copy first
            addSkyVertex(VertexRenderList[0], tint, scrspace, texid);

            // copy other two (z+1)(z+2)
            for (int i = 1; i < 3; ++i)
                addSkyVertex(VertexRenderList[z + i], tint, scrspace, texid);
        }

        if (config.graphics.Fog.value()) {
            // draw blend sky
            // load up poly
            for (int z = 4; z < 6; z++) {
                // 456, 467..
                // copy first
                addSkyFogVertex(VertexRenderList[4], withAlpha(tint, 0), scrspace, texidsolid);

                // copy other two (z+1)(z+2)
                for (int i = 1; i < 3; ++i)
                    addSkyFogVertex(VertexRenderList[z + i], withAlpha(tint, ((z + i) == 7) ? 0.0f : 1.0f), scrspace,
                            texidsolid);
            }

            // draw sub sky
            // load up poly
            for (int z = 8; z < 10; z++) {
                // 456, 467..
                // copy first
                addSkyFogVertex(VertexRenderList[8], tint, scrspace, texidsolid);

                // copy other two (z+1)(z+2)
                for (int i = 1; i < 3; ++i)
                    addSkyFogVertex(VertexRenderList[z + i], tint, scrspace, texidsolid);
            }
        }

        drawForcePerVerts();
    }

    static Recti scaleToTopDownRect(Recti rect, Sizei render, Sizei fb) {
        int x0 = (int) MathUtils.round((double) rect.x() * fb.w() / render.w());
        int x1 = (int) MathUtils.round((double) (rect.x() + rect.w()) * fb.w() / render.w());
        int y0 = (int) MathUtils.round((double) rect.y() * fb.h() / render.h());
        int y1 = (int) MathUtils.round((double) (rect.y() + rect.h()) * fb.h() / render.h());
        return new Recti(x0, y0, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
    }

    static Colorf withAlpha(Colorf color, float alpha) {
        return new Colorf(color.r(), color.g(), color.b(), alpha);
    }

    private void addSkyVertex(RenderVertexSoft source, Colorf color, float screenspace, float texid) {
        addForcePerVertex(new Vec3f(source.vWorldViewProj.x(), source.vWorldViewProj.y(), 1.0f), source._rhw,
                new Vec2f(source.u, source.v), 1.0f, screenspace, color, texid);
    }

    private void addSkyFogVertex(RenderVertexSoft source, Colorf color, float screenspace, float texid) {
        addForcePerVertex(new Vec3f(source.vWorldViewProj.x(), source.vWorldViewProj.y(), 1.0f), 1.0f,
                new Vec2f(0.5f, 0.5f), 1.0f, screenspace, color, texid);
    }

    private void addForcePerVertex(Vec3f pos, float w, Vec2f texuv, float texw, float screenspace, Colorf color,
            float texid) {
        OpenGLShaderParams.ForcePerVertex v = new OpenGLShaderParams.ForcePerVertex();
        v.pos = pos;
        v.w = w;
        v.texuv = texuv;
        v.texw = texw;
        v.screenspace = screenspace;
        v.color = color;
        v.texid = texid;
        forcePerVertices.add(v);
    }

    private void drawForcePerVerts() {
        if (forcePerVertices.isEmpty())
            return;

        if (!forcePerBuffer.isValid())
            forcePerBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.ForcePerVertex.LAYOUT);

        forcePerBuffer.update(forcePerVertices);
        forcePerBuffer.bind();

        forcepershader.use();

        // set fog - force perspective is handled slightly differently because of the sky
        OpenGLShaderParams.ForcePerUniforms uniforms = new OpenGLShaderParams.ForcePerUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);

        boolean outdoorFog = config.graphics.Fog.value() && uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR;
        Color fpfogcol = outdoorFog ? OutdoorLocation.getLevelFogColor() : null;
        if (outdoorFog && !fpfogcol.equals(new Color())) {
            // Foggy weather.
            uniforms.fog.weakDensity = 0.25f;
            uniforms.fog.strongDensity = 0.85f;
            uniforms.fog.weakDistance = fog.weakDistance;
            uniforms.fog.strongDistance = fog.strongDistance;
            uniforms.fog.clipDistance = fog.clipDistance;
            uniforms.fog.color = new Colorf(fpfogcol.r() / 255.0f, fpfogcol.g() / 255.0f, fpfogcol.b() / 255.0f);
        } else {
            // Normal weather.
            float farClip = RendererCamera.current().farClip();
            uniforms.fog.weakDensity = 0.0f;
            uniforms.fog.strongDensity = 0.0f;
            uniforms.fog.weakDistance = farClip;
            uniforms.fog.strongDistance = farClip;
            uniforms.fog.clipDistance = farClip;
            float fogVal = forcePerVertices.get(0).color.r();
            uniforms.fog.color = outdoorFog ? new Colorf(fogVal, fogVal, fogVal) : new Colorf();
        }

        uniforms.submit(forcepershader);

        // draw all similar textures in batches
        int offset = 0;
        while (offset < forcePerVertices.size()) {
            // set texture
            float thistex = forcePerVertices.get(offset).texid;
            glBindTexture(GL_TEXTURE_2D, (int) thistex);

            int cnt = 0;
            do {
                cnt++;
                if (offset + (3 * cnt) >= forcePerVertices.size())
                    break;
            } while (forcePerVertices.get(offset + (cnt * 3)).texid == thistex);

            glDrawArrays(GL_TRIANGLES, offset, (3 * cnt));
            drawcalls++;

            offset += (3 * cnt);
        }

        forcepershader.unuse();
        OpenGLVertexBuffer.unbind();

        forcePerVertices.clear();
        checkGlErrors("DrawForcePerVerts");
    }

    // TODO(pskelton): move ?
    private void setFogParametersGL() {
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
                fog.weakDensity = 0;
                fog.strongDensity = 0;
                fog.weakDistance = farClip * config.graphics.FogDepthRatio.value();
                fog.strongDistance = farClip * (1 + config.graphics.FogDepthRatio.value()) / 2;
                fog.clipDistance = farClip;

                // grabs sky back fog colour
                Color uTint = getActorTintColor(31, 0, fog.clipDistance, 1);
                fog.color = uTint.toColorf();
            }
        } else {
            // puts fog beyond viewclip so we never see it
            fog.weakDensity = 0;
            fog.strongDensity = 0;
            fog.weakDistance = farClip;
            fog.strongDistance = farClip;
            fog.clipDistance = farClip;
        }
    }

    //----- (004A1C1E) --------------------------------------------------------
    @Override
    public void doRenderBillboardsD3d() {
        glEnable(GL_BLEND);
        glDepthMask(false); // in theory billboards all sorted by depth so dont cull by depth test
        glDisable(GL_CULL_FACE); // some quads are reversed to reuse sprites opposite hand

        setOrthoProjection(true);
        setOrthoModelview();

        if (!billboardVertices.isEmpty())
            mmTrace("Billboard shader store isnt empty!");

        // track loaded tex
        float gltexid = 0;

        RendererCamera camera = RendererCamera.current();
        float oneon = 1.0f / (camera.nearClip() * 2.0f);
        float oneof = 1.0f / (camera.farClip());

        sortBillboards();

        for (int i = uNumBillboardsToDrawD3D - 1; i >= 0; --i) {
            RenderBillboardD3D billboard = pSortedBillboardRenderListD3D[i];

            int paletteId = billboard.paletteId;

            if (billboard.texture != null) {
                gltexid = billboard.texture.renderId().value();
            } else {
                gltexid = spell_fx_renderer.effpar03.renderId().value();
            }

            float oneoz = 1.0f / billboard.view_space_z;
            float thisdepth = (oneoz - oneon) / (oneof - oneon);

            float thisblend = billboard.opacity.value();

            // Triangle 1: vertices 0, 1, 2
            addBillboardVertex(billboard, 0, thisdepth, gltexid, thisblend, paletteId);
            addBillboardVertex(billboard, 1, thisdepth, gltexid, thisblend, paletteId);
            addBillboardVertex(billboard, 2, thisdepth, gltexid, thisblend, paletteId);

            // Triangle 2: vertices 0, 2, 3 (if quad has 4 vertices)
            Vec3f last = billboard.pQuads[3].pos;
            if (last.x() != 0.0f && last.y() != 0.0f && last.z() != 0.0f) {
                addBillboardVertex(billboard, 0, thisdepth, gltexid, thisblend, paletteId);
                addBillboardVertex(billboard, 2, thisdepth, gltexid, thisblend, paletteId);
                addBillboardVertex(billboard, 3, thisdepth, gltexid, thisblend, paletteId);
            }
        }

        drawBillboards();

        glDepthMask(true);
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

    private void ensurePaletteTexture() {
        if (paltex2D != 0)
            return;

        int[] palettes = new int[PALETTE_COUNT * 256];
        for (int paletteId = 0; paletteId < PALETTE_COUNT; paletteId++) {
            Color[] colors = engine.resources().palette(paletteId).colors;
            for (int i = 0; i < 256; i++)
                palettes[paletteId * 256 + i] = colors[i].c32();
        }

        glActiveTexture(GL_TEXTURE0 + PALETTE_TEXTURE_UNIT);
        paltex2D = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, paltex2D);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 256, PALETTE_COUNT, 0, GL_RGBA, GL_UNSIGNED_BYTE, palettes);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    }

    // name better
    private void drawBillboards() {
        if (billboardVertices.isEmpty())
            return;

        if (!billboardBuffer.isValid())
            billboardBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.BillboardVertex.LAYOUT);

        ensurePaletteTexture();

        billboardBuffer.update(billboardVertices);
        billboardBuffer.bind();

        billbshader.use();

        // set sampler to palette
        glActiveTexture(GL_TEXTURE0 + PALETTE_TEXTURE_UNIT);
        glBindTexture(GL_TEXTURE_2D, paltex2D);

        glActiveTexture(GL_TEXTURE0);

        OpenGLShaderParams.BillboardUniforms uniforms = new OpenGLShaderParams.BillboardUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        copyFog(uniforms.fog);
        uniforms.gamma = gamma;
        uniforms.paltex2D = PALETTE_TEXTURE_UNIT;
        uniforms.submit(billbshader);

        int offset = 0;
        while (offset < billboardVertices.size()) {
            // set texture
            OpenGLShaderParams.BillboardVertex first = billboardVertices.get(offset);
            float thistex = first.texid;
            glBindTexture(GL_TEXTURE_2D, (int) thistex);
            setTextureFilter(first.paletteId != 0 ? GL_NEAREST : GL_LINEAR);

            float thisblend = first.blend;
            if (thisblend == 0.0f) {
                // disable alpha blending and enable fog for opaque items
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                glUniform1f(billbshader.uniformLocation("fog.weakDistance"), fog.weakDistance);
                glUniform1f(billbshader.uniformLocation("fog.strongDistance"), fog.strongDistance);
            } else {
                // enable blending and disable fog for transparent items
                glBlendFunc(GL_ONE, GL_ONE);
                glUniform1f(billbshader.uniformLocation("fog.weakDistance"), fog.clipDistance);
                glUniform1f(billbshader.uniformLocation("fog.strongDistance"), fog.clipDistance);
            }

            int cnt = 0;
            do {
                cnt++;
                if (offset + (3 * cnt) >= billboardVertices.size())
                    break;
            } while (billboardVertices.get(offset + (cnt * 3)).texid == thistex
                    && billboardVertices.get(offset + (cnt * 3)).blend == thisblend);

            glDrawArrays(GL_TRIANGLES, offset, (3 * cnt));
            drawcalls++;

            offset += (3 * cnt);
        }

        billbshader.unuse();
        OpenGLVertexBuffer.unbind();
        glBindTexture(GL_TEXTURE_2D, 0);

        billboardVertices.clear();
        checkGlErrors("DrawBillboards");
    }

    @Override
    public void setUIClipRect(Recti rect) {
        this.clipRect = rect;
        if (rect == null) {
            glScissor(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
            return;
        }
        int ox = activeUiOffsetX();
        Recti shifted = ox == 0 ? rect : new Recti(rect.x() + ox, rect.y(), rect.w(), rect.h());
        // invert glscissor co-ords 0,0 is BL
        Recti sc = scaleToFramebuffer(shifted, outputRender, outputFramebuffer);
        glScissor(sc.x(), sc.y(), sc.w(), sc.h());
    }

    @Override
    public void resetUIClipRect() {
        this.setUIClipRect(null);
    }

    @Override
    public void beginScene2D() {
        // Setup for 2D

        if (!outputRender.equals(outputPresent))
            bindRenderFramebuffer();

        glDepthMask(false);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        setOrthoProjection(false);
        setOrthoModelview();
    }

    @Override
    public void drawQuad2D(GraphicsImage texture, Recti srcRect, Recti dstRect, Color color) {
        assert texture != null;

        if (engine.callObserver != null)
            engine.callObserver.notify(EngineCall.CALL_DRAW_2D_TEXTURE, texture.name());

        // Early out if destination is completely outside render area.
        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;

        // Clip destination rect against clip rect.
        Recti clippedDst = this.clipRect == null ? dstRect : dstRect.and(this.clipRect);
        if (clippedDst.isEmpty())
            return;

        // Calculate how much was clipped from each side as a fraction of original size.
        float leftClip = (clippedDst.x() - dstRect.x()) / (float) dstRect.w();
        float topClip = (clippedDst.y() - dstRect.y()) / (float) dstRect.h();
        float rightClip = (clippedDst.x() + clippedDst.w() - dstRect.x()) / (float) dstRect.w();
        float bottomClip = (clippedDst.y() + clippedDst.h() - dstRect.y()) / (float) dstRect.h();

        // Convert srcRect to UV coordinates and apply proportional clipping.
        float texWidth = texture.width();
        float texHeight = texture.height();
        float srcU1 = srcRect.x() / texWidth;
        float srcV1 = srcRect.y() / texHeight;
        float srcU2 = (srcRect.x() + srcRect.w()) / texWidth;
        float srcV2 = (srcRect.y() + srcRect.h()) / texHeight;

        // Interpolate UVs based on clipping.
        float u1 = srcU1 + (srcU2 - srcU1) * leftClip;
        float v1 = srcV1 + (srcV2 - srcV1) * topClip;
        float u2 = srcU1 + (srcU2 - srcU1) * rightClip;
        float v2 = srcV1 + (srcV2 - srcV1) * bottomClip;

        Colorf cf = color.toColorf();
        int gltexid = (int) texture.renderId().value();

        float drawx = clippedDst.x();
        float drawy = clippedDst.y();
        float drawz = clippedDst.x() + clippedDst.w();
        float draww = clippedDst.y() + clippedDst.h();

        // Triangle 1: top-left, top-right, bottom-right
        addTwodVertex(drawx, drawy, u1, v1, cf, gltexid, 0);
        addTwodVertex(drawz, drawy, u2, v1, cf, gltexid, 0);
        addTwodVertex(drawz, draww, u2, v2, cf, gltexid, 0);

        // Triangle 2: top-left, bottom-right, bottom-left
        addTwodVertex(drawx, drawy, u1, v1, cf, gltexid, 0);
        addTwodVertex(drawz, draww, u2, v2, cf, gltexid, 0);
        addTwodVertex(drawx, draww, u1, v2, cf, gltexid, 0);
    }

    private void addTwodVertex(float x, float y, Vec2f uv, Colorf color, float texid, int paletteid) {
        addTwodVertex(x, y, uv.x(), uv.y(), color, texid, paletteid);
    }

    private void addTwodVertex(float x, float y, float u, float v, Colorf color, float texid, int paletteid) {
        twodVertices.add(new OpenGLShaderParams.TwoDVertex(new Vec3f(x, y, 0), new Vec2f(u, v), color, texid,
                paletteid));
    }

    @Override
    public void beginTextNew(GraphicsImage texture) {
        // draw any images in buffer
        if (!twodVertices.isEmpty())
            drawTwodVerts();

        // if we are changing font draw whats in the text buffer
        if (texture.renderId().value() != textTexture)
            endTextNew();

        textTexture = (int) texture.renderId().value();
        textAtlasSize = texture.size();
    }

    @Override
    public void endTextNew() {
        if (textVertices.isEmpty())
            return;

        if (!twodVertices.isEmpty())
            drawTwodVerts();

        if (!textBuffer.isValid())
            textBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.TextVertex.LAYOUT);

        textBuffer.update(textVertices);
        textBuffer.bind();

        textshader.use();

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        OpenGLShaderParams.TextUniforms uniforms = new OpenGLShaderParams.TextUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.submit(textshader);

        // set texture
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, textTexture);

        glDrawArrays(GL_TRIANGLES, 0, textVertices.size());
        drawcalls++;

        textshader.unuse();
        OpenGLVertexBuffer.unbind();

        glBindTexture(GL_TEXTURE_2D, 0);

        textVertices.clear();
        checkGlErrors("EndTextNew");
    }

    @Override
    public void drawTextNew(Recti srcRect, Recti dstRect, TextColors colors) {
        Colorf[] cf = new Colorf[4];
        for (int i = 0; i < cf.length; i++) {
            cf[i] = colors.get(i).toColorf();
            // not 100% sure why this is required but it is
            if (cf[i].r() == 0.0f)
                cf[i] = new Colorf(0.00392f, cf[i].g(), cf[i].b(), cf[i].a());
        }

        // check bounds
        if (dstRect.x() >= outputRender.w() || dstRect.y() >= outputRender.h())
            return;

        // check for overlap
        if (this.clipRect != null && !dstRect.intersects(this.clipRect))
            return;

        float drawx = dstRect.x();
        float drawy = dstRect.y();
        float drawz = dstRect.x() + dstRect.w();
        float draww = dstRect.y() + dstRect.h();

        float texx = (float) srcRect.x() / textAtlasSize.w();
        float texy = (float) srcRect.y() / textAtlasSize.h();
        float texz = (float) (srcRect.x() + srcRect.w()) / textAtlasSize.w();
        float texw = (float) (srcRect.y() + srcRect.h()) / textAtlasSize.h();

        // Triangle 1: top-left, top-right, bottom-right
        addTextVertex(drawx, drawy, texx, texy, cf);
        addTextVertex(drawz, drawy, texz, texy, cf);
        addTextVertex(drawz, draww, texz, texw, cf);

        // Triangle 2: top-left, bottom-right, bottom-left
        addTextVertex(drawx, drawy, texx, texy, cf);
        addTextVertex(drawz, draww, texz, texw, cf);
        addTextVertex(drawx, draww, texx, texw, cf);
    }

    private void addTextVertex(float x, float y, float u, float v, Colorf[] colors) {
        textVertices.add(new OpenGLShaderParams.TextVertex(new Vec3f(x, y, 0), new Vec2f(u, v), colors));
    }

    @Override
    public void flushAndScale() {
        // flush any undrawn items
        drawTwodVerts();
        endLines2D();
        endTextNew();

        if (!outputRender.equals(outputPresent)) {
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
            glDisable(GL_SCISSOR_TEST);

            glViewport(0, 0, outputPresent.w(), outputPresent.h());
            glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
            glClearDepthf(1.0f);
            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

            Recti rect = presentRect(outputPresent, outputRender);

            int filter = config.graphics.RenderFilter.value() == 1 ? GL_LINEAR : GL_NEAREST;
            glBindFramebuffer(GL_READ_FRAMEBUFFER, framebuffer);
            glBlitFramebuffer(0, 0, outputFramebuffer.w(), outputFramebuffer.h(), rect.x(), rect.y(),
                    rect.w() + rect.x(), rect.h() + rect.y(), GL_COLOR_BUFFER_BIT, filter);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, 0);
            checkGlErrors("flushAndScale");
        }
    }

    @Override
    public void swapBuffers() {
        if (!outputRender.equals(outputPresent)) {
            glEnable(GL_SCISSOR_TEST);
            glViewport(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
        }

        openGLContext.swapBuffers();

        if (!texturesForDeletion.isEmpty()) {
            for (int texture : texturesForDeletion)
                glDeleteTextures(texture);
            texturesForDeletion.clear();
        }

        if (config.graphics.FPSLimit.value() > 0)
            frameLimiter.tick(config.graphics.FPSLimit.value());
    }

    @Override
    public void present() {
        flushAndScale();
        swapBuffers();
    }

    @Override
    public void drawOutdoorBuildings() {
        // shader
        // verts are streamed to gpu as required
        // textures can be different sizes

        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glFrontFace(GL_CCW);

        set3dProjectionMatrix();
        set3dModelviewMatrix();

        if (!outbuildBuffers.get(0).isValid())
            buildOutbuildTextures();

        // else update verts - blank store
        for (int i = 0; i < 16; i++)
            outbuildVertices.get(i).clear();

        for (BSPModel model : pOutdoor.pBModels) {
            if (!Vis.isBModelVisible(model, 256).visible())
                continue;

            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.vertexIds.length < 3)
                    continue; // Collapsed to a line or a point by dropDuplicateFaceVertices, e.g. the Harmondale well.
                if (face.invisible() || !isFaceFacedToCamera(face))
                    continue;

                // -1 for animated and retextured faces, and for faces hidden when the texture arrays were built.
                if (face.isAnimated() || face.texlayer == -1)
                    findFaceTexture(face, outbuildtexmap);

                int attribflags = faceAttribFlags(face);
                if (face.attributes.has(FaceAttribute.FACE_INDOOR_SKY))
                    attribflags |= 0x400;

                addFaceVertices(outbuildVertices.get(face.texunit), pOutdoor.vertices, face, face.texlayer,
                        attribflags);
            }
        }

        for (int l = 0; l < 16; l++)
            if (!outbuildVertices.get(l).isEmpty())
                outbuildBuffers.get(l).update(outbuildVertices.get(l));

        // terrain debug
        beginWireframe();

        outbuildshader.use();

        // set base uniforms
        OpenGLShaderParams.OutBuildUniforms uniforms = new OpenGLShaderParams.OutBuildUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.cameraPos = RendererCamera.current().vCameraPos();
        copyFog(uniforms.fog);
        uniforms.gamma = gamma;
        uniforms.waterframe = waterAnimationFrame();
        uniforms.flowtimer = (int) (animTimer.time().realtimeMilliseconds() >> 4);
        uniforms.flowtimerms = (int) animTimer.time().realtimeMilliseconds();

        // sun lighting stuff
        setBuildingSunlight(uniforms.sun);

        uniforms.numPointLights = setOutdoorPointLights(uniforms.pointLights);
        uniforms.submit(outbuildshader);

        glActiveTexture(GL_TEXTURE0);

        for (int unit = 0; unit < 16; unit++) {
            if (unit == 1)
                glUniform1i(outbuildshader.uniformLocation("watertiles"), 0);

            // draw each set of triangles
            glBindTexture(GL_TEXTURE_2D_ARRAY, outbuildtextures[unit]);
            outbuildBuffers.get(unit).bind();
            glDrawArrays(GL_TRIANGLES, 0, outbuildVertices.get(unit).size());
            drawcalls++;
        }

        // unload
        outbuildshader.unuse();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);

        //end terrain debug
        endWireframe();
        checkGlErrors("DrawOutdoorBuildings");

        applyBuildingBloodsplats();
    }

    private void buildOutbuildTextures() {
        // initialize vertex vectors
        for (int i = 0; i < 16; i++)
            outbuildVertices.get(i).clear();

        reserveWaterLayers(outbuildtexturewidths, outbuildtextureheights, numoutbuildtexloaded, outbuildtexmap);

        for (BSPModel model : pOutdoor.pBModels) {
            for (int faceId : model.faces) {
                BLVFace face = pOutdoor.faces.get(faceId);
                if (face.invisible())
                    continue;

                // TODO(yoctozepto, pskelton): we should probably try to handle these faces as they are otherwise marked as visible (see also BSPRenderer)
                addFaceTextures(face, outbuildtexturewidths, outbuildtextureheights, numoutbuildtexloaded,
                        outbuildtexmap, "draw building");
            }
        }

        createFaceTextureArrays(outbuildBuffers, outbuildtextures, outbuildtexturewidths, outbuildtextureheights,
                numoutbuildtexloaded, outbuildtexmap);
    }

    private void applyBuildingBloodsplats() {
        // TODO(pskelton): clean up
        // need to stack decals
        if (decal_builder.bloodsplat_container.uNumBloodsplats == 0)
            return;

        for (BSPModel model : pOutdoor.pBModels) {
            // check for any splat in this models box - if not continue
            boolean found = false;
            for (int splat = 0; splat < decal_builder.bloodsplat_container.uNumBloodsplats; ++splat) {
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

                float _f1 = face.facePlane.normal().dot(pOutdoor.vSunlight);
                int dimming_level = Math.clamp((int) (20.0 - Math.floor(20.0 * _f1 + 0.5f)), 0, 31);

                for (int i = 0; i < face.vertexIds.length; i++)
                    array_73D150[i].vWorldPosition = pOutdoor.vertices.get(face.vertexIds[i]);

                for (int i = 0; i < face.vertexIds.length; i++) {
                    VertexRenderList[i] = array_73D150[i].copy();
                    VertexRenderList[i]._rhw = (float) (1.0 / (array_73D150[i].vWorldViewPosition.x() + 0.0000001));
                }

                decal_builder.applyBloodsplatDecalsToFace(face);
                if (decal_builder.uNumSplatsThisFace > 0) {
                    decal_builder.buildAndApplyDecals(31 - dimming_level,
                            Flags.of(LocationFlag.LocationBuildings), face.facePlane, face.vertexIds.length,
                            VertexRenderList, (byte) 0, -1);
                }
            }
        }
    }

    // The parts of pBspRenderer that DrawIndoorFaces reads.
    record BspView(int[] faceIds, int[] nodeSectorIds, Planef[][] nodeFrustums, int[] visibleSectorIds) {}

    static BspView bspRenderer() {
        int[] faceIds = new int[pBspRenderer.num_faces];
        for (int i = 0; i < faceIds.length; i++)
            faceIds[i] = pBspRenderer.faces[i].uFaceID;

        int[] nodeSectorIds = new int[pBspRenderer.num_nodes];
        for (int i = 0; i < nodeSectorIds.length; i++)
            nodeSectorIds[i] = pBspRenderer.nodes[i].uSectorID;

        Planef[][] nodeFrustums = new Planef[Math.max(pBspRenderer.num_nodes, 1)][]; // Node zero is the camera.
        for (int i = 0; i < nodeFrustums.length; i++)
            nodeFrustums[i] = pBspRenderer.nodes[i].ViewportNodeFrustum;

        return new BspView(faceIds, nodeSectorIds, nodeFrustums, Arrays.copyOf(
                pBspRenderer.pVisibleSectorIDs_toDrawDecorsActorsEtcFrom, pBspRenderer.uNumVisibleNotEmptySectors));
    }

    static boolean isFaceFacedToCamera(BLVFace pFace) {
        return pFace.facePlane.signedDistanceTo(RendererCamera.current().vCameraPos()) > 0.0f;
    }

    // Returns the vertex count of the clipped face written into {@code outVertices}.
    static int clipFaceToFrustum(RenderVertexSoft[] inVertices, int count, RenderVertexSoft[] outVertices,
            Planef[] frustum) {
        return pCamera3D.clipFaceToFrustum(inVertices, count, outVertices, frustum).uNumVertices();
    }

    static void viewTransformAndProject(RenderVertexSoft[] vertices, int count) {
        pCamera3D.viewTransform(vertices, count);
        pCamera3D.project(vertices, count, false);
    }

    static void setCameraToParty() {
        pCamera3D._viewPitch = pParty._viewPitch;
        pCamera3D._viewYaw = pParty._viewYaw;
    }

    @Override
    public void drawIndoorFaces() {
        glEnable(GL_CULL_FACE);

        glCullFace(GL_BACK);
        glFrontFace(GL_CCW);

        setOrthoProjection(true);
        setOrthoModelview();

        set3dProjectionMatrix();
        set3dModelviewMatrix();

        if (!bspBuffers.get(0).isValid())
            buildBspTextures();

        BspView bsp = bspRenderer();

        // update verts - blank store
        for (int i = 0; i < 16; i++)
            bspVertices.get(i).clear();

        for (int uFaceID : bsp.faceIds()) {
            BLVFace face = pIndoor.faces.get(uFaceID);

            float skymodtimex = 0;
            float skymodtimey = 0;
            if (face.indoorSky()) {
                if (face.polygonType != PolygonType.POLYGON_InBetweenFloorAndWall
                        && face.polygonType != PolygonType.POLYGON_Floor) {
                    // draw forced perspective sky
                    drawIndoorSky(uFaceID);
                    continue;
                } else {
                    // TODO(pskelton): check tickcount usage here
                    Vec3f cameraPos = RendererCamera.current().vCameraPos();
                    skymodtimex = (platform.tickCount() / 32.0f) - cameraPos.x();
                    skymodtimey = (platform.tickCount() / 32.0f) + cameraPos.y();
                }
            }

            ++pBLVRenderParams.uNumFacesRenderedThisFrame;

            // -1 for animated faces, and for faces retextured since the texture arrays were built.
            if (face.isAnimated() || face.texlayer == -1)
                findFaceTexture(face, bsptexmap);

            List<OpenGLShaderParams.ShaderVertex> vertices = bspVertices.get(face.texunit);
            int first = vertices.size();
            addFaceVertices(vertices, pIndoor.vertices, face, face.texlayer, faceAttribFlags(face));

            if (face.indoorSky()) {
                for (OpenGLShaderParams.ShaderVertex v : vertices.subList(first, vertices.size())) {
                    v.texuv = new Vec2f((skymodtimex + v.texuv.x()) * 0.25f, (skymodtimey + v.texuv.y()) * 0.25f);
                }
            }
        }

        for (int l = 0; l < 16; l++)
            if (!bspVertices.get(l).isEmpty())
                bspBuffers.get(l).update(bspVertices.get(l));

        glBindBuffer(GL_ARRAY_BUFFER, 0);

        // terrain debug
        beginWireframe();

        for (int unit = 0; unit < 16; unit++) {
            glActiveTexture(GL_TEXTURE0 + unit);
            glBindTexture(GL_TEXTURE_2D_ARRAY, bsptextures[unit]);
        }

        bspshader.use();

        // set base uniforms
        OpenGLShaderParams.BSPUniforms uniforms = new OpenGLShaderParams.BSPUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.cameraPos = RendererCamera.current().vCameraPos();
        uniforms.gamma = gamma;
        uniforms.waterframe = waterAnimationFrame();
        uniforms.flowtimer = (int) (animTimer.time().realtimeMilliseconds() >> 4);
        uniforms.flowtimerms = (int) animTimer.time().realtimeMilliseconds();

        // lighting stuff
        int mintest = 0;
        for (BLVSector sector : pIndoor.sectors)
            mintest = Math.max(mintest, sector.minAmbientLightLevel);
        int uCurrentAmbientLightLevel = (DEFAULT_AMBIENT_LIGHT_LEVEL + mintest);
        float ambient = (248.0f - (uCurrentAmbientLightLevel << 3)) / 255.0f;
        float diffuseon = 0.0f;

        uniforms.sun.direction = new Vec3f(0, 0, 0);
        uniforms.sun.ambient = new Colorf(ambient, ambient, ambient);
        uniforms.sun.diffuse = new Colorf(diffuseon * (ambient + 0.3f), diffuseon * (ambient + 0.3f),
                diffuseon * (ambient + 0.3f));
        uniforms.sun.specular = new Colorf(diffuseon * 1.0f, diffuseon * 0.8f, 0.0f);

        uniforms.numPointLights = setIndoorPointLights(uniforms.pointLights, bsp);
        uniforms.submit(bspshader);

        // toggle for water faces or not
        glUniform1i(bspshader.uniformLocation("watertiles"), 1);

        glActiveTexture(GL_TEXTURE0);

        for (int unit = 0; unit < 16; unit++) {
            if (unit == 1)
                glUniform1i(bspshader.uniformLocation("watertiles"), 0);

            // draw each set of triangles
            glBindTexture(GL_TEXTURE_2D_ARRAY, bsptextures[unit]);
            bspBuffers.get(unit).bind();
            glDrawArrays(GL_TRIANGLES, 0, bspVertices.get(unit).size());
            drawcalls++;
        }

        bspshader.unuse();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);

        // indoor sky drawing
        if (!forcePerVertices.isEmpty()) {
            // set forced matrixs
            setOrthoProjection(true);
            setOrthoModelview();

            SkyBillboard.calcSkyFrustumVec(1, 0, 0, 0, 1, 0);

            drawForcePerVerts();

            set3dProjectionMatrix();
            set3dModelviewMatrix();
        }

        //end terrain debug
        endWireframe();
        checkGlErrors("DrawIndoorFaces");

        applyIndoorBloodsplats(bsp, uCurrentAmbientLightLevel);
    }

    private void buildBspTextures() {
        // initialize vertex vectors
        for (int i = 0; i < 16; i++)
            bspVertices.get(i).clear();

        reserveWaterLayers(bsptexturewidths, bsptextureheights, bsptexloaded, bsptexmap);

        for (BLVFace face : pIndoor.faces) {
            if (face.isPortal())
                continue;

            // TODO(yoctozepto, pskelton): we should probably try to handle these faces as they are otherwise marked as visible (see also BSPRenderer)
            addFaceTextures(face, bsptexturewidths, bsptextureheights, bsptexloaded, bsptexmap, "draw indoor faces");
        }

        createFaceTextureArrays(bspBuffers, bsptextures, bsptexturewidths, bsptextureheights, bsptexloaded,
                bsptexmap);
    }

    private void applyIndoorBloodsplats(BspView bsp, int uCurrentAmbientLightLevel) {
        // stack decals start
        if (decal_builder.bloodsplat_container.uNumBloodsplats == 0)
            return;
        RenderVertexSoft[] static_vertices_buff_in = vertexArray(64); // buff in

        // loop over faces
        for (BLVFace pface : pIndoor.faces) {
            if (pface.isPortal())
                continue;
            // TODO(yoctozepto, pskelton): we should probably try to handle these faces as they are otherwise marked as visible (see also BSPRenderer)
            if (pface.getTexture() == null)
                continue;

            // check if faces is visible
            if (!contains(bsp.visibleSectorIds(), pface.sectorId))
                continue;

            decal_builder.applyBloodsplatDecalsToFace(pface);
            if (decal_builder.uNumSplatsThisFace == 0)
                continue;

            // copy to buff in
            for (int i = 0; i < pface.vertexIds.length; ++i) {
                static_vertices_buff_in[i].vWorldPosition = pIndoor.vertices.get(pface.vertexIds[i]);
                static_vertices_buff_in[i].u = pface.textureUs[i];
                static_vertices_buff_in[i].v = pface.textureVs[i];
            }

            // blood draw
            decal_builder.buildAndApplyDecals(uCurrentAmbientLightLevel, Flags.of(LocationFlag.LocationIndoors),
                    pface.facePlane, pface.vertexIds.length, static_vertices_buff_in, (byte) 0, pface.sectorId);
        }
    }

    static void reserveWaterLayers(int[] widths, int[] heights, int[] loaded, Map<String, Integer> texmap) {
        // reserve first 7 layers for water tiles in unit 0
        GraphicsImage wtrtexture = assets.getBitmap("HDWTR000");
        widths[0] = wtrtexture.width();
        heights[0] = wtrtexture.height();

        for (int buff = 0; buff < 7; buff++) {
            String container_name = String.format("HDWTR%03d", buff);
            texmap.putIfAbsent(container_name, texmap.size());
            loaded[0]++;
        }
    }

    /**
     * Assigns texture array layers to all frames of the face's texture, and stores the last one in the face.
     *
     * @param face                          Face to process.
     * @param widths                        Texture width of each array unit.
     * @param heights                       Texture height of each array unit.
     * @param loaded                        Number of layers in each array unit.
     * @param texmap                        Texture name to {@code unit << 8 | layer}.
     * @param context                       Caller name for warnings.
     */
    static void addFaceTextures(BLVFace face, int[] widths, int[] heights, int[] loaded,
            Map<String, Integer> texmap, String context) {
        GraphicsImage tex = face.getTexture();
        if (tex == null)
            return;

        String texname = tex.name();

        Duration animLength = new Duration();
        Duration frame = new Duration();
        if (face.isAnimated()) {
            tex = TextureFrameTable.pTextureFrameTable.animationFrame(face.animationId, frame);
            animLength = TextureFrameTable.pTextureFrameTable.animationLength(face.animationId);
            texname = tex.name();
        }

        int texunit = 0;
        int texlayer = 0;

        // loop while running down animlength with frame animtimes
        do {
            // check if tile->name is already in list
            Integer unitlayer = texmap.get(texname);
            if (unitlayer != null) {
                // TODO(pskelton): make this a pair/struct rather than encoding
                texlayer = unitlayer & 0xFF;
                texunit = (unitlayer & 0xFF00) >> 8;
            } else if (texname.equals("wtrtyl")) {
                // water tile
                texunit = 0;
                texlayer = 0;
            } else {
                // else need to add it
                GraphicsImage thistexture = assets.getBitmap(texname);
                int width = thistexture.width();
                int height = thistexture.height();
                // check size to see what unit it needs
                int i;
                for (i = 0; i < 16; i++)
                    if ((widths[i] == width && heights[i] == height) || widths[i] == 0)
                        break;

                if (i == 16) {
                    mmWarning("Texture unit full - {}!", context);
                    texunit = 0;
                    texlayer = 0;
                } else {
                    if (widths[i] == 0) {
                        widths[i] = width;
                        heights[i] = height;
                    }

                    texunit = i;
                    texlayer = loaded[i];

                    if (loaded[i] < 256) {
                        // encode unit and layer together
                        texmap.put(texname, (texunit << 8) | texlayer);
                        loaded[i]++;
                    } else {
                        mmWarning("Texture layer full - {}!", context);
                        texunit = 0;
                        texlayer = 0;
                    }
                }
            }

            if (face.isAnimated()) {
                // TODO(pskelton): any instances where animTime is not consistent would need checking
                frame = frame.plus(TextureFrameTable.pTextureFrameTable.animationFrameLength(face.animationId));
                tex = TextureFrameTable.pTextureFrameTable.animationFrame(face.animationId, frame);
                if (tex == null)
                    break;
                texname = tex.name();
            }
        } while (animLength.compareTo(frame) > 0);

        face.texunit = texunit;
        face.texlayer = texlayer;
    }

    static void findFaceTexture(BLVFace face, Map<String, Integer> texmap) {
        Integer unitlayer = texmap.get(face.getTexture().name());
        if (unitlayer != null) {
            face.texlayer = unitlayer & 0xFF;
            face.texunit = (unitlayer & 0xFF00) >> 8;
        } else {
            mmWarning("Texture not found in map!");
            // TODO(pskelton): set to water for now - fountains in walls of mist
            face.texlayer = 0;
            face.texunit = 0;
        }
    }

    private static void createFaceTextureArrays(List<OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex>> buffers,
            int[] textures, int[] widths, int[] heights, int[] loaded, Map<String, Integer> texmap) {
        for (int l = 0; l < 16; l++)
            buffers.get(l).reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.ShaderVertex.LAYOUT);

        // loop over all units
        for (int unit = 0; unit < 16; unit++) {
            assert loaded[unit] <= 256;
            // skip if textures are empty
            if (loaded[unit] == 0)
                continue;

            textures[unit] = createTextureArray(widths[unit], heights[unit], loaded[unit]);
            for (Map.Entry<String, Integer> entry : texmap.entrySet()) {
                int comb = entry.getValue();
                int tlayer = comb & 0xFF;
                int tunit = (comb & 0xFF00) >> 8;

                if (tunit == unit)
                    uploadTextureArrayLayer(tlayer, assets.getBitmap(entry.getKey()).rgba(), widths[unit],
                            heights[unit]);
            }
            finishTextureArray(GL_REPEAT);
        }
    }

    private static int createTextureArray(int width, int height, int layers) {
        int texture = glGenTextures();
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D_ARRAY, texture);
        // create blank memory for later texture submission
        glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, width, height, layers, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        return texture;
    }

    private static void uploadTextureArrayLayer(int layer, RgbaImage image, int width, int height) {
        // A smaller image would make glTexSubImage3D read past the end of its pixels.
        assert image.width() >= width && image.height() >= height;
        glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, width, height, 1, GL_RGBA, GL_UNSIGNED_BYTE,
                image.pixels());
    }

    private static void finishTextureArray(int wrap) {
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, wrap);
        glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, wrap);
        glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
    }

    static int faceAttribFlags(BLVFace face) {
        int attribflags = 0;

        if (face.attributes.has(FaceAttribute.FACE_IsFluid))
            attribflags |= 2;

        if (face.attributes.has(FaceAttribute.FACE_FlowDown)) {
            attribflags |= 0x400;
        } else if (face.attributes.has(FaceAttribute.FACE_FlowUp)) {
            attribflags |= 0x800;
        }

        if (face.attributes.has(FaceAttribute.FACE_FlowRight)) {
            attribflags |= 0x2000;
        } else if (face.attributes.has(FaceAttribute.FACE_FlowLeft)) {
            attribflags |= 0x1000;
        }

        if (face.attributes.has(FaceAttribute.FACE_IsLava))
            attribflags |= 0x4000;

        if (face.attributes.has(FaceAttribute.FACE_OUTLINED)
                || (face.attributes.has(FaceAttribute.FACE_IsSecret) && engine.is_saturate_faces))
            attribflags |= 0x00010000;

        return attribflags;
    }

    static void addFaceVertices(List<OpenGLShaderParams.ShaderVertex> out, List<Vec3f> positions,
            BLVFace face, int texlayer, int attribflags) {
        for (int z = 0; z < (face.vertexIds.length - 2); z++) {
            // 123, 134, 145, 156..
            // copy first
            out.add(faceVertex(positions, face, 0, texlayer, attribflags));
            // copy other two (z+1)(z+2)
            for (int i = 1; i < 3; ++i)
                out.add(faceVertex(positions, face, z + i, texlayer, attribflags));
        }
    }

    private static OpenGLShaderParams.ShaderVertex faceVertex(List<Vec3f> positions, BLVFace face, int index,
            int texlayer, int attribflags) {
        OpenGLShaderParams.ShaderVertex v = new OpenGLShaderParams.ShaderVertex();
        v.pos = positions.get(face.vertexIds[index]);
        v.texuv = new Vec2f(face.textureUs[index] + face.textureDeltaU, face.textureVs[index] + face.textureDeltaV);
        v.texturelayer = texlayer;
        v.normal = face.facePlane.normal();
        v.attribs = attribflags;
        return v;
    }

    static boolean contains(int[] values, int value) {
        for (int v : values)
            if (v == value)
                return true;
        return false;
    }

    @Override
    public void initialize() {
        super.initialize();

        if (window == null)
            throw new OeException("Cannot initialize the renderer without a window");

        PlatformOpenGLOptions opts = new PlatformOpenGLOptions();

        // Set it only on startup as currently we don't support multiple contexts to be able to switch OpenGL<->OpenGLES in the middle of runtime.
        OpenGLES = config.graphics.Renderer.value() == RendererType.RENDERER_OPENGL_ES;

        if (!OpenGLES) {
            // Use OpenGL 4.1 core
            opts.versionMajor = 4;
            opts.versionMinor = 1;
            opts.profile = PlatformOpenGLProfile.GL_PROFILE_CORE;
        } else {
            // Use OpenGL ES 3.2
            opts.versionMajor = 3;
            opts.versionMinor = 2;
            opts.profile = PlatformOpenGLProfile.GL_PROFILE_ES;
        }

        // Turn on 24bit Z buffer.
        // You may need to change this to 16 or 32 for your system
        opts.depthBits = 24;
        opts.stencilBits = 8;

        opts.vsyncMode = config.graphics.VSync.value()
                ? PlatformVSyncMode.GL_VSYNC_ADAPTIVE : PlatformVSyncMode.GL_VSYNC_NONE;

        application.initializeOpenGLContext(opts);

        Gl.createCapabilities(openGLContext, OpenGLES);

        mmInfo("OpenGL version: {}.{}", glGetInteger(GL_MAJOR_VERSION), glGetInteger(GL_MINOR_VERSION));
        mmInfo("OpenGL version string: {}", glGetStringSafe(GL_VERSION));
        mmInfo("GLSL version: {}", glGetStringSafe(GL_SHADING_LANGUAGE_VERSION));
        // TODO(captainurist): this is probably the place to check OpenGL version & exit.
        //                     jenroth requires opengl core 4.1 or opengles 3.2 capable gpu to run.

        initImGui();

        if (!reinitialize(true))
            throw new OeException("Renderer failed to initialize");
    }

    private static String glGetStringSafe(int id) {
        String result = glGetString(id);
        return result != null ? result : "???";
    }

    private void initImGui() {
        ImGui.createContext();
        ImGuiIO io = ImGui.getIO();
        io.setIniFilename(null);
        io.addConfigFlags(ImGuiConfigFlags.NavEnableKeyboard);     // Enable Keyboard Controls
        io.addConfigFlags(ImGuiConfigFlags.NavEnableGamepad);      // Enable Gamepad Controls
        io.addConfigFlags(ImGuiConfigFlags.DockingEnable);         // IF using Docking Branch
        io.addConfigFlags(ImGuiConfigFlags.NoMouseCursorChange);   // Dont allow ImGui to modify mouse cursor

        imguiPlatform = new ImGuiImplSdl3();
        imguiPlatform.initForOpenGL(window.nativeHandle(), openGLContext.nativeHandle());
        imguiRenderer = OpenGLES ? new ImGuiImplGles3() : new ImGuiImplGl3();
        imguiRenderer.init();

        // Set ImGui Style
        ImGuiStyle style = ImGui.getStyle();
        style.setColor(ImGuiCol.Text, 1.00f, 1.00f, 1.00f, 1.00f);
        style.setColor(ImGuiCol.TextDisabled, 0.50f, 0.50f, 0.50f, 1.00f);
        style.setColor(ImGuiCol.WindowBg, 0.06f, 0.06f, 0.06f, 0.94f);
        style.setColor(ImGuiCol.ChildBg, 1.00f, 1.00f, 1.00f, 0.00f);
        style.setColor(ImGuiCol.PopupBg, 0.08f, 0.08f, 0.08f, 0.94f);
        style.setColor(ImGuiCol.Border, 0.43f, 0.43f, 0.50f, 0.50f);
        style.setColor(ImGuiCol.BorderShadow, 0.00f, 0.00f, 0.00f, 0.00f);
        style.setColor(ImGuiCol.FrameBg, 0.20f, 0.21f, 0.22f, 0.54f);
        style.setColor(ImGuiCol.FrameBgHovered, 0.40f, 0.40f, 0.40f, 0.40f);
        style.setColor(ImGuiCol.FrameBgActive, 0.18f, 0.18f, 0.18f, 0.67f);
        style.setColor(ImGuiCol.TitleBg, 0.04f, 0.04f, 0.04f, 1.00f);
        style.setColor(ImGuiCol.TitleBgActive, 0.29f, 0.29f, 0.29f, 1.00f);
        style.setColor(ImGuiCol.TitleBgCollapsed, 0.00f, 0.00f, 0.00f, 0.51f);
        style.setColor(ImGuiCol.MenuBarBg, 0.14f, 0.14f, 0.14f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarBg, 0.02f, 0.02f, 0.02f, 0.53f);
        style.setColor(ImGuiCol.ScrollbarGrab, 0.31f, 0.31f, 0.31f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarGrabHovered, 0.41f, 0.41f, 0.41f, 1.00f);
        style.setColor(ImGuiCol.ScrollbarGrabActive, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.CheckMark, 0.94f, 0.94f, 0.94f, 1.00f);
        style.setColor(ImGuiCol.SliderGrab, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.SliderGrabActive, 0.86f, 0.86f, 0.86f, 1.00f);
        style.setColor(ImGuiCol.Button, 0.44f, 0.44f, 0.44f, 0.40f);
        style.setColor(ImGuiCol.ButtonHovered, 0.46f, 0.47f, 0.48f, 1.00f);
        style.setColor(ImGuiCol.ButtonActive, 0.42f, 0.42f, 0.42f, 1.00f);
        style.setColor(ImGuiCol.Header, 0.70f, 0.70f, 0.70f, 0.31f);
        style.setColor(ImGuiCol.HeaderHovered, 0.70f, 0.70f, 0.70f, 0.80f);
        style.setColor(ImGuiCol.HeaderActive, 0.48f, 0.50f, 0.52f, 1.00f);
        style.setColor(ImGuiCol.Separator, 0.43f, 0.43f, 0.50f, 0.50f);
        style.setColor(ImGuiCol.SeparatorHovered, 0.72f, 0.72f, 0.72f, 0.78f);
        style.setColor(ImGuiCol.SeparatorActive, 0.51f, 0.51f, 0.51f, 1.00f);
        style.setColor(ImGuiCol.ResizeGrip, 0.91f, 0.91f, 0.91f, 0.25f);
        style.setColor(ImGuiCol.ResizeGripHovered, 0.81f, 0.81f, 0.81f, 0.67f);
        style.setColor(ImGuiCol.ResizeGripActive, 0.46f, 0.46f, 0.46f, 0.95f);
        style.setColor(ImGuiCol.PlotLines, 0.61f, 0.61f, 0.61f, 1.00f);
        style.setColor(ImGuiCol.PlotLinesHovered, 1.00f, 0.43f, 0.35f, 1.00f);
        style.setColor(ImGuiCol.PlotHistogram, 0.73f, 0.60f, 0.15f, 1.00f);
        style.setColor(ImGuiCol.PlotHistogramHovered, 1.00f, 0.60f, 0.00f, 1.00f);
        style.setColor(ImGuiCol.TextSelectedBg, 0.87f, 0.87f, 0.87f, 0.35f);
        style.setColor(ImGuiCol.ModalWindowDimBg, 0.80f, 0.80f, 0.80f, 0.35f);
        style.setColor(ImGuiCol.DragDropTarget, 1.00f, 1.00f, 0.00f, 0.90f);
        style.setColor(ImGuiCol.NavCursor, 0.60f, 0.60f, 0.60f, 1.00f);
        style.setColor(ImGuiCol.NavWindowingHighlight, 1.00f, 1.00f, 1.00f, 0.70f);
    }

    private void shutdownImGui() {
        if (imguiRenderer == null)
            return;

        imguiRenderer.shutdown();
        imguiPlatform.shutdown();
        ImGui.destroyContext();
        imguiRenderer = null;
        imguiPlatform = null;
    }

    @Override
    public boolean reinitialize(boolean firstInit) {
        super.reinitialize(firstInit);
        outputFramebuffer = framebufferSize(outputPresent, outputRender,
                config.graphics.RenderWidth.value(), config.graphics.RenderHeight.value());

        glClearColor(0.0f, 0.0f, 0.0f, 1.0f);       // Black Background
        glClearDepthf(1.0f);

        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);

        if (firstInit) // Clear only on first init as it will introduce brief black artifacts on window resize.
            glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        glDeleteFramebuffers(framebuffer);
        glDeleteTextures(framebufferTextures);

        framebuffer = glGenFramebuffers();
        glGenTextures(framebufferTextures);

        glBindTexture(GL_TEXTURE_2D, framebufferTextures[0]);
        setTextureFilter(GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_BORDER);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_BORDER);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, outputFramebuffer.w(), outputFramebuffer.h(), 0, GL_RGBA,
                GL_UNSIGNED_BYTE, (ByteBuffer) null);
        glBindTexture(GL_TEXTURE_2D, 0);

        glBindTexture(GL_TEXTURE_2D, framebufferTextures[1]);
        setTextureFilter(GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, outputFramebuffer.w(), outputFramebuffer.h(), 0,
                GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, (ByteBuffer) null);
        glBindTexture(GL_TEXTURE_2D, 0);

        glViewport(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
        glScissor(0, 0, outputFramebuffer.w(), outputFramebuffer.h());
        glEnable(GL_SCISSOR_TEST);

        this.clipRect = new Recti(new Vec2i(0, 0), outputRender);

        // PostInitialization();

        // check gpu gl capability params
        assert glGetInteger(GL_MAX_TEXTURE_SIZE) >= 512;
        assert glGetInteger(GL_MAX_ARRAY_TEXTURE_LAYERS) >= 256;
        assert glGetInteger(GL_MAX_TEXTURE_IMAGE_UNITS) >= 16;
        assert glGetInteger(GL_MAX_FRAGMENT_UNIFORM_COMPONENTS) >= 1024;
        assert glGetInteger(GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS) >= 80;

        checkGlErrors("Reinitialize");

        if (firstInit && !reloadShaders())
            return false;

        if (config.window.ReloadTex.value()) {
            // Added config option for this - may not always be required - #199 no longer replicates on windows??
            // TODO(pskelton): Needs testings on other platforms
            assets.releaseAllTextures();
            releaseTerrain();
            releaseBSP();
        }

        return true;
    }

    private record ShaderInfo(OpenGLShader shader, String fileName, String readableName) {}

    @Override
    public boolean reloadShaders() {
        mmInfo("Reloading shaders...");

        releaseTerrain();
        releaseBSP();

        textBuffer.reset();
        textVertices.clear();

        lineBuffer.reset();
        lineVertices.clear();

        twodBuffer.reset();
        twodVertices.clear();

        billboardBuffer.reset();
        if (paltex2D != 0) {
            glDeleteTextures(paltex2D);
            paltex2D = 0;
        }
        billboardVertices.clear();

        decalBuffer.reset();
        decalVertices.clear();

        forcePerBuffer.reset();
        forcePerVertices.clear();

        List<ShaderInfo> shaders = List.of(
                new ShaderInfo(terrainshader, "glterrain", "Terrain"),
                new ShaderInfo(outbuildshader, "gloutbuild", "Outdoor buildings"),
                new ShaderInfo(bspshader, "glbspshader", "Indoor BSP"),
                new ShaderInfo(textshader, "gltextshader", "Text"),
                new ShaderInfo(lineshader, "gllinesshader", "Lines"),
                new ShaderInfo(twodshader, "gltwodshader", "2D"),
                new ShaderInfo(billbshader, "glbillbshader", "Billboards"),
                new ShaderInfo(decalshader, "gldecalshader", "Decals"),
                new ShaderInfo(forcepershader, "glforcepershader", "Forced perspective"));

        SubFileSystem shadersFs = new SubFileSystem("shaders", EngineFileSystem.dfs);

        for (ShaderInfo info : shaders) {
            if (!info.shader().load(shadersFs.read(info.fileName() + ".vert"), shadersFs.read(info.fileName() + ".frag"),
                    OpenGLES, shadersFs)) {
                platform.showMessageBox("CRITICAL ERROR: shader compilation failure", info.readableName()
                        + " shader failed to compile!\nPlease consult the log and consider issuing a bug report!");
                return false;
            }
        }

        mmInfo("Shaders reloaded.");
        return true;
    }

    @Override
    public void beginOverlays() {
        imguiRenderer.newFrame();
        // we assume we're always running with SDL
        imguiPlatform.newFrame();
        ImGui.newFrame();
    }

    @Override
    public void endOverlays() {
        ImGui.render();
        window.setTextInputEnabled(ImGui.getIO().getWantTextInput()); // imgui-java's SDL3 backend never does this.
        imguiRenderer.renderDrawData(ImGui.getDrawData());
    }

    @Override
    public void releaseTerrain() {
        terraintexmap.clear();

        for (int i = 0; i < 8; i++) {
            glDeleteTextures(terraintextures[i]);
            terraintextures[i] = 0;
            numterraintexloaded[i] = 0;
            terraintexturesizes[i] = 0;
        }

        terrainBuffer.reset();

        outbuildtexmap.clear();

        for (int i = 0; i < 16; i++) {
            glDeleteTextures(outbuildtextures[i]);
            outbuildtextures[i] = 0;
            numoutbuildtexloaded[i] = 0;
            outbuildtexturewidths[i] = 0;
            outbuildtextureheights[i] = 0;
            outbuildBuffers.get(i).reset();
            outbuildVertices.get(i).clear();
        }
    }

    @Override
    public void releaseBSP() {
        bsptexmap.clear();

        for (int i = 0; i < 16; i++) {
            glDeleteTextures(bsptextures[i]);
            bsptextures[i] = 0;
            bsptexloaded[i] = 0;
            bsptexturewidths[i] = 0;
            bsptextureheights[i] = 0;
            bspBuffers.get(i).reset();
            bspVertices.get(i).clear();
        }
    }

    @Override
    public void drawTwodVerts() {
        if (twodVertices.isEmpty())
            return;

        Recti savedClipRect = this.clipRect;
        resetUIClipRect();
        setOrthoProjection(false);

        if (!twodBuffer.isValid())
            twodBuffer.reset(GL_DYNAMIC_DRAW, OpenGLShaderParams.TwoDVertex.LAYOUT);

        ensurePaletteTexture();

        twodBuffer.update(twodVertices);
        twodBuffer.bind();

        twodshader.use();

        // set sampler to palette
        glActiveTexture(GL_TEXTURE0 + PALETTE_TEXTURE_UNIT);
        glBindTexture(GL_TEXTURE_2D, paltex2D);

        glActiveTexture(GL_TEXTURE0);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        OpenGLShaderParams.TwoDUniforms uniforms = new OpenGLShaderParams.TwoDUniforms();
        uniforms.projection.set(projmat);
        uniforms.view.set(viewmat);
        uniforms.paltex2D = PALETTE_TEXTURE_UNIT;
        uniforms.submit(twodshader);

        int offset = 0;
        while (offset < twodVertices.size()) {
            // set texture
            OpenGLShaderParams.TwoDVertex first = twodVertices.get(offset);
            float thistex = first.texid;
            glBindTexture(GL_TEXTURE_2D, (int) first.texid);
            setTextureFilter(first.paletteid != 0 ? GL_NEAREST : GL_LINEAR);

            int cnt = 0;
            do {
                cnt++;
                if (offset + (6 * cnt) >= twodVertices.size())
                    break;
            } while (twodVertices.get(offset + (cnt * 6)).texid == thistex);

            glDrawArrays(GL_TRIANGLES, offset, (6 * cnt));
            drawcalls++;

            offset += (6 * cnt);
        }

        twodshader.unuse();
        OpenGLVertexBuffer.unbind();

        twodVertices.clear();
        setUIClipRect(savedClipRect);
        setTextureFilter(GL_LINEAR);
        checkGlErrors("DrawTwodVerts");
    }

    private static void setTextureFilter(int filter) {
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
    }

    private void bindRenderFramebuffer() {
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, framebuffer);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, framebufferTextures[0], 0);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, framebufferTextures[1], 0);
    }

    private void copyFog(OpenGLShaderParams.FogUniforms dst) {
        dst.color = fog.color;
        dst.weakDensity = fog.weakDensity;
        dst.strongDensity = fog.strongDensity;
        dst.weakDistance = fog.weakDistance;
        dst.strongDistance = fog.strongDistance;
        dst.clipDistance = fog.clipDistance;
    }

    private void beginWireframe() {
        setTerrainPolygonMode(GL_LINE);
    }

    private void endWireframe() {
        setTerrainPolygonMode(GL_FILL);
    }

    private void setTerrainPolygonMode(int mode) {
        // TODO: OpenGL ES doesn't provide wireframe functionality so enable it only for classic OpenGL for now
        if (config.debug.Terrain.value() && !OpenGLES)
            glPolygonMode(GL_FRONT_AND_BACK, mode);
    }

    static int waterAnimationFrame() {
        // Water animation in vanilla was borked, or so it seems. Water has 7 frames, frame durations are:
        //
        // Frame    0       1       2       3       4       5       6       Total
        // Vanilla  1/12s   1/6s    1/6s    1/6s    1/6s    1/6s    1/12s   1s
        // OE       1/7s    1/7s    1/7s    1/7s    1/7s    1/7s    1/7s    1s
        return (int) Math.floor((animTimer.time().realtimeSecondsFloat() % 1.0f) * 7.0f);
    }

    // LWJGL has no post-call hook, so errors are drained here and name the calling function.
    private static void checkGlErrors(String name) {
        for (int err = glGetError(); err != GL_NO_ERROR; err = glGetError()) {
            String error = switch (err) {
                case GL_INVALID_OPERATION -> "INVALID_OPERATION";
                case GL_INVALID_ENUM -> "INVALID_ENUM";
                case GL_INVALID_VALUE -> "INVALID_VALUE";
                case GL_OUT_OF_MEMORY -> "OUT_OF_MEMORY";
                case GL_INVALID_FRAMEBUFFER_OPERATION -> "INVALID_FRAMEBUFFER_OPERATION";
                default -> "Unknown Error";
            };
            mmWarning("OpenGL error ({}): {} from function {}", err, error, name);
        }
    }

    private static void checkGlFramebuffer(String name) {
        int status = glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER);
        String error = switch (status) {
            case GL_FRAMEBUFFER_UNDEFINED -> "framebuffer is undefined";
            case GL_FRAMEBUFFER_INCOMPLETE_ATTACHMENT -> "framebuffer has missing attachment";
            case GL_FRAMEBUFFER_INCOMPLETE_MISSING_ATTACHMENT -> "framebuffer has incomplete attachment";
            case GL_FRAMEBUFFER_UNSUPPORTED -> "framebuffer is unsupported";
            case GL_FRAMEBUFFER_INCOMPLETE_MULTISAMPLE -> "framebuffer has incomplete multisample";
            case 0 -> "unknown error";
            default -> null;
        };
        if (error != null)
            mmWarning("OpenGL Framebuffer error ({}): {} from function {}", status, error, name);
    }

    static float outdoorSunAmbient() {
        float ambient = pParty.uCurrentMinute + pParty.uCurrentHour * 60.0f;  // 0 - > 1439
        return (float) (0.15 + (Math.sin(((ambient - 360.0f) * 2 * Math.PI) / 1440) + 1) * 0.27f);
    }

    static void setOutdoorSunlight(OpenGLShaderParams.SunLightUniform sun) {
        float ambient = outdoorSunAmbient();
        float diffuseon = pWeather.bNight ? 0 : 1;
        float diffuse = diffuseon * (ambient + 0.3f);

        sun.direction = pOutdoor.vSunlight;
        sun.ambient = new Colorf(ambient, ambient, ambient);
        sun.diffuse = new Colorf(diffuse, diffuse, diffuse);
        sun.specular = new Colorf(0.0f, 0.0f, 0.0f);

        applyArmageddonSunlight(sun);

        // Sea colouring
        if (engine.isUnderwater()) {
            Colorf sea = colorTable.Eucalyptus.toColorf();
            sun.ambient = new Colorf(sea.r() * ambient, sea.g() * ambient, sea.b() * ambient);
            sun.diffuse = new Colorf(sea.r() * (ambient + 0.3f), sea.g() * (ambient + 0.3f),
                    sea.b() * (ambient + 0.3f));
        }
    }

    static void setBuildingSunlight(OpenGLShaderParams.SunLightUniform sun) {
        float ambient = outdoorSunAmbient();
        float diffuseon = pWeather.bNight ? 0.0f : 1.0f;
        float diffuse = diffuseon * (ambient + 0.3f);

        sun.direction = pOutdoor.vSunlight;
        sun.ambient = new Colorf(ambient, ambient, ambient);
        sun.diffuse = new Colorf(diffuse, diffuse, diffuse);
        sun.specular = new Colorf(diffuseon * 0.35f * ambient, diffuseon * 0.28f * ambient, 0.0f);

        applyArmageddonSunlight(sun);
    }

    private static void applyArmageddonSunlight(OpenGLShaderParams.SunLightUniform sun) {
        // red colouring
        if (pParty.armageddon_timer.isNonZero()) {
            sun.ambient = new Colorf(1.0f, 0.0f, 0.0f);
            sun.diffuse = new Colorf(1.0f, 0.0f, 0.0f);
            sun.specular = new Colorf(0.0f, 0.0f, 0.0f);
        }
    }

    private static LightsStack.LightsStackStationaryLight stationaryLightsStack() {
        return pStationaryLightsStack;
    }

    private static LightsStack.LightsStackMobileLight mobileLightsStack() {
        return pMobileLightsStack;
    }

    private static void setPointLight(OpenGLShaderParams.PointLightUniform out, float type, Vec3f position,
            Colorf color, Colorf specular, float radius) {
        out.type = type;
        out.position = position;
        out.ambient = color;
        out.diffuse = color;
        out.specular = specular;
        out.radius = radius;
    }

    static int setOutdoorPointLights(OpenGLShaderParams.PointLightUniform[] lights) {
        LightsStack.LightsStackMobileLight mobile = mobileLightsStack();
        LightsStack.LightsStackStationaryLight stationary = stationaryLightsStack();

        // TODO(pskelton): this should be a separate function
        // rest of lights stacking
        int num_lights = 0;

        // get party torchlight as priority - can be radius == 0
        if (mobile.uNumLightsActive >= 1) {
            LightsStack.MobileLight test = mobile.pLights[0];
            setPointLight(lights[num_lights++], 2.0f, test.vPosition, test.uLightColor.toColorf(),
                    new Colorf(0.0f, 0.0f, 0.0f), test.uRadius);
        }

        for (int i = 0; i < stationary.uNumLightsActive; ++i) {
            // TODO(pskelton): make this configurable - also lights should be sorted by distance so nearest are used first
            if (num_lights >= lights.length)
                break;

            LightsStack.StationaryLight test = stationary.pLights[i];
            Colorf color = test.uLightColor.toColorf();
            setPointLight(lights[num_lights++], 1.0f, test.vPosition, color, color, test.uRadius);
        }

        // mobile
        for (int i = 1; i < mobile.uNumLightsActive; ++i) {
            // TODO(pskelton): make this configurable - also lights should be sorted by distance so nearest are used first
            if (num_lights >= lights.length)
                break;

            LightsStack.MobileLight test = mobile.pLights[i];
            Colorf color = test.uLightColor.toColorf();
            setPointLight(lights[num_lights++], 2.0f, test.vPosition, color, color, test.uRadius);
        }

        return num_lights;
    }

    static int setIndoorPointLights(OpenGLShaderParams.PointLightUniform[] lights, BspView bsp) {
        LightsStack.LightsStackMobileLight mobile = mobileLightsStack();
        LightsStack.LightsStackStationaryLight stationary = stationaryLightsStack();
        Colorf noSpecular = new Colorf(0.0f, 0.0f, 0.0f);

        // rest of lights stacking
        int num_lights = 0;

        // get party torchlight as priority
        if (mobile.uNumLightsActive >= 1) {
            LightsStack.MobileLight test = mobile.pLights[0];
            setPointLight(lights[num_lights++], 2.0f, test.vPosition, test.uLightColor.toColorf(), noSpecular,
                    test.uRadius);
        }

        // stack the static lights next (wall torches)
        for (int i = 0; i < stationary.uNumLightsActive; ++i) {
            if (num_lights >= lights.length)
                break;

            LightsStack.StationaryLight test = stationary.pLights[i];

            // is this on the sector list
            boolean onlist = contains(bsp.visibleSectorIds(), test.uSectorID);

            // does light sphere collide with current sector
            // expanded current sector
            boolean fromexpanded = false;
            if (pIndoor.sectors.get(pBLVRenderParams.uPartySectorID).boundingBox.intersectsCube(test.vPosition,
                    test.uRadius)) {
                onlist = true;
                fromexpanded = true;
            }

            if (!onlist)
                continue;

            // cull through viewing frustum
            boolean visinfrustum = false;
            if (!fromexpanded) {
                for (int j = 0; j < bsp.nodeSectorIds().length; ++j)
                    if (bsp.nodeSectorIds()[j] == test.uSectorID
                            && Vis.isSphereInFrustum(test.vPosition, test.uRadius, bsp.nodeFrustums()[j]))
                        visinfrustum = true;
            } else {
                if (Vis.isSphereInFrustum(test.vPosition, test.uRadius))
                    visinfrustum = true;
            }
            if (!visinfrustum)
                continue;

            setPointLight(lights[num_lights++], 1.0f, test.vPosition, test.uLightColor.toColorf(), noSpecular,
                    test.uRadius);
        }

        // whatevers left for mobile lights
        for (int i = 1; i < mobile.uNumLightsActive; ++i) {
            if (num_lights >= lights.length)
                break;

            // TODO(pskelton): nearest lights should be prioritised
            LightsStack.MobileLight test = mobile.pLights[i];
            if (!Vis.isSphereInFrustum(test.vPosition, test.uRadius))
                continue;

            setPointLight(lights[num_lights++], 2.0f, test.vPosition, test.uLightColor.toColorf(), noSpecular,
                    test.uRadius);
        }

        return num_lights;
    }

    static Color getActorTintColor(int dimmingLevel, int tint, float worldViewX, int lightType) {
        return Lighting.getActorTintColor(dimmingLevel, tint, worldViewX, lightType, null);
    }

    static RenderVertexSoft[] vertexArray(int size) {
        RenderVertexSoft[] result = new RenderVertexSoft[size];
        for (int i = 0; i < size; i++)
            result[i] = new RenderVertexSoft();
        return result;
    }

    private static List<OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex>> bufferList(int size) {
        List<OpenGLVertexBuffer<OpenGLShaderParams.ShaderVertex>> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++)
            result.add(new OpenGLVertexBuffer<>());
        return result;
    }

    static <T> List<List<T>> vertexLists(int size) {
        List<List<T>> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++)
            result.add(new ArrayList<>());
        return result;
    }
}
