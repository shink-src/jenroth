#version 460
#extension GL_EXT_ray_query : require
#include "vk_fog.glsl"
#include "vk_lighting.glsl"
#include "vk_texupscale.glsl"

layout(location = 0) in vec4 vertexColour;
layout(location = 1) in vec2 texuv;
layout(location = 2) flat in float olayer;
layout(location = 3) in vec3 vsPos;
layout(location = 4) in vec3 vsNorm;
layout(location = 5) flat in int vsAttrib;
layout(location = 6) in vec4 viewspace;

layout(location = 0) out vec4 OutIrradiance;
layout(location = 1) out vec4 OutAlbedo;
layout(location = 2) out vec4 OutNormal;

layout(set = 0, binding = 0) uniform TerrainUBO {
    mat4 projection;
    mat4 view;
    vec4 cameraPosGamma;
    ivec4 params; // x = waterframe, y = numPointLights, z = textureUpscaling, w = frame(0..7) | bounces(8..11) | time(12..31)
    FogParam fog;
    Sunlight sun;
    PointLight fspointlights[20];
} ubo;

layout(set = 0, binding = 1) uniform sampler2DArray textureArray0;
layout(set = 0, binding = 2) uniform sampler2DArray textureArray1;
layout(set = 0, binding = 3) uniform accelerationStructureEXT topLevelAS;

struct RtTriData {
    vec4 albedoFlags;
    vec4 normalEmit;
};
layout(std430, set = 0, binding = 4) readonly buffer RtTriBuffer {
    RtTriData rtTris[];
};

#define PT_OUTDOOR 1
#define PT_NUM_LIGHTS 20
#include "vk_pathtracing.glsl"

void main() {
    vec3 fragnorm = normalize(vsNorm);
    vec3 fragviewdir = normalize(ubo.cameraPosGamma.xyz - vsPos);
    bool isWater = (vsAttrib & 0x1) > 0;
    float waterMask = isWater ? 1.0 : 0.0;

    vec2 fSize1 = vec2(textureSize(textureArray1, 0).xy);
    vec4 waterCol;
    vec4 landSample;
    if (ubo.params.z != 0) {
        vec2 dx1 = dFdx(texuv * fSize1);
        vec2 dy1 = dFdy(texuv * fSize1);
        float lod1 = sqrt(max(dot(dx1, dx1), dot(dy1, dy1)));

        vec2 fSize0 = vec2(textureSize(textureArray0, 0).xy);
        vec2 dx0 = dFdx(texuv * fSize0);
        vec2 dy0 = dFdy(texuv * fSize0);
        float lod0 = sqrt(max(dot(dx0, dx0), dot(dy0, dy0)));

        waterCol = sampleArrayUpscaledWithLod(textureArray0, texuv, float(ubo.params.x), true, lod0);
        landSample = sampleArrayUpscaledWithLod(textureArray1, texuv, olayer, true, lod1);
    } else {
        waterCol = texture(textureArray0, vec3(texuv, float(ubo.params.x)));
        landSample = texture(textureArray1, vec3(texuv, olayer));
    }

    float mipAlpha = isWater ? 0.0 : textureLod(textureArray1, vec3(texuv, olayer), 2.5).a;
    vec4 fragcol;
    if (isWater) {
        fragcol = waterCol;
        waterMask = 1.0;
    } else if (mipAlpha < 0.999) {
        vec2 dUv = 2.0 / max(fSize1, vec2(1.0));
        vec4 t0 = texture(textureArray1, vec3(clamp(texuv + vec2(-dUv.x, -dUv.y), 0.0, 1.0), olayer));
        vec4 t1 = texture(textureArray1, vec3(clamp(texuv + vec2( dUv.x, -dUv.y), 0.0, 1.0), olayer));
        vec4 t2 = texture(textureArray1, vec3(clamp(texuv + vec2(-dUv.x,  dUv.y), 0.0, 1.0), olayer));
        vec4 t3 = texture(textureArray1, vec3(clamp(texuv + vec2( dUv.x,  dUv.y), 0.0, 1.0), olayer));
        float wC = max(landSample.a, 0.0) * 2.0;
        float w0 = step(0.01, t0.a) * t0.a;
        float w1 = step(0.01, t1.a) * t1.a;
        float w2 = step(0.01, t2.a) * t2.a;
        float w3 = step(0.01, t3.a) * t3.a;
        float wSum = wC + w0 + w1 + w2 + w3;
        vec3 landRgb = (wSum > 0.001)
                ? (landSample.rgb * wC + t0.rgb * w0 + t1.rgb * w1 + t2.rgb * w2 + t3.rgb * w3) / wSum
                : landSample.rgb;

        float softShore = mix(landSample.a, mipAlpha, 0.72);
        float shoreLand = smoothstep(0.12, 0.86, softShore);
        float wetBand = smoothstep(0.96, 0.45, mipAlpha) * shoreLand;
        vec3 wetLandRgb = landRgb * mix(1.0, 0.80, wetBand);
        fragcol = vec4(mix(waterCol.rgb, wetLandRgb, shoreLand), 1.0);

        float deepWater = smoothstep(0.55, 0.02, mipAlpha);
        waterMask = (1.0 - shoreLand) * mix(0.18, 1.0, deepWater);
    } else {
        fragcol = landSample;
        waterMask = 0.0;
    }

    int ptFrame = ubo.params.w & 0xFF;
    int ptBounces = (ubo.params.w >> 8) & 0xF;
    float ptTimeSec = float((ubo.params.w >> 12) & 0xFFFFF) * 0.016;

    vec3 irr;
    vec3 albSrgb;
    ptShadeSurfaceDemod(vsPos, fragnorm, fragviewdir, fragcol.rgb, waterMask, false,
            ptTimeSec, ptBounces, ubo.params.y, ubo.fog.colorWeak.rgb, gl_FragCoord.xy, ptFrame,
            irr, albSrgb);

    float dist = length(viewspace);
    float fograt = getFogRatio(ubo.fog, dist);

    OutIrradiance = vec4(irr, 1.0);
    OutAlbedo = vec4(albSrgb, fograt);
    OutNormal = vec4(fragnorm, waterMask);
}
