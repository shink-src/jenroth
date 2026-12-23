// Shared hardware-accelerated Monte Carlo path tracing helpers (GL_EXT_ray_query)
// with albedo-demodulated irradiance output for SVGF spatiotemporal denoising.
// Expects `ubo` (with `sun` and `fspointlights[PT_NUM_LIGHTS]`), `topLevelAS`,
// `RtTriData` / `rtTris[]`, `PT_OUTDOOR` (0 or 1), and `PT_NUM_LIGHTS` to be declared before inclusion.

uint ptPcg(inout uint state) {
    state = state * 747796405u + 2891336453u;
    uint word = ((state >> ((state >> 28u) + 4u)) ^ state) * 277803737u;
    return (word >> 22u) ^ word;
}

float ptRand(inout uint state) {
    return float(ptPcg(state)) * (1.0 / 4294967296.0);
}

float ptIgn(vec2 p, int frameIdx) {
    vec2 q = p + float(frameIdx & 63) * vec2(5.588238, 5.588238);
    return fract(52.9829189 * fract(dot(q, vec2(0.06711056, 0.00583715))));
}

uint ptInitRng(vec2 fragCoord, int frameIdx) {
    uvec2 p = uvec2(max(fragCoord, vec2(0.0)));
    uint seed = p.x * 1973u + p.y * 9277u + uint(frameIdx & 255) * 26699u + 911u;
    ptPcg(seed);
    return seed;
}

void ptBuildBasis(vec3 n, out vec3 t, out vec3 b) {
    vec3 up = abs(n.z) < 0.999 ? vec3(0.0, 0.0, 1.0) : vec3(1.0, 0.0, 0.0);
    t = normalize(cross(up, n));
    b = cross(n, t);
}

vec3 ptSampleCosineHemisphere(vec3 n, inout uint rng) {
    float u1 = ptRand(rng);
    float u2 = ptRand(rng);
    float phi = u1 * 6.28318530718;
    float r = sqrt(u2);
    float z = sqrt(max(0.0, 1.0 - u2));
    vec3 t, b;
    ptBuildBasis(n, t, b);
    return normalize(t * (r * cos(phi)) + b * (r * sin(phi)) + n * z);
}

// Blue-noise-like stratified hemisphere sample using Interleaved Gradient Noise so neighboring
// pixels cover complementary directions, improving first-frame A-Trous denoising quality.
vec3 ptSampleStratifiedCosineHemisphere(vec3 n, vec2 fragCoord, int frameIdx) {
    float u1 = ptIgn(fragCoord, frameIdx);
    float u2 = ptIgn(fragCoord + vec2(17.13, 31.7), frameIdx);
    float phi = u1 * 6.28318530718;
    float r = sqrt(clamp(u2, 0.0001, 0.9999));
    float z = sqrt(max(0.0, 1.0 - u2));
    vec3 t, b;
    ptBuildBasis(n, t, b);
    return normalize(t * (r * cos(phi)) + b * (r * sin(phi)) + n * z);
}

vec3 ptSampleCone(vec3 axis, float coneRadius, inout uint rng) {
    float u1 = ptRand(rng);
    float u2 = ptRand(rng);
    float angle = u1 * 6.28318530718;
    float rad = sqrt(u2) * coneRadius;
    vec3 t, b;
    ptBuildBasis(axis, t, b);
    return normalize(axis + (t * cos(angle) + b * sin(angle)) * rad);
}

float ptLuma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 ptSkyRadiance(vec3 dir, vec3 sunDir, vec3 sunAmbLin, vec3 sunDiffLin, vec3 fogColorLin,
        bool includeSunDisc) {
    vec3 d = normalize(dir);
    float dayFactor = clamp(ptLuma(sunDiffLin) * 2.4, 0.0, 1.0);
    float skyGrad = clamp(d.z, 0.0, 1.0);

    vec3 ambBase = sunAmbLin * 0.50;
    vec3 nightTint = mix(vec3(0.85, 0.95, 1.25), vec3(0.65, 0.80, 1.30), pow(skyGrad, 0.55));
    float fogLuma = ptLuma(fogColorLin);
    vec3 fogTint = fogColorLin / max(fogLuma, 0.05);
    vec3 dayHorizonTint = mix(vec3(1.05, 1.00, 0.96), fogTint, clamp(fogLuma * 1.5, 0.0, 0.55));
    vec3 dayZenithTint = vec3(0.76, 0.98, 1.42);
    vec3 dayTint = mix(dayHorizonTint, dayZenithTint, pow(skyGrad, 0.55));
    vec3 sky = ambBase * mix(nightTint, dayTint, dayFactor);

    float sunCos = max(dot(d, sunDir), 0.0);
    sky += sunDiffLin * (pow(sunCos, 16.0) * 0.14 * dayFactor);
    if (includeSunDisc)
        sky += sunDiffLin * (pow(sunCos, 256.0) * 3.5 * dayFactor);
    return sky;
}

bool ptTraceShadow(vec3 origin, vec3 dir, float tMin, float tMax) {
    rayQueryEXT rq;
    rayQueryInitializeEXT(rq, topLevelAS,
            gl_RayFlagsTerminateOnFirstHitEXT | gl_RayFlagsOpaqueEXT,
            0xFF, origin, tMin, dir, tMax);
    rayQueryProceedEXT(rq);
    return rayQueryGetIntersectionTypeEXT(rq, true) == gl_RayQueryCommittedIntersectionNoneEXT;
}

vec3 ptSampleSunDirect(vec3 pos, vec3 normal, vec3 viewDir, vec3 albedo, vec3 sunDir,
        vec3 sunRad, float specStrength, inout uint rng) {
    float ndotl = dot(normal, sunDir);
    if (ndotl <= 0.001 || (sunRad.r + sunRad.g + sunRad.b) <= 0.0005)
        return vec3(0.0);

    vec3 shadowDir = ptSampleCone(sunDir, 0.024, rng);
    if (dot(normal, shadowDir) <= 0.001)
        shadowDir = sunDir;

    if (!ptTraceShadow(pos + normal * 2.5, shadowDir, 1.0, 16000.0))
        return vec3(0.0);

    vec3 contrib = albedo * (sunRad * ndotl);
    if (specStrength > 0.0) {
        vec3 h = normalize(sunDir + viewDir);
        float spec = pow(max(dot(normal, h), 0.0), 64.0) * specStrength;
        contrib += sunRad * (spec * ndotl);
    }
    return contrib;
}

vec3 ptEvalPointLightDirect(int idx, vec3 pos, vec3 normal, vec3 viewDir, vec3 albedo,
        vec3 primaryAlbedo, bool isPrimaryBounce, inout uint rng) {
    PointLight light = ubo.fspointlights[idx];
    if (light.diffuse.r == 0.0 && light.diffuse.g == 0.0 && light.diffuse.b == 0.0)
        return vec3(0.0);
    float radius = light.ambientRadius.w;
    if (radius < 1.0)
        return vec3(0.0);

    vec3 toLight = light.posType.xyz - pos;
    float dist = length(toLight);
    if (dist >= radius)
        return vec3(0.0);

    vec3 lDir = toLight / max(dist, 0.001);
    float ndotl = dot(normal, lDir);
    if (ndotl <= -0.15)
        return vec3(0.0);

    float att = clamp(1.0 - (dist * dist) / (radius * radius), 0.0, 1.0);
    att *= att;
    float wrapNdotL = 0.45 + 0.55 * clamp((ndotl + 0.25) / 1.25, 0.0, 1.0);

    // Keep the party torchlight unoccluded on primary hits and reserve fixture clearance around
    // hearth/campfire/sconce lights so they are not self-shadowed by enclosing geometry.
    bool skipShadow = isPrimaryBounce && idx == 0 && light.posType.w == 2.0;
    if (!skipShadow) {
        float endMargin = clamp(radius * 0.25, 32.0, 64.0);
        vec3 target = light.posType.xyz;
        if (dist > endMargin + 16.0) {
            vec3 lt, lb;
            ptBuildBasis(lDir, lt, lb);
            float jitterRad = min(8.0, radius * 0.03);
            float angle = ptRand(rng) * 6.28318530718;
            float rad = sqrt(ptRand(rng)) * jitterRad;
            target += (lt * cos(angle) + lb * sin(angle)) * rad;
        }
        vec3 sVec = target - pos;
        float sDist = length(sVec);
        float tMax = sDist - endMargin;
        if (tMax > 1.5) {
            vec3 sDir = sVec / max(sDist, 0.001);
            if (!ptTraceShadow(pos + normal * 2.5, sDir, 1.0, tMax))
                return vec3(0.0);
        }
    }

    vec3 lightColorLin = pow(max(light.diffuse.rgb, vec3(0.0)), vec3(1.8));
    vec3 contrib = albedo * (lightColorLin * (1.15 * att * wrapNdotL));
    if (isPrimaryBounce && idx >= 1 && light.posType.w == 2.0)
        contrib += lightColorLin * (0.45 * att) / max(primaryAlbedo, vec3(0.18));
    return contrib;
}

vec3 ptSampleStochasticPointLight(vec3 pos, vec3 normal, vec3 albedo, int numLights, inout uint rng) {
    int chosenIdx = -1;
    float chosenWeight = 0.0;
    float totalWeight = 0.0;

    for (int i = 0; i < numLights; i++) {
        PointLight light = ubo.fspointlights[i];
        if (light.diffuse.r == 0.0 && light.diffuse.g == 0.0 && light.diffuse.b == 0.0)
            continue;
        float radius = light.ambientRadius.w;
        if (radius < 1.0)
            continue;
        vec3 toLight = light.posType.xyz - pos;
        float dist = length(toLight);
        if (dist >= radius)
            continue;
        float ndotl = dot(normal, toLight / max(dist, 0.001));
        if (ndotl <= -0.15)
            continue;

        float att = clamp(1.0 - (dist * dist) / (radius * radius), 0.0, 1.0);
        att *= att;
        float wrapNdotL = 0.45 + 0.55 * clamp((ndotl + 0.25) / 1.25, 0.0, 1.0);
        float w = ptLuma(light.diffuse.rgb) * att * wrapNdotL;
        if (w <= 0.0001)
            continue;

        totalWeight += w;
        if (ptRand(rng) * totalWeight < w) {
            chosenIdx = i;
            chosenWeight = w;
        }
    }

    if (chosenIdx < 0 || chosenWeight <= 0.0001)
        return vec3(0.0);

    vec3 direct = ptEvalPointLightDirect(chosenIdx, pos, normal, vec3(0.0, 0.0, 1.0), albedo,
            vec3(1.0), false, rng);
    return direct * (totalWeight / chosenWeight);
}

vec3 ptTraceBounceChain(vec3 startOrigin, vec3 startDir, vec3 startThroughput, int maxBounces,
        int numLights, vec3 sunDir, vec3 sunRad, vec3 sunAmbLin, vec3 fogColorLin,
        bool specularFirstHit, inout uint rng) {
    vec3 radiance = vec3(0.0);
    vec3 throughput = startThroughput;
    vec3 rayOrigin = startOrigin;
    vec3 rayDir = startDir;

    for (int bounce = 0; bounce < maxBounces; bounce++) {
        rayQueryEXT rq;
        uint cullMask = (specularFirstHit && bounce == 0) ? 0x01u : 0xFFu;
        rayQueryInitializeEXT(rq, topLevelAS, gl_RayFlagsOpaqueEXT,
                cullMask, rayOrigin, 2.0, rayDir, 14000.0);
        while (rayQueryProceedEXT(rq)) {}

        if (rayQueryGetIntersectionTypeEXT(rq, true) == gl_RayQueryCommittedIntersectionNoneEXT) {
#if PT_OUTDOOR
            radiance += throughput * ptSkyRadiance(rayDir, sunDir, sunAmbLin, sunRad, fogColorLin,
                    specularFirstHit && bounce == 0);
#else
            radiance += throughput * (sunAmbLin * 0.52);
#endif
            break;
        }

        float hitT = rayQueryGetIntersectionTEXT(rq, true);
        vec3 hitPos = rayOrigin + rayDir * hitT;
        uint triIdx = uint(rayQueryGetIntersectionInstanceCustomIndexEXT(rq, true))
                + uint(rayQueryGetIntersectionPrimitiveIndexEXT(rq, true));
        RtTriData hitTri = rtTris[triIdx];

        vec3 hitAlbedo = pow(max(hitTri.albedoFlags.rgb, vec3(0.001)), vec3(2.2));
        vec3 hitN = hitTri.normalEmit.xyz;
        if (dot(hitN, hitN) < 0.01) {
            hitN = vec3(0.0, 0.0, 1.0);
        } else {
            hitN = normalize(hitN);
        }
        if (dot(hitN, rayDir) > 0.0)
            hitN = -hitN;

        if (hitTri.normalEmit.w > 0.0)
            radiance += throughput * hitAlbedo * (hitTri.normalEmit.w * 1.4);

        vec3 nee = vec3(0.0);
#if PT_OUTDOOR
        nee += ptSampleSunDirect(hitPos, hitN, -rayDir, hitAlbedo, sunDir, sunRad, 0.0, rng);
#endif
        nee += ptSampleStochasticPointLight(hitPos, hitN, hitAlbedo, numLights, rng);
        nee = min(nee, vec3(6.0));
        radiance += throughput * nee;

        throughput *= hitAlbedo;

        if (bounce >= 1) {
            float p = clamp(max(throughput.r, max(throughput.g, throughput.b)), 0.15, 0.92);
            if (ptRand(rng) > p)
                break;
            throughput /= p;
        }

        rayOrigin = hitPos + hitN * 2.5;
        rayDir = ptSampleCosineHemisphere(hitN, rng);
    }

    return radiance;
}

// Outputs demodulated linear HDR irradiance and sRGB albedo so SVGF filters pure lighting noise
// without blurring crisp texture detail.
void ptShadeSurfaceDemod(vec3 fragPos, vec3 normal, vec3 viewDir, vec3 fragcolSrgb, float waterMask,
        bool isLava, float timeSec, int maxBounces, int numLights,
        vec3 fogColorSrgb, vec2 fragCoord, int frameIdx,
        out vec3 outIrradiance, out vec3 outAlbedoSrgb) {
    if (isLava) {
        outIrradiance = vec3(1.6);
        outAlbedoSrgb = fragcolSrgb;
        return;
    }

    vec3 albedo = pow(max(fragcolSrgb, vec3(0.001)), vec3(2.2));
    int bounces = clamp(maxBounces, 1, 6);
    uint rng = ptInitRng(fragCoord, frameIdx);

    vec3 sunAmbLin = pow(max(ubo.sun.ambient.rgb, vec3(0.0)), vec3(2.2));
    vec3 sunDiffLin = pow(max(ubo.sun.diffuse.rgb, vec3(0.0)), vec3(2.2)) * 0.52;
    vec3 fogColorLin = pow(max(fogColorSrgb, vec3(0.0)), vec3(2.2));
    vec3 sunDir = vec3(0.0, 0.0, 1.0);
#if PT_OUTDOOR
    if (dot(ubo.sun.direction.xyz, ubo.sun.direction.xyz) > 0.0001)
        sunDir = normalize(ubo.sun.direction.xyz);
#endif

    // Bounce-0 direct irradiance (albedo-free).
    vec3 totalIrr = vec3(0.0);
    vec3 invAlbSafe = 1.0 / max(albedo, vec3(0.12));
#if PT_OUTDOOR
    totalIrr += ptSampleSunDirect(fragPos, normal, viewDir, vec3(1.0), sunDir, sunDiffLin, 0.0, rng);
    vec3 sunH = normalize(sunDir + viewDir);
    float sunSpec = pow(max(dot(normal, sunH), 0.0), 64.0) * 0.05 * max(dot(normal, sunDir), 0.0);
    if (sunSpec > 0.0001)
        totalIrr += sunDiffLin * (sunSpec * invAlbSafe);
#else
    totalIrr += sunAmbLin * 0.48;
#endif

    for (int i = 0; i < numLights; i++)
        totalIrr += ptEvalPointLightDirect(i, fragPos, normal, viewDir, vec3(1.0), albedo, true, rng);

    // Multi-bounce indirect diffuse irradiance starting with unit throughput.
    vec3 giDir = ptSampleStratifiedCosineHemisphere(normal, fragCoord, frameIdx);
    vec3 giIrr = ptTraceBounceChain(fragPos + normal * 2.5, giDir, vec3(1.0), bounces, numLights,
            sunDir, sunDiffLin, sunAmbLin, fogColorLin, false, rng);
    totalIrr += min(giIrr, vec3(8.0));

    if (waterMask > 0.01) {
        float w1 = sin(fragPos.x * 0.018 + timeSec * 1.7 + fragPos.y * 0.011);
        float w2 = cos(fragPos.y * 0.021 - timeSec * 1.3 + fragPos.x * 0.009);
        vec3 t, b;
        ptBuildBasis(normal, t, b);
        vec3 waveN = normalize(normal + (t * w1 + b * w2) * 0.035);
        vec3 reflDir = reflect(-viewDir, waveN);
        if (dot(reflDir, normal) < 0.02)
            reflDir = normalize(reflDir + normal * (0.02 - dot(reflDir, normal)));
        reflDir = ptSampleCone(reflDir, 0.020, rng);

        float ndotv = max(dot(waveN, viewDir), 0.0);
        float f = clamp(0.12 + 0.76 * pow(1.0 - ndotv, 4.0), 0.12, 0.88) * waterMask;
        vec3 reflHdr = ptTraceBounceChain(fragPos + normal * 2.5, reflDir, vec3(1.0), bounces,
                numLights, sunDir, sunDiffLin, sunAmbLin, fogColorLin, true, rng);
        vec3 effAlbedoLin = mix(albedo, vec3(1.0), f);
        outIrradiance = (albedo * totalIrr * (1.0 - f) + min(reflHdr, vec3(10.0)) * f)
                / max(effAlbedoLin, vec3(0.04));
        outAlbedoSrgb = pow(clamp(effAlbedoLin, 0.0, 1.0), vec3(1.0 / 2.2));
    } else {
        outIrradiance = totalIrr;
        outAlbedoSrgb = fragcolSrgb;
    }
}
