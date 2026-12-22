package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.opengl.GL41C.*;
import static org.jenroth.engine.graphics.renderer.Gl.glUniform1f;
import static org.jenroth.engine.graphics.renderer.Gl.glUniform1i;
import static org.jenroth.engine.graphics.renderer.Gl.glUniform3f;
import static org.jenroth.engine.graphics.renderer.Gl.glUniformMatrix4fv;

import java.nio.FloatBuffer;

import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;

/**
 * Vertex and uniform structures of the shader programs.
 */
public final class OpenGLShaderParams {
    public static final class FogUniforms {
        public Colorf color = new Colorf();
        public float weakDensity = 0;
        public float strongDensity = 0;
        public float weakDistance = 0;
        public float strongDistance = 0;
        public float clipDistance = 0;

        public void submit(OpenGLShader shader) {
            submit(shader, false);
        }

        public void submit(OpenGLShader shader, boolean decal) {
            // Fog color is optimised out in decal shader
            if (!decal)
                glUniform3f(shader.uniformLocation("fog.color"), color.r(), color.g(), color.b());
            glUniform1f(shader.uniformLocation("fog.weakDensity"), weakDensity);
            glUniform1f(shader.uniformLocation("fog.strongDensity"), strongDensity);
            glUniform1f(shader.uniformLocation("fog.weakDistance"), weakDistance);
            glUniform1f(shader.uniformLocation("fog.strongDistance"), strongDistance);
            glUniform1f(shader.uniformLocation("fog.clipDistance"), clipDistance);
        }
    }

    public static final class LineVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {2, 4};

        public Vec2f pos = new Vec2f();
        public Colorf color = new Colorf();

        public LineVertex() {}

        public LineVertex(Vec2f pos, Colorf color) {
            this.pos = pos;
            this.color = color;
        }

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, color);
        }
    }

    public static final class LineUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
        }
    }

    public static final class ForcePerVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 1, 2, 1, 1, 4};

        public Vec3f pos = new Vec3f();
        public float w = 0;
        public Vec2f texuv = new Vec2f();
        public float texw = 0;
        public float screenspace = 0;
        public Colorf color = new Colorf();
        public float texid = 0; // Not a vertex attribute, used for batching.

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            out.put(w);
            put(out, texuv);
            out.put(texw);
            out.put(screenspace);
            put(out, color);
        }
    }

    public static final class ForcePerUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public final FogUniforms fog = new FogUniforms();
        public int texture0 = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform1i(shader.uniformLocation("texture0"), texture0);
            fog.submit(shader);
        }
    }

    public static final class TwoDVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 2, 4, 1, 1};

        public Vec3f pos = new Vec3f();
        public Vec2f texuv = new Vec2f();
        public Colorf color = new Colorf();
        public float texid = 0;
        public float paletteid = 0;

        public TwoDVertex() {}

        public TwoDVertex(Vec3f pos, Vec2f texuv, Colorf color, float texid, float paletteid) {
            this.pos = pos;
            this.texuv = texuv;
            this.color = color;
            this.texid = texid;
            this.paletteid = paletteid;
        }

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, texuv);
            put(out, color);
            out.put(texid);
            out.put(paletteid);
        }
    }

    public static final class TwoDUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public int paltex2D = 1;
        public int texture0 = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform1i(shader.uniformLocation("paltex2D"), paltex2D);
            glUniform1i(shader.uniformLocation("texture0"), texture0);
        }
    }

    public static final class TextVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 2, 4, 4, 4, 4};

        public Vec3f pos = new Vec3f();
        public Vec2f texuv = new Vec2f();
        public final Colorf[] colors = {new Colorf(), new Colorf(), new Colorf(), new Colorf()}; // One per channel.

        public TextVertex() {}

        public TextVertex(Vec3f pos, Vec2f texuv, Colorf[] colors) {
            this.pos = pos;
            this.texuv = texuv;
            System.arraycopy(colors, 0, this.colors, 0, this.colors.length);
        }

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, texuv);
            for (Colorf color : colors)
                put(out, color);
        }
    }

    public static final class TextUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public int texture0 = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform1i(shader.uniformLocation("texture0"), texture0);
        }
    }

    public static final class DecalVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 2, 1, 4};

        public Vec3f pos = new Vec3f();
        public Vec2f texuv = new Vec2f();
        public float texunit = 0;
        public Colorf color = new Colorf();

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, texuv);
            out.put(texunit);
            put(out, color);
        }
    }

    public static final class DecalUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public final FogUniforms fog = new FogUniforms();
        public float decalBias = 0.002f;
        public int texture0 = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform1f(shader.uniformLocation("decalbias"), decalBias);
            glUniform1i(shader.uniformLocation("texture0"), texture0);
            fog.submit(shader, true);
        }
    }

    public static final class BillboardVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 2, 4, 1, 1, 1};

        public Vec3f pos = new Vec3f();
        public Vec2f texuv = new Vec2f();
        public Colorf color = new Colorf();
        public float screenspace = 0;
        public float texid = 0;
        public float blend = 0; // Not a vertex attribute, used for batching.
        public float paletteId = 0;

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, texuv);
            put(out, color);
            out.put(screenspace);
            out.put(texid);
            out.put(paletteId);
        }
    }

    public static final class BillboardUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public final FogUniforms fog = new FogUniforms();
        public float gamma = 0;
        public int paltex2D = 1;
        public int texture0 = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform1f(shader.uniformLocation("gamma"), gamma);
            glUniform1i(shader.uniformLocation("paltex2D"), paltex2D);
            glUniform1i(shader.uniformLocation("texture0"), texture0);
            fog.submit(shader);
        }
    }

    public static final class ShaderVertex implements OpenGLVertexBuffer.Vertex {
        public static final int[] LAYOUT = {3, 2, 1, 3, 1};

        public Vec3f pos = new Vec3f();
        public Vec2f texuv = new Vec2f();
        public float texturelayer = 0;
        public Vec3f normal = new Vec3f();
        public float attribs = 0;

        @Override
        public void write(FloatBuffer out) {
            put(out, pos);
            put(out, texuv);
            out.put(texturelayer);
            put(out, normal);
            out.put(attribs);
        }
    }

    public static final class PointLightUniform {
        public float type = 0; // 0 = unused, 1 = stationary, 2 = mobile
        public Vec3f position = new Vec3f();
        public Colorf ambient = new Colorf();
        public Colorf diffuse = new Colorf();
        public Colorf specular = new Colorf();
        public float radius = 0;
    }

    public static final class SunLightUniform {
        public Vec3f direction = new Vec3f();
        public Colorf ambient = new Colorf();
        public Colorf diffuse = new Colorf();
        public Colorf specular = new Colorf();
    }

    public static final class TerrainUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public Vec3f cameraPos = new Vec3f();
        public final FogUniforms fog = new FogUniforms();
        public float gamma = 0;
        public int waterframe = 0;
        public int textureArray0 = 0;
        public int textureArray1 = 1;

        public final SunLightUniform sun = new SunLightUniform();
        public final PointLightUniform[] pointLights = pointLightArray(20);
        public int numPointLights = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform3f(shader.uniformLocation("CameraPos"), cameraPos.x(), cameraPos.y(), cameraPos.z());
            glUniform1f(shader.uniformLocation("gamma"), gamma);
            glUniform1i(shader.uniformLocation("waterframe"), waterframe);
            glUniform1i(shader.uniformLocation("textureArray0"), textureArray0);
            glUniform1i(shader.uniformLocation("textureArray1"), textureArray1);
            fog.submit(shader);
            submitSunLight(shader, sun);
            submitPointLights(shader, pointLights, numPointLights);
        }
    }

    public static final class OutBuildUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public Vec3f cameraPos = new Vec3f();
        public final FogUniforms fog = new FogUniforms();
        public float gamma = 0;
        public int waterframe = 0;
        public int flowtimer = 0;
        public int flowtimerms = 0;
        public int textureArray0 = 0;
        public int watertiles = 1;

        public final SunLightUniform sun = new SunLightUniform();
        public final PointLightUniform[] pointLights = pointLightArray(20);
        public int numPointLights = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform3f(shader.uniformLocation("CameraPos"), cameraPos.x(), cameraPos.y(), cameraPos.z());
            glUniform1f(shader.uniformLocation("gamma"), gamma);
            glUniform1i(shader.uniformLocation("waterframe"), waterframe);
            glUniform1i(shader.uniformLocation("flowtimer"), flowtimer);
            glUniform1i(shader.uniformLocation("flowtimerms"), flowtimerms);
            glUniform1i(shader.uniformLocation("textureArray0"), textureArray0);
            glUniform1i(shader.uniformLocation("watertiles"), watertiles);
            fog.submit(shader);
            submitSunLight(shader, sun);
            submitPointLights(shader, pointLights, numPointLights);
        }
    }

    public static final class BSPUniforms {
        public final Matrix4f projection = new Matrix4f();
        public final Matrix4f view = new Matrix4f();
        public Vec3f cameraPos = new Vec3f();
        public float gamma = 0;
        public int waterframe = 0;
        public int flowtimer = 0;
        public int flowtimerms = 0;
        public int textureArray0 = 0;

        public final SunLightUniform sun = new SunLightUniform();
        public final PointLightUniform[] pointLights = pointLightArray(40);
        public int numPointLights = 0;

        public void submit(OpenGLShader shader) {
            submitMatrix(shader, "projection", projection);
            submitMatrix(shader, "view", view);
            glUniform3f(shader.uniformLocation("CameraPos"), cameraPos.x(), cameraPos.y(), cameraPos.z());
            glUniform1f(shader.uniformLocation("gamma"), gamma);
            glUniform1i(shader.uniformLocation("waterframe"), waterframe);
            glUniform1i(shader.uniformLocation("flowtimer"), flowtimer);
            glUniform1i(shader.uniformLocation("flowtimerms"), flowtimerms);
            glUniform1i(shader.uniformLocation("textureArray0"), textureArray0);
            submitSunLight(shader, sun);
            submitPointLights(shader, pointLights, numPointLights);
        }
    }

    private OpenGLShaderParams() {}

    private static void put(FloatBuffer out, Vec2f v) {
        out.put(v.x()).put(v.y());
    }

    private static void put(FloatBuffer out, Vec3f v) {
        out.put(v.x()).put(v.y()).put(v.z());
    }

    private static void put(FloatBuffer out, Colorf c) {
        out.put(c.r()).put(c.g()).put(c.b()).put(c.a());
    }

    private static PointLightUniform[] pointLightArray(int size) {
        PointLightUniform[] result = new PointLightUniform[size];
        for (int i = 0; i < size; i++)
            result[i] = new PointLightUniform();
        return result;
    }

    private static void submitMatrix(OpenGLShader shader, String name, Matrix4f matrix) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            glUniformMatrix4fv(shader.uniformLocation(name), false, matrix.get(stack.mallocFloat(16)));
        }
    }

    private static void submitSunLight(OpenGLShader shader, SunLightUniform sun) {
        Vec3f direction = sun.direction;
        glUniform3f(shader.uniformLocation("sun.direction"), direction.x(), direction.y(), direction.z());
        submitColor(shader, "sun.ambient", sun.ambient);
        submitColor(shader, "sun.diffuse", sun.diffuse);
        submitColor(shader, "sun.specular", sun.specular);
    }

    private static void submitColor(OpenGLShader shader, String name, Colorf color) {
        glUniform3f(shader.uniformLocation(name), color.r(), color.g(), color.b());
    }

    private static void submitPointLights(OpenGLShader shader, PointLightUniform[] lights, int count) {
        assert count >= 0 && count <= lights.length;
        glUniform1i(shader.uniformLocation("numPointLights"), count);
        for (int i = 0; i < count; ++i) {
            PointLightUniform light = lights[i];
            String prefix = "fspointlights[" + i + "].";
            Vec3f position = light.position;
            glUniform1f(shader.uniformLocation(prefix + "type"), light.type);
            glUniform3f(shader.uniformLocation(prefix + "position"), position.x(), position.y(), position.z());
            submitColor(shader, prefix + "ambient", light.ambient);
            submitColor(shader, prefix + "diffuse", light.diffuse);
            submitColor(shader, prefix + "specular", light.specular);
            glUniform1f(shader.uniformLocation(prefix + "radius"), light.radius);
        }
    }
}
