#version 450

layout(location = 0) in vec2 texuv;
layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform TaaUBO {
    mat4 currToPrevClip;
    vec4 viewportUv;     // x = minU, y = minV, z = sizeU, w = sizeV
    vec4 texelAndJitter; // x = 1/fbW, y = 1/fbH, z = jitterUvX, w = jitterUvY
    vec4 params;         // x = historyValid, y = blendFactor
} ubo;

layout(set = 0, binding = 1) uniform sampler2D currentColor;
layout(set = 0, binding = 2) uniform sampler2D currentDepth;
layout(set = 0, binding = 3) uniform sampler2D historyColor;

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

vec3 tonemap(vec3 c) {
    return c / (1.0 + luma(c));
}

vec3 untonemap(vec3 c) {
    return c / max(1.0 - luma(c), 0.001);
}

vec3 rgbToYCoCg(vec3 c) {
    float co = c.r - c.b;
    float t = c.b + 0.5 * co;
    float cg = c.g - t;
    float y = t + 0.5 * cg;
    return vec3(y, co, cg);
}

vec3 yCoCgToRgb(vec3 c) {
    float t = c.x - 0.5 * c.z;
    float g = c.z + t;
    float b = t - 0.5 * c.y;
    float r = b + c.y;
    return max(vec3(r, g, b), vec3(0.0));
}

// 5-tap Catmull-Rom filter for crisp temporal history resampling.
vec3 sampleHistoryCatmullRom(vec2 uv, vec2 texelSize, vec2 minUv, vec2 maxUv) {
    vec2 texSize = 1.0 / texelSize;
    vec2 samplePos = uv * texSize;
    vec2 tc1 = floor(samplePos - 0.5) + 0.5;
    vec2 f = samplePos - tc1;
    vec2 f2 = f * f;
    vec2 f3 = f2 * f;

    vec2 w0 = f2 - 0.5 * (f3 + f);
    vec2 w1 = 1.5 * f3 - 2.5 * f2 + 1.0;
    vec2 w3 = 0.5 * (f3 - f2);
    vec2 w2 = 1.0 - w0 - w1 - w3;

    vec2 w12 = w1 + w2;
    vec2 tc12 = tc1 + w2 / max(w12, vec2(0.0001));
    vec2 tc0 = clamp((tc1 - 1.0) * texelSize, minUv, maxUv);
    vec2 tc3 = clamp((tc1 + 2.0) * texelSize, minUv, maxUv);
    tc12 = clamp(tc12 * texelSize, minUv, maxUv);

    vec3 result = vec3(0.0);
    result += texture(historyColor, vec2(tc12.x, tc0.y)).rgb * (w12.x * w0.y);
    result += texture(historyColor, vec2(tc0.x, tc12.y)).rgb * (w0.x * w12.y);
    result += texture(historyColor, vec2(tc12.x, tc12.y)).rgb * (w12.x * w12.y);
    result += texture(historyColor, vec2(tc3.x, tc12.y)).rgb * (w3.x * w12.y);
    result += texture(historyColor, vec2(tc12.x, tc3.y)).rgb * (w12.x * w3.y);

    float weightSum = (w12.x * w0.y) + (w0.x * w12.y) + (w12.x * w12.y) + (w3.x * w12.y) + (w12.x * w3.y);
    return max(result / max(weightSum, 0.0001), vec3(0.0));
}

void main() {
    vec2 texel = ubo.texelAndJitter.xy;
    vec2 vpMin = ubo.viewportUv.xy;
    vec2 vpSize = ubo.viewportUv.zw;
    vec2 vpMax = vpMin + vpSize;
    vec2 clampMin = vpMin + 0.5 * texel;
    vec2 clampMax = vpMax - 0.5 * texel;

    vec3 currentRgb = texture(currentColor, clamp(texuv, clampMin, clampMax)).rgb;

    if (ubo.params.x < 0.5) {
        FragColour = vec4(currentRgb, 1.0);
        return;
    }

    // Dilated closest-depth search in 3x3 neighborhood for crisp silhouette reprojection.
    float closestDepth = 1.0;
    vec2 closestUv = texuv;
    vec3 m1 = vec3(0.0);
    vec3 m2 = vec3(0.0);

    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 offsetUv = clamp(texuv + vec2(float(x), float(y)) * texel, clampMin, clampMax);
            float d = texture(currentDepth, offsetUv).r;
            if (d < closestDepth) {
                closestDepth = d;
                closestUv = offsetUv;
            }
            vec3 ycocg = rgbToYCoCg(tonemap(texture(currentColor, offsetUv).rgb));
            m1 += ycocg;
            m2 += ycocg * ycocg;
        }
    }

    // Reconstruct NDC inside the 3D viewport (negative-height Vulkan viewport flips Y vs texuv).
    vec2 closestUnjitteredUv = closestUv - ubo.texelAndJitter.zw;
    vec2 vpUv = (closestUnjitteredUv - vpMin) / vpSize;
    float ndcX = vpUv.x * 2.0 - 1.0;
    float ndcY = 1.0 - vpUv.y * 2.0;
    vec4 prevClip = ubo.currToPrevClip * vec4(ndcX, ndcY, closestDepth, 1.0);

    if (prevClip.w <= 0.0001) {
        FragColour = vec4(currentRgb, 1.0);
        return;
    }

    vec2 prevNdc = prevClip.xy / prevClip.w;
    vec2 prevClosestVpUv = vec2(prevNdc.x * 0.5 + 0.5, 0.5 - prevNdc.y * 0.5);
    vec2 prevClosestUv = vpMin + prevClosestVpUv * vpSize;
    vec2 velocityUv = closestUnjitteredUv - prevClosestUv;
    vec2 prevUv = texuv - velocityUv;
    float motionPixels = length(velocityUv / texel);

    if (prevUv.x < vpMin.x || prevUv.x > vpMax.x || prevUv.y < vpMin.y || prevUv.y > vpMax.y) {
        FragColour = vec4(currentRgb, 1.0);
        return;
    }

    vec3 historyRgb = tonemap(sampleHistoryCatmullRom(prevUv, texel, clampMin, clampMax));
    vec3 currentTm = tonemap(currentRgb);

    // YCoCg variance clipping (mu +/- 1.25 * sigma) suppresses ghosting on animated content.
    vec3 mu = m1 / 9.0;
    vec3 variance = max(m2 / 9.0 - mu * mu, vec3(0.0));
    vec3 sigma = sqrt(variance);
    vec3 boxMin = mu - 1.25 * sigma;
    vec3 boxMax = mu + 1.25 * sigma;
    vec3 clampedHistory = yCoCgToRgb(clamp(rgbToYCoCg(historyRgb), boxMin, boxMax));

    float baseBlend = ubo.params.y;
    float blend = clamp(mix(baseBlend, 0.35, clamp(motionPixels / 8.0, 0.0, 1.0)), 0.05, 0.5);
    vec3 resolved = untonemap(mix(clampedHistory, currentTm, blend));
    FragColour = vec4(clamp(resolved, 0.0, 1.0), 1.0);
}
