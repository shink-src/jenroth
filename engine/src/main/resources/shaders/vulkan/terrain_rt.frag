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

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform TerrainUBO {
    mat4 projection;
    mat4 view;
    vec4 cameraPosGamma;
    ivec4 params; // x = waterframe, y = numPointLights, z = textureUpscaling, w = (frameIdx & 0xFF) | (timeTick << 8)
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

#include "vk_raytracing.glsl"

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

    int rtFrame = ubo.params.w & 0xFF;
    float rtTimeSec = float((ubo.params.w >> 8) & 0xFFFFFF) * 0.016;
    vec2 noise = rtHash2(gl_FragCoord.xy, rtFrame);

    vec3 sunDir = normalize(ubo.sun.direction.xyz);
    float sunVis = rtSunShadow(vsPos, fragnorm, sunDir, noise);
    float sunDiff = max(dot(fragnorm, sunDir), 0.0) * sunVis;
    vec3 sunReflect = reflect(-sunDir, fragnorm);
    float sunSpec = pow(max(dot(fragviewdir, sunReflect), 0.0), 128.0) * sunVis;

    float ao = 1.0;
    vec3 gi = vec3(0.0);
    rtAmbientOcclusionAndGI(vsPos, fragnorm, sunDir, ubo.sun.ambient.rgb, ubo.sun.diffuse.rgb,
            true, 320.0, noise, ao, gi);

    vec3 result = clamp(ubo.sun.ambient.rgb * ao + ubo.sun.diffuse.rgb * sunDiff
            + ubo.sun.specular.rgb * sunSpec + gi, 0.0, 0.95);

    int numPointLights = ubo.params.y;
    if (numPointLights > 0) {
        vec3 pl = CalcPointLight(ubo.fspointlights[0], fragnorm, vsPos, fragviewdir);
        if (pl.r + pl.g + pl.b > 0.001)
            result += pl;
    }

    for (int i = 1; i < numPointLights; i++) {
        if (ubo.fspointlights[i].posType.w == 1.0) {
            vec3 pl = CalcPointLight(ubo.fspointlights[i], fragnorm, vsPos, fragviewdir);
            if (pl.r + pl.g + pl.b > 0.001) {
                float pVis = rtPointLightShadow(vsPos, fragnorm, ubo.fspointlights[i].posType.xyz,
                        ubo.fspointlights[i].ambientRadius.w, 16.0);
                result += pl * pVis;
            }
        }
    }

    result *= fragcol.rgb;

    for (int i = 1; i < numPointLights; i++) {
        if (ubo.fspointlights[i].posType.w == 2.0) {
            vec3 pl = CalcPointLight(ubo.fspointlights[i], fragnorm, vsPos, fragviewdir);
            if (pl.r + pl.g + pl.b > 0.001) {
                float pVis = rtPointLightShadow(vsPos, fragnorm, ubo.fspointlights[i].posType.xyz,
                        ubo.fspointlights[i].ambientRadius.w, 16.0);
                result += pl * pVis;
            }
        }
    }

    if (waterMask > 0.01) {
        float fresnel;
        vec3 reflCol = rtWaterReflection(vsPos, fragnorm, fragviewdir, rtTimeSec, sunDir,
                ubo.sun.ambient.rgb, ubo.sun.diffuse.rgb, ubo.fog.colorWeak.rgb,
                ubo.fog.densitiesDistances.y, ubo.fog.densitiesDistances.w, true, fresnel);
        result = mix(result, reflCol, fresnel * waterMask);
    }

    float dist = length(viewspace);
    float alpha = getFogAlpha(ubo.fog, dist);
    float fograt = getFogRatio(ubo.fog, dist);
    FragColour = mix(vec4(result, vertexColour.a), vec4(ubo.fog.colorWeak.rgb, alpha), fograt);
    FragColour.rgb = pow(max(FragColour.rgb, vec3(0.0)), vec3(1.0 / max(ubo.cameraPosGamma.w, 0.001)));
}
