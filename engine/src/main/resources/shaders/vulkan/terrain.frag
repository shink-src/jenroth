#version 450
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
    ivec4 params; // x = waterframe, y = numPointLights, z = textureUpscaling
    FogParam fog;
    Sunlight sun;
    PointLight fspointlights[20];
} ubo;

layout(set = 0, binding = 1) uniform sampler2DArray textureArray0;
layout(set = 0, binding = 2) uniform sampler2DArray textureArray1;

void main() {
    vec3 fragnorm = normalize(vsNorm);
    vec3 fragviewdir = normalize(ubo.cameraPosGamma.xyz - vsPos);

    bool isWater = (vsAttrib & 0x1) > 0;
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
    } else if (mipAlpha < 0.999) {
        // Reconstruct alpha-weighted land RGB to eliminate dark/colorkey fringe halos.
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
    } else {
        fragcol = landSample;
    }

    vec3 result = CalcSunLight(ubo.sun, fragnorm, fragviewdir, vec3(1.0));
    result = clamp(result, 0.0, 0.85);

    int numPointLights = ubo.params.y;
    if (numPointLights > 0)
        result += CalcPointLight(ubo.fspointlights[0], fragnorm, vsPos, fragviewdir);

    for (int i = 1; i < numPointLights; i++) {
        if (ubo.fspointlights[i].posType.w == 1.0)
            result += CalcPointLight(ubo.fspointlights[i], fragnorm, vsPos, fragviewdir);
    }

    result *= fragcol.rgb;

    for (int i = 1; i < numPointLights; i++) {
        if (ubo.fspointlights[i].posType.w == 2.0)
            result += CalcPointLight(ubo.fspointlights[i], fragnorm, vsPos, fragviewdir);
    }

    float dist = length(viewspace);
    float alpha = getFogAlpha(ubo.fog, dist);
    float fograt = getFogRatio(ubo.fog, dist);
    FragColour = mix(vec4(result, vertexColour.a), vec4(ubo.fog.colorWeak.rgb, alpha), fograt);
    FragColour.rgb = pow(max(FragColour.rgb, vec3(0.0)), vec3(1.0 / max(ubo.cameraPosGamma.w, 0.001)));
}
