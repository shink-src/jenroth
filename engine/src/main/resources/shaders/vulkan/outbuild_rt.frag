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

layout(set = 0, binding = 0) uniform OutBuildUBO {
    mat4 projection;
    mat4 view;
    vec4 cameraPosGamma;
    ivec4 timers; // x = waterframe, y = flowtimer, z = flowtimerms, w = watertiles
    ivec4 counts; // x = numPointLights, y = textureUpscaling, z = rtFrame
    FogParam fog;
    Sunlight sun;
    PointLight fspointlights[20];
} ubo;

layout(set = 0, binding = 1) uniform sampler2DArray textureArray0;
layout(set = 0, binding = 2) uniform accelerationStructureEXT topLevelAS;

struct RtTriData {
    vec4 albedoFlags;
    vec4 normalEmit;
};
layout(std430, set = 0, binding = 3) readonly buffer RtTriBuffer {
    RtTriData rtTris[];
};

#include "vk_raytracing.glsl"

void main() {
    vec3 fragnorm = normalize(vsNorm);
    vec3 fragviewdir = normalize(ubo.cameraPosGamma.xyz - vsPos);

    vec2 texuvmod = vec2(0.0);
    vec2 deltas = vec2(0.0);
    ivec3 texsize = textureSize(textureArray0, 0);

    if (abs(vsNorm.z) >= 0.9) {
        if ((vsAttrib & 0x400) > 0) texuvmod.y = 1.0;
        if ((vsAttrib & 0x800) > 0) texuvmod.y = -1.0;
    } else {
        if ((vsAttrib & 0x400) > 0) texuvmod.y = -1.0;
        if ((vsAttrib & 0x800) > 0) texuvmod.y = 1.0;
    }

    if ((vsAttrib & 0x1000) > 0) {
        texuvmod.x = -1.0;
    } else if ((vsAttrib & 0x2000) > 0) {
        texuvmod.x = 1.0;
    }

    int waterframe = ubo.timers.x;
    int flowtimer = ubo.timers.y;
    int flowtimerms = ubo.timers.z;
    int watertiles = ubo.timers.w;

    bool isLava = (vsAttrib & 0x4000) > 0;
    bool isFluid = (vsAttrib & 0x2) > 0;
    if (isLava) {
        float lavaperiod = mod(float(flowtimerms), 8000.0);
        float lavaradians = lavaperiod * radians(360.0) / 8000.0;
        float curpos = sin(lavaradians);
        deltas.x = 0.0;
        deltas.y = float(texsize.y) * curpos;
    } else {
        deltas.x = texuvmod.x * mod(float(flowtimer), float(texsize.x));
        deltas.y = texuvmod.y * mod(float(flowtimer), float(texsize.y));
    }

    vec2 texcoords = (deltas + texuv) / vec2(texsize.xy);
    float layer = olayer;
    bool isAnimatedWater = (watertiles == 1) && (olayer == 0.0) && (vsAttrib & 0x3C00) == 0;
    if (isAnimatedWater)
        layer = float(waterframe);
    vec4 fragcol = (ubo.counts.y != 0)
            ? sampleArrayUpscaled(textureArray0, texcoords, layer, false)
            : texture(textureArray0, vec3(texcoords.x, texcoords.y, layer));

    vec3 result;
    if (isLava) {
        result = fragcol.rgb * 1.15;
    } else {
        vec2 noise = rtHash2(gl_FragCoord.xy, ubo.counts.z);
        vec3 sunDir = normalize(ubo.sun.direction.xyz);
        float sunVis = rtSunShadow(vsPos, fragnorm, sunDir, noise);
        float sunDiff = max(dot(fragnorm, sunDir), 0.0) * sunVis;
        vec3 sunReflect = reflect(-sunDir, fragnorm);
        float sunSpec = pow(max(dot(fragviewdir, sunReflect), 0.0), 128.0) * sunVis;

        float ao = 1.0;
        vec3 gi = vec3(0.0);
        rtAmbientOcclusionAndGI(vsPos, fragnorm, sunDir, ubo.sun.ambient.rgb, ubo.sun.diffuse.rgb,
                true, 260.0, noise, ao, gi);

        result = clamp(ubo.sun.ambient.rgb * ao + ubo.sun.diffuse.rgb * sunDiff
                + ubo.sun.specular.rgb * sunSpec + gi, 0.0, 0.95);

        int numPointLights = ubo.counts.x;
        if (numPointLights > 0)
            result += CalcPointLight(ubo.fspointlights[0], fragnorm, vsPos, fragviewdir);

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

        if (isFluid || isAnimatedWater) {
            float fresnel;
            vec3 reflCol = rtWaterReflection(vsPos, fragnorm, fragviewdir, float(flowtimerms) * 0.001, sunDir,
                    ubo.sun.ambient.rgb, ubo.sun.diffuse.rgb, ubo.fog.colorWeak.rgb,
                    ubo.fog.densitiesDistances.y, ubo.fog.densitiesDistances.w, true, fresnel);
            result = mix(result, reflCol, fresnel);
        }
    }

    vec3 dull = vec3(1.0);
    if ((vsAttrib & 0x10000) > 0) {
        float ss = (sin(float(flowtimer) / 30.0) + 1.0) / 2.0;
        dull = vec3(1.0, ss, ss);
    }

    float dist = length(viewspace);
    float alpha = getFogAlpha(ubo.fog, dist);
    vec4 inter = vec4(result, vertexColour.a) * vec4(dull, 1.0);
    float fograt = getFogRatio(ubo.fog, dist);
    FragColour = mix(inter, vec4(ubo.fog.colorWeak.rgb, alpha), fograt);
    FragColour.rgb = pow(max(FragColour.rgb, vec3(0.0)), vec3(1.0 / max(ubo.cameraPosGamma.w, 0.001)));
}
