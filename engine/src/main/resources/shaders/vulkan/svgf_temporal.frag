#version 450

layout(location = 0) in vec2 texuv;

layout(location = 0) out vec4 OutIrradianceVar; // rgb = accumulated HDR irradiance, a = variance
layout(location = 1) out vec4 OutMoments;       // x = mu1, y = mu2, z = historyLength, w = depth

layout(set = 0, binding = 0) uniform TaaUBO {
    mat4 currToPrevClip;
    vec4 viewportUv;     // x = minU, y = minV, z = sizeU, w = sizeV
    vec4 texelAndJitter; // x = 1/fbW, y = 1/fbH, z = jitterUvX, w = jitterUvY
    vec4 params;         // x = historyValid, y = minAlpha
} ubo;

layout(set = 0, binding = 1) uniform sampler2D currIrradiance;
layout(set = 0, binding = 2) uniform sampler2D currNormal;
layout(set = 0, binding = 3) uniform sampler2D currDepth;
layout(set = 0, binding = 4) uniform sampler2D prevIrradiance;
layout(set = 0, binding = 5) uniform sampler2D prevMoments;
layout(set = 0, binding = 6) uniform sampler2D prevNormal;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec2 texel = ubo.texelAndJitter.xy;
    vec2 vpMin = ubo.viewportUv.xy;
    vec2 vpSize = ubo.viewportUv.zw;
    vec2 vpMax = vpMin + vpSize;
    vec2 clampMin = vpMin + 0.5 * texel;
    vec2 clampMax = vpMax - 0.5 * texel;

    vec2 uv = clamp(texuv, clampMin, clampMax);
    vec4 currIrr = texture(currIrradiance, uv);
    if (currIrr.a < 0.5) {
        OutIrradianceVar = vec4(0.0);
        OutMoments = vec4(0.0);
        return;
    }

    vec3 irr = max(currIrr.rgb, vec3(0.0));
    vec3 currN = texture(currNormal, uv).xyz;
    float currNLen = length(currN);
    currN = currNLen > 0.01 ? (currN / currNLen) : vec3(0.0, 0.0, 1.0);
    float currD = texture(currDepth, uv).r;
    float currL = luma(irr);

    bool valid = false;
    vec3 prevIrrVal = vec3(0.0);
    vec4 prevMomVal = vec4(0.0);
    float motionPixels = 0.0;

    if (ubo.params.x > 0.5) {
        vec2 unjitUv = uv - ubo.texelAndJitter.zw;
        vec2 vpUv = (unjitUv - vpMin) / vpSize;
        float ndcX = vpUv.x * 2.0 - 1.0;
        float ndcY = 1.0 - vpUv.y * 2.0;
        vec4 prevClip = ubo.currToPrevClip * vec4(ndcX, ndcY, currD, 1.0);
        if (prevClip.w > 0.0001) {
            vec3 prevNdc = prevClip.xyz / prevClip.w;
            vec2 prevVpUv = vec2(prevNdc.x * 0.5 + 0.5, 0.5 - prevNdc.y * 0.5);
            vec2 prevUv = vpMin + prevVpUv * vpSize;
            float prevExpectedD = prevNdc.z;

            if (prevExpectedD >= 0.0 && prevExpectedD <= 1.0
                    && prevUv.x >= vpMin.x && prevUv.x <= vpMax.x
                    && prevUv.y >= vpMin.y && prevUv.y <= vpMax.y) {
                vec2 clampedPrevUv = clamp(prevUv, clampMin, clampMax);
                vec4 pm = texture(prevMoments, clampedPrevUv);
                vec3 pn = texture(prevNormal, clampedPrevUv).xyz;
                float pnLen = length(pn);
                if (pm.z > 0.5 && pnLen > 0.5) {
                    pn /= pnLen;
                    float relDepthDiff = abs(prevExpectedD - pm.w) / max(1.0 - prevExpectedD, 1e-4);
                    if (relDepthDiff < 0.08 && dot(currN, pn) > 0.85) {
                        valid = true;
                        prevIrrVal = max(texture(prevIrradiance, clampedPrevUv).rgb, vec3(0.0));
                        prevMomVal = pm;
                        motionPixels = length((unjitUv - prevUv) / texel);
                    }
                }
            }
        }
    }

    vec3 outIrr;
    float mu1;
    float mu2;
    float histLen;
    float variance;

    if (valid) {
        histLen = min(prevMomVal.z + 1.0, 32.0);
        float minAlpha = clamp(ubo.params.y, 0.03, 0.25);
        float motionBoost = clamp(motionPixels / 12.0, 0.0, 0.10);
        float alpha = clamp(max(1.0 / histLen, minAlpha) + motionBoost, minAlpha, 0.35);

        // Suppress rare Monte Carlo fireflies relative to running mean luminance.
        if (histLen >= 4.0) {
            float maxL = max(3.5 * prevMomVal.x, 2.5);
            if (currL > maxL && currL > 0.0001) {
                irr *= maxL / currL;
                currL = maxL;
            }
        }

        outIrr = mix(prevIrrVal, irr, alpha);
        mu1 = mix(prevMomVal.x, currL, alpha);
        mu2 = mix(prevMomVal.y, currL * currL, alpha);
        variance = max(0.0, mu2 - mu1 * mu1);
    } else {
        outIrr = irr;
        mu1 = currL;
        mu2 = currL * currL;
        histLen = 1.0;
        variance = 0.0;
    }

    // For fresh/disoccluded pixels, compute spatial variance over a 3x3 geometry-aware neighborhood
    // so the A-Trous wavelet filter removes noise immediately on frame 1.
    if (histLen < 4.0) {
        float sumL = 0.0;
        float sumL2 = 0.0;
        float sumW = 0.0;
        float depthDenom = max(1.0 - currD, 1e-4);
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec2 sUv = clamp(uv + vec2(float(x), float(y)) * texel, clampMin, clampMax);
                vec4 sIrr = texture(currIrradiance, sUv);
                if (sIrr.a < 0.5)
                    continue;
                vec3 sN = texture(currNormal, sUv).xyz;
                float sNLen = length(sN);
                if (sNLen < 0.5)
                    continue;
                sN /= sNLen;
                float sD = texture(currDepth, sUv).r;
                float w = pow(max(dot(currN, sN), 0.0), 32.0)
                        * exp(-abs(sD - currD) / depthDenom * 20.0);
                float sL = luma(max(sIrr.rgb, vec3(0.0)));
                sumL += sL * w;
                sumL2 += sL * sL * w;
                sumW += w;
            }
        }
        if (sumW > 0.001) {
            float m1 = sumL / sumW;
            float m2 = sumL2 / sumW;
            float spatialVar = max(0.0, m2 - m1 * m1);
            variance = max(variance, spatialVar * 4.0);
        }
    }

    OutIrradianceVar = vec4(outIrr, max(variance, 0.0));
    OutMoments = vec4(mu1, mu2, histLen, currD);
}
