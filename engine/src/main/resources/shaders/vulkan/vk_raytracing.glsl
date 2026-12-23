float rtIgn(vec2 fragCoord, int frameIdx) {
    vec2 p = fragCoord + float(frameIdx & 63) * vec2(5.588238, 5.588238);
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

vec2 rtHash2(vec2 fragCoord, int frameIdx) {
    float n1 = rtIgn(fragCoord, frameIdx);
    float n2 = rtIgn(fragCoord + vec2(17.13, 31.7), frameIdx);
    return vec2(n1, n2);
}

void rtBuildBasis(vec3 n, out vec3 t, out vec3 b) {
    vec3 up = abs(n.z) < 0.999 ? vec3(0.0, 0.0, 1.0) : vec3(1.0, 0.0, 0.0);
    t = normalize(cross(up, n));
    b = cross(n, t);
}

float rtSunShadow(vec3 fragPos, vec3 normal, vec3 sunDir, vec2 noise) {
    if (dot(normal, sunDir) <= 0.001)
        return 0.0;

    vec3 t, b;
    rtBuildBasis(sunDir, t, b);
    const float sunConeRadius = 0.020;
    vec3 origin = fragPos + normal * 3.0;
    float vis = 0.0;

    for (int i = 0; i < 2; i++) {
        float angle = (noise.x + float(i) * 0.5) * 6.2831853;
        float rad = sqrt(clamp(noise.y, 0.05, 1.0)) * sunConeRadius;
        vec3 dir = normalize(sunDir + (t * cos(angle) + b * sin(angle)) * rad);

        rayQueryEXT rq;
        rayQueryInitializeEXT(rq, topLevelAS,
                gl_RayFlagsTerminateOnFirstHitEXT | gl_RayFlagsOpaqueEXT,
                0xFF, origin, 1.0, dir, 16000.0);
        rayQueryProceedEXT(rq);
        if (rayQueryGetIntersectionTypeEXT(rq, true) == gl_RayQueryCommittedIntersectionNoneEXT)
            vis += 1.0;
    }
    return vis * 0.5;
}

float rtPointLightShadow(vec3 fragPos, vec3 normal, vec3 lightPos, float lightRadius, float endMargin) {
    vec3 toLight = lightPos - fragPos;
    float dist = length(toLight);
    if (dist >= lightRadius || dot(normal, toLight) <= 0.001)
        return 1.0;
    float effectiveMargin = max(endMargin, min(lightRadius * 0.20, 32.0));
    float tMax = dist - effectiveMargin;
    if (tMax <= 1.5)
        return 1.0;

    vec3 origin = fragPos + normal * 2.5;
    vec3 dir = toLight / dist;
    rayQueryEXT rq;
    rayQueryInitializeEXT(rq, topLevelAS,
            gl_RayFlagsTerminateOnFirstHitEXT | gl_RayFlagsOpaqueEXT,
            0xFF, origin, 1.0, dir, tMax);
    rayQueryProceedEXT(rq);
    if (rayQueryGetIntersectionTypeEXT(rq, true) != gl_RayQueryCommittedIntersectionNoneEXT)
        return 0.08;
    return 1.0;
}

void rtAmbientOcclusionAndGI(vec3 fragPos, vec3 normal, vec3 sunDir, vec3 sunAmb, vec3 sunDiff,
        bool outdoor, float radius, vec2 noise, out float outAo, out vec3 outGi) {
    vec3 t, b;
    rtBuildBasis(normal, t, b);
    vec3 origin = fragPos + normal * 2.0;

    float occSum = 0.0;
    vec3 giSum = vec3(0.0);

    for (int i = 0; i < 2; i++) {
        float u1 = fract(noise.x + float(i) * 0.5);
        float u2 = fract(noise.y + float(i) * 0.6180339);
        float phi = u1 * 6.2831853;
        float r = sqrt(u2);
        float z = sqrt(max(0.0, 1.0 - u2));
        vec3 dir = normalize(t * (r * cos(phi)) + b * (r * sin(phi)) + normal * z);

        rayQueryEXT rq;
        rayQueryInitializeEXT(rq, topLevelAS, gl_RayFlagsOpaqueEXT,
                0xFF, origin, 2.0, dir, radius);
        while (rayQueryProceedEXT(rq)) {}

        if (rayQueryGetIntersectionTypeEXT(rq, true) != gl_RayQueryCommittedIntersectionNoneEXT) {
            float hitT = rayQueryGetIntersectionTEXT(rq, true);
            occSum += 1.0 - smoothstep(0.0, radius, hitT);

            uint triIdx = uint(rayQueryGetIntersectionInstanceCustomIndexEXT(rq, true))
                    + uint(rayQueryGetIntersectionPrimitiveIndexEXT(rq, true));
            RtTriData hitTri = rtTris[triIdx];
            vec3 hitN = hitTri.normalEmit.xyz;
            float nDotL = outdoor ? max(abs(dot(hitN, sunDir)), 0.0) : 0.0;
            vec3 hitLighting = sunAmb + sunDiff * nDotL + vec3(hitTri.normalEmit.w);
            giSum += hitTri.albedoFlags.rgb * hitLighting * (1.0 - hitT / radius);
        } else if (outdoor) {
            vec3 skyFill = mix(sunAmb, vec3(0.45, 0.62, 0.88) * max(sunAmb.r, 0.15), 0.35);
            giSum += skyFill * 0.18;
        }
    }

    outAo = clamp(1.0 - 0.55 * (occSum * 0.5), 0.35, 1.0);
    outGi = giSum * 0.25;
}

vec3 rtWaterReflection(vec3 fragPos, vec3 normal, vec3 viewDir, float timeSec, vec3 sunDir,
        vec3 sunAmb, vec3 sunDiff, vec3 fogColor, float fogWeakDist, float fogClipDist,
        bool outdoor, out float outFresnel) {
    float w1 = sin(fragPos.x * 0.018 + timeSec * 1.7 + fragPos.y * 0.011);
    float w2 = cos(fragPos.y * 0.021 - timeSec * 1.3 + fragPos.x * 0.009);
    vec3 t, b;
    rtBuildBasis(normal, t, b);
    vec3 waveN = normalize(normal + (t * w1 + b * w2) * 0.035);

    vec3 reflectDir = reflect(-viewDir, waveN);
    if (dot(reflectDir, normal) < 0.02)
        reflectDir = normalize(reflectDir + normal * (0.02 - dot(reflectDir, normal)));

    float ndotv = max(dot(waveN, viewDir), 0.0);
    outFresnel = clamp(0.12 + 0.76 * pow(1.0 - ndotv, 4.0), 0.12, 0.88);

    vec3 origin = fragPos + normal * 2.5;
    rayQueryEXT rq;
    rayQueryInitializeEXT(rq, topLevelAS, gl_RayFlagsOpaqueEXT,
            0x01, origin, 2.0, reflectDir, 12000.0);
    while (rayQueryProceedEXT(rq)) {}

    if (rayQueryGetIntersectionTypeEXT(rq, true) != gl_RayQueryCommittedIntersectionNoneEXT) {
        float hitT = rayQueryGetIntersectionTEXT(rq, true);
        uint triIdx = uint(rayQueryGetIntersectionInstanceCustomIndexEXT(rq, true))
                + uint(rayQueryGetIntersectionPrimitiveIndexEXT(rq, true));
        RtTriData hitTri = rtTris[triIdx];
        vec3 hitN = hitTri.normalEmit.xyz;
        float ndotl = outdoor ? max(abs(dot(hitN, sunDir)), 0.0) : 0.0;
        vec3 col = hitTri.albedoFlags.rgb * (sunAmb + sunDiff * ndotl + vec3(hitTri.normalEmit.w));
        if (outdoor) {
            float fogMix = smoothstep(fogWeakDist, max(fogClipDist, fogWeakDist + 1.0), hitT);
            col = mix(col, fogColor, fogMix);
        }
        return col;
    }

    if (outdoor) {
        float skyGrad = clamp(reflectDir.z, 0.0, 1.0);
        vec3 horizon = max(fogColor, sunAmb * 0.9);
        vec3 zenith = mix(vec3(0.10, 0.18, 0.34), vec3(0.32, 0.56, 0.92), clamp(sunAmb.r * 1.4, 0.0, 1.0));
        vec3 skyCol = mix(horizon, zenith, pow(skyGrad, 0.6));
        float sunSpec = pow(max(dot(reflectDir, normalize(sunDir)), 0.0), 192.0);
        return skyCol + sunDiff * (sunSpec * 1.6);
    }

    return sunAmb * 0.25;
}
