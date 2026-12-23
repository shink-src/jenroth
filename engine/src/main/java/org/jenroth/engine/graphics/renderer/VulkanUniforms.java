package org.jenroth.engine.graphics.renderer;

import java.nio.ByteBuffer;

import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.jenroth.library.color.Colorf;
import org.jenroth.library.geometry.Vec3f;

/**
 * Exact std140 uniform buffer writers and FSR 3 Native AA Halton jitter helpers.
 */
final class VulkanUniforms {
    static final int FOG_SIZE = 32;
    static final int SUNLIGHT_SIZE = 64;
    static final int POINT_LIGHT_SIZE = 64;

    static final int MATRIX_UBO_SIZE = 128;
    static final int TWOD_UBO_SIZE = 144;
    static final int TERRAIN_UBO_SIZE = 128 + 16 + 16 + FOG_SIZE + SUNLIGHT_SIZE + 20 * POINT_LIGHT_SIZE; // 1536
    static final int OUTBUILD_UBO_SIZE = 128 + 16 + 16 + 16 + FOG_SIZE + SUNLIGHT_SIZE + 20 * POINT_LIGHT_SIZE; // 1552
    static final int BSP_UBO_SIZE = 128 + 16 + 16 + 16 + SUNLIGHT_SIZE + 40 * POINT_LIGHT_SIZE; // 2800
    static final int DECAL_UBO_SIZE = 128 + 16 + FOG_SIZE; // 176
    static final int FORCEPER_UBO_SIZE = 128 + FOG_SIZE; // 160
    static final int BILLBOARD_UBO_SIZE = 128 + FOG_SIZE + 16; // 176
    static final int TAA_UBO_SIZE = 64 + 16 + 16 + 16; // 112
    static final int RCAS_UBO_SIZE = 16;
    static final int SVGF_ATROUS_UBO_SIZE = 32;
    static final int SVGF_COMPOSITE_UBO_SIZE = 16;

    static final int HALTON_SEQUENCE_LENGTH = 8;

    private VulkanUniforms() {}

    static float halton(int index, int base) {
        float f = 1.0f;
        float r = 0.0f;
        int i = index;
        while (i > 0) {
            f /= base;
            r += f * (i % base);
            i /= base;
        }
        return r;
    }

    /** Returns sub-pixel jitter in [-0.5, +0.5] pixel units. */
    static float jitterOffsetX(int frameIndex) {
        int seq = (frameIndex % HALTON_SEQUENCE_LENGTH) + 1;
        return halton(seq, 2) - 0.5f;
    }

    /** Returns sub-pixel jitter in [-0.5, +0.5] pixel units. */
    static float jitterOffsetY(int frameIndex) {
        int seq = (frameIndex % HALTON_SEQUENCE_LENGTH) + 1;
        return halton(seq, 3) - 0.5f;
    }

    static Matrix4f computeCurrToPrev(Matrix4f currViewProj, Matrix4f prevViewProj, Matrix4f out) {
        if (currViewProj.equals(prevViewProj, 1e-6f))
            return out.identity();
        Matrix4d invCurr = new Matrix4d(currViewProj).invert();
        Matrix4d currToPrev = new Matrix4d(prevViewProj).mul(invCurr);
        return out.set(currToPrev);
    }

    /**
     * Applies sub-pixel NDC jitter to a perspective projection matrix.
     * Note: with negative-height Vulkan viewport, NDC +Y maps to top of screen (pixel -Y).
     */
    static void applyPerspectiveJitter(Matrix4f projection, float jitterPixelsX, float jitterPixelsY,
            int vpWidth, int vpHeight) {
        float ndcX = (2.0f * jitterPixelsX) / Math.max(1, vpWidth);
        float ndcY = (-2.0f * jitterPixelsY) / Math.max(1, vpHeight);
        projection.m20(projection.m20() - ndcX);
        projection.m21(projection.m21() - ndcY);
    }

    /** Applies the exact same sub-pixel NDC jitter to an orthographic projection matrix. */
    static void applyOrthoJitter(Matrix4f projection, float jitterPixelsX, float jitterPixelsY,
            int vpWidth, int vpHeight) {
        float ndcX = (2.0f * jitterPixelsX) / Math.max(1, vpWidth);
        float ndcY = (-2.0f * jitterPixelsY) / Math.max(1, vpHeight);
        projection.m30(projection.m30() + ndcX);
        projection.m31(projection.m31() + ndcY);
    }

    static void writeMatrixUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
    }

    static void writeTwoDUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view,
            boolean textureUpscaling) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putVec4(buf, offset + 128, textureUpscaling ? 1.0f : 0.0f, 0.0f, 0.0f, 0.0f);
    }

    static void writeTerrainUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int numPointLights, boolean textureUpscaling,
            OpenGLShaderParams.FogUniforms fog, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights) {
        writeTerrainUbo(buf, offset, projection, view, cameraPos, gamma, waterframe, numPointLights,
                textureUpscaling, fog, sun, lights, 0);
    }

    static void writeTerrainUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int numPointLights, boolean textureUpscaling,
            OpenGLShaderParams.FogUniforms fog, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights, int rtFrameTime) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putVec4(buf, offset + 128, cameraPos.x(), cameraPos.y(), cameraPos.z(), gamma);
        putIVec4(buf, offset + 144, waterframe, numPointLights, textureUpscaling ? 1 : 0, rtFrameTime);
        putFog(buf, offset + 160, fog);
        putSun(buf, offset + 192, sun);
        putPointLights(buf, offset + 256, lights, numPointLights, 20);
    }

    static void writeOutBuildUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.FogUniforms fog, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights) {
        writeOutBuildUbo(buf, offset, projection, view, cameraPos, gamma, waterframe, flowtimer, flowtimerms,
                watertiles, numPointLights, textureUpscaling, fog, sun, lights, 0);
    }

    static void writeOutBuildUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.FogUniforms fog, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights, int rtFrame) {
        writeOutBuildUbo(buf, offset, projection, view, cameraPos, gamma, waterframe, flowtimer, flowtimerms,
                watertiles, numPointLights, textureUpscaling, fog, sun, lights, rtFrame, 0);
    }

    static void writeOutBuildUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.FogUniforms fog, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights, int rtFrame, int rtBounces) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putVec4(buf, offset + 128, cameraPos.x(), cameraPos.y(), cameraPos.z(), gamma);
        putIVec4(buf, offset + 144, waterframe, flowtimer, flowtimerms, watertiles);
        putIVec4(buf, offset + 160, numPointLights, textureUpscaling ? 1 : 0, rtFrame, rtBounces);
        putFog(buf, offset + 176, fog);
        putSun(buf, offset + 208, sun);
        putPointLights(buf, offset + 272, lights, numPointLights, 20);
    }

    static void writeBspUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights) {
        writeBspUbo(buf, offset, projection, view, cameraPos, gamma, waterframe, flowtimer, flowtimerms,
                watertiles, numPointLights, textureUpscaling, sun, lights, 0, 0);
    }

    static void writeBspUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights, int rtFrame) {
        writeBspUbo(buf, offset, projection, view, cameraPos, gamma, waterframe, flowtimer, flowtimerms,
                watertiles, numPointLights, textureUpscaling, sun, lights, rtFrame, 0);
    }

    static void writeBspUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, Vec3f cameraPos,
            float gamma, int waterframe, int flowtimer, int flowtimerms, int watertiles, int numPointLights,
            boolean textureUpscaling, OpenGLShaderParams.SunLightUniform sun,
            OpenGLShaderParams.PointLightUniform[] lights, int rtFrame, int rtBounces) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putVec4(buf, offset + 128, cameraPos.x(), cameraPos.y(), cameraPos.z(), gamma);
        putIVec4(buf, offset + 144, waterframe, flowtimer, flowtimerms, watertiles);
        putIVec4(buf, offset + 160, numPointLights, textureUpscaling ? 1 : 0, rtFrame, rtBounces);
        putSun(buf, offset + 176, sun);
        putPointLights(buf, offset + 240, lights, numPointLights, 40);
    }

    static void writeDecalUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view, float decalBias,
            OpenGLShaderParams.FogUniforms fog) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putVec4(buf, offset + 128, decalBias, 0.0f, 0.0f, 0.0f);
        putFog(buf, offset + 144, fog);
    }

    static void writeForcePerUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view,
            OpenGLShaderParams.FogUniforms fog) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putFog(buf, offset + 128, fog);
    }

    static void writeBillboardUbo(ByteBuffer buf, int offset, Matrix4f projection, Matrix4f view,
            OpenGLShaderParams.FogUniforms fog, float gamma, boolean textureUpscaling) {
        putMat4(buf, offset, projection);
        putMat4(buf, offset + 64, view);
        putFog(buf, offset + 128, fog);
        putVec4(buf, offset + 160, gamma, textureUpscaling ? 1.0f : 0.0f, 0.0f, 0.0f);
    }

    static void writeTaaUbo(ByteBuffer buf, int offset, Matrix4f currToPrevClip,
            float vpMinU, float vpMinV, float vpSizeU, float vpSizeV,
            float invFbW, float invFbH, float jitterUvX, float jitterUvY,
            boolean historyValid, float blendFactor) {
        putMat4(buf, offset, currToPrevClip);
        putVec4(buf, offset + 64, vpMinU, vpMinV, vpSizeU, vpSizeV);
        putVec4(buf, offset + 80, invFbW, invFbH, jitterUvX, jitterUvY);
        putVec4(buf, offset + 96, historyValid ? 1.0f : 0.0f, blendFactor, 0.0f, 0.0f);
    }

    static void writeRcasUbo(ByteBuffer buf, int offset, float sharpness, float invFbW, float invFbH) {
        putVec4(buf, offset, sharpness, invFbW, invFbH, 0.0f);
    }

    static void writeSvgfAtrousUbo(ByteBuffer buf, int offset,
            float vpMinU, float vpMinV, float vpSizeU, float vpSizeV,
            float invFbW, float invFbH, int stepSize, float sigmaL) {
        putVec4(buf, offset, vpMinU, vpMinV, vpSizeU, vpSizeV);
        putVec4(buf, offset + 16, invFbW, invFbH, (float) stepSize, sigmaL);
    }

    static void writeSvgfCompositeUbo(ByteBuffer buf, int offset, Colorf fogColor, float gamma) {
        putVec4(buf, offset, fogColor.r(), fogColor.g(), fogColor.b(), gamma);
    }

    private static void putMat4(ByteBuffer buf, int offset, Matrix4f m) {
        buf.putFloat(offset, m.m00());
        buf.putFloat(offset + 4, m.m01());
        buf.putFloat(offset + 8, m.m02());
        buf.putFloat(offset + 12, m.m03());
        buf.putFloat(offset + 16, m.m10());
        buf.putFloat(offset + 20, m.m11());
        buf.putFloat(offset + 24, m.m12());
        buf.putFloat(offset + 28, m.m13());
        buf.putFloat(offset + 32, m.m20());
        buf.putFloat(offset + 36, m.m21());
        buf.putFloat(offset + 40, m.m22());
        buf.putFloat(offset + 44, m.m23());
        buf.putFloat(offset + 48, m.m30());
        buf.putFloat(offset + 52, m.m31());
        buf.putFloat(offset + 56, m.m32());
        buf.putFloat(offset + 60, m.m33());
    }

    private static void putVec4(ByteBuffer buf, int offset, float x, float y, float z, float w) {
        buf.putFloat(offset, x);
        buf.putFloat(offset + 4, y);
        buf.putFloat(offset + 8, z);
        buf.putFloat(offset + 12, w);
    }

    private static void putIVec4(ByteBuffer buf, int offset, int x, int y, int z, int w) {
        buf.putInt(offset, x);
        buf.putInt(offset + 4, y);
        buf.putInt(offset + 8, z);
        buf.putInt(offset + 12, w);
    }

    private static void putFog(ByteBuffer buf, int offset, OpenGLShaderParams.FogUniforms fog) {
        Colorf c = fog.color;
        putVec4(buf, offset, c.r(), c.g(), c.b(), fog.weakDensity);
        putVec4(buf, offset + 16, fog.strongDensity, fog.weakDistance, fog.strongDistance, fog.clipDistance);
    }

    private static void putSun(ByteBuffer buf, int offset, OpenGLShaderParams.SunLightUniform sun) {
        putVec4(buf, offset, sun.direction.x(), sun.direction.y(), sun.direction.z(), 0.0f);
        putVec4(buf, offset + 16, sun.ambient.r(), sun.ambient.g(), sun.ambient.b(), 0.0f);
        putVec4(buf, offset + 32, sun.diffuse.r(), sun.diffuse.g(), sun.diffuse.b(), 0.0f);
        putVec4(buf, offset + 48, sun.specular.r(), sun.specular.g(), sun.specular.b(), 0.0f);
    }

    private static void putPointLights(ByteBuffer buf, int offset, OpenGLShaderParams.PointLightUniform[] lights,
            int count, int maxLights) {
        int clamped = Math.min(count, maxLights);
        for (int i = 0; i < clamped; i++) {
            OpenGLShaderParams.PointLightUniform l = lights[i];
            int base = offset + i * POINT_LIGHT_SIZE;
            putVec4(buf, base, l.position.x(), l.position.y(), l.position.z(), l.type);
            putVec4(buf, base + 16, l.ambient.r(), l.ambient.g(), l.ambient.b(), l.radius);
            putVec4(buf, base + 32, l.diffuse.r(), l.diffuse.g(), l.diffuse.b(), 0.0f);
            putVec4(buf, base + 48, l.specular.r(), l.specular.g(), l.specular.b(), 0.0f);
        }
    }
}
