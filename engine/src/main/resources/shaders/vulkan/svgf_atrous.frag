#version 450

layout(location = 0) in vec2 texuv;
layout(location = 0) out vec4 OutIrradianceVar;

layout(set = 0, binding = 0) uniform AtrousUBO {
    vec4 viewportUv;     // x = minU, y = minV, z = sizeU, w = sizeV
    vec4 texelStepSigma; // x = 1/fbW, y = 1/fbH, z = stepSize, w = sigmaL
} ubo;

layout(set = 0, binding = 1) uniform sampler2D inputIrradiance;
layout(set = 0, binding = 2) uniform sampler2D currNormal;
layout(set = 0, binding = 3) uniform sampler2D currDepth;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec2 texel = ubo.texelStepSigma.xy;
    float stepSize = ubo.texelStepSigma.z;
    float sigmaL = ubo.texelStepSigma.w;

    vec2 vpMin = ubo.viewportUv.xy;
    vec2 vpSize = ubo.viewportUv.zw;
    vec2 vpMax = vpMin + vpSize;
    vec2 clampMin = vpMin + 0.5 * texel;
    vec2 clampMax = vpMax - 0.5 * texel;

    vec2 uv = clamp(texuv, clampMin, clampMax);
    vec3 nP = texture(currNormal, uv).xyz;
    float nPLen = length(nP);
    if (nPLen < 0.5) {
        OutIrradianceVar = vec4(0.0);
        return;
    }
    nP /= nPLen;

    vec4 centerData = texture(inputIrradiance, uv);
    vec3 irrP = max(centerData.rgb, vec3(0.0));
    float lumaP = luma(irrP);
    float dP = texture(currDepth, uv).r;
    float depthDenom = max(1.0 - dP, 1e-4) * (0.04 * stepSize + 0.015);

    // 3x3 pre-filtered variance estimate stabilizes edge-stopping weights.
    float varSum = 0.0;
    float varW = 0.0;
    const float g[3] = float[3](0.25, 0.5, 0.25);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 vUv = clamp(uv + vec2(float(x), float(y)) * texel, clampMin, clampMax);
            float w = g[x + 1] * g[y + 1];
            varSum += max(texture(inputIrradiance, vUv).a, 0.0) * w;
            varW += w;
        }
    }
    float stdL = sigmaL * sqrt(max(varSum / max(varW, 0.0001), 0.0)) + 0.002;

    // 5x5 B3-spline wavelet kernel weights.
    const float k[5] = float[5](1.0 / 16.0, 4.0 / 16.0, 6.0 / 16.0, 4.0 / 16.0, 1.0 / 16.0);
    vec3 sumIrr = vec3(0.0);
    float sumVar = 0.0;
    float sumW = 0.0;

    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 qUv = uv + vec2(float(x), float(y)) * (texel * stepSize);
            if (qUv.x < vpMin.x || qUv.x > vpMax.x || qUv.y < vpMin.y || qUv.y > vpMax.y)
                continue;
            qUv = clamp(qUv, clampMin, clampMax);

            vec3 nQ = texture(currNormal, qUv).xyz;
            float nQLen = length(nQ);
            if (nQLen < 0.5)
                continue;
            nQ /= nQLen;

            vec4 dataQ = texture(inputIrradiance, qUv);
            vec3 irrQ = max(dataQ.rgb, vec3(0.0));
            float varQ = max(dataQ.a, 0.0);
            float dQ = texture(currDepth, qUv).r;

            float wKernel = k[x + 2] * k[y + 2];
            float wN = pow(max(dot(nP, nQ), 0.0), 64.0);
            float wZ = exp(-abs(dP - dQ) / depthDenom);
            float wL = exp(-abs(lumaP - luma(irrQ)) / stdL);
            float w = wKernel * wN * wZ * wL;

            sumIrr += irrQ * w;
            sumVar += varQ * w * w;
            sumW += w;
        }
    }

    if (sumW > 0.0001) {
        OutIrradianceVar = vec4(sumIrr / sumW, sumVar / (sumW * sumW));
    } else {
        OutIrradianceVar = centerData;
    }
}
