// Live GPU AMD FidelityFX EASU-inspired edge-directed anisotropic Lanczos2 texture upscaler.
// Uses hardware LOD derivatives to blend seamlessly into mipmapped + anisotropic sampling when minified.

float upscaleLuma(vec4 c) {
    return (0.5 * c.b + (0.5 * c.r + c.g)) * c.a;
}

void easuAccumDirection(inout vec2 dir, inout float lenSum, vec4 pCenter, vec4 pLeft, vec4 pRight, vec4 pUp, vec4 pDown,
        float weight) {
    float lC = upscaleLuma(pCenter);
    float lL = upscaleLuma(pLeft);
    float lR = upscaleLuma(pRight);
    float lU = upscaleLuma(pUp);
    float lD = upscaleLuma(pDown);

    float dc = lR - lL;
    float cb = max(abs(lR - lC), abs(lC - lL));
    float dirX = dc;
    float lenX = (cb > 0.0001) ? clamp(abs(dc) / cb, 0.0, 1.0) : 0.0;
    lenX *= lenX;
    dir.x += dirX * weight;

    float ec = lD - lU;
    float ca = max(abs(lD - lC), abs(lC - lU));
    float dirY = ec;
    float lenY = (ca > 0.0001) ? clamp(abs(ec) / ca, 0.0, 1.0) : 0.0;
    lenY *= lenY;
    dir.y += dirY * weight;

    lenSum += (lenX + lenY) * weight;
}

float easuTapWeight(vec2 offset, vec2 dir, vec2 lenScale, float lobe) {
    float u = dot(offset, dir);
    float v = dot(offset, vec2(-dir.y, dir.x));
    u *= lenScale.x;
    v *= lenScale.y;
    float d2 = min(u * u + v * v, 4.0);
    float wB = 0.4 * d2 - 1.0;
    float wA = lobe * d2 - 1.0;
    wB *= wB;
    wA *= wA;
    wB = 1.5625 * wB - 0.5625;
    return wB * wA;
}

void computeEasuBasis(vec2 f, vec4 b, vec4 c, vec4 e, vec4 pf, vec4 g, vec4 h, vec4 i, vec4 j, vec4 k, vec4 l,
        vec4 n, vec4 o, out vec2 dir, out vec2 lenScale, out float lobe) {
    dir = vec2(0.0);
    float lenSum = 0.0;

    float wF = (1.0 - f.x) * (1.0 - f.y);
    float wG = f.x * (1.0 - f.y);
    float wJ = (1.0 - f.x) * f.y;
    float wK = f.x * f.y;

    easuAccumDirection(dir, lenSum, pf, e, g, b, j, wF);
    easuAccumDirection(dir, lenSum, g, pf, h, c, k, wG);
    easuAccumDirection(dir, lenSum, j, i, k, pf, n, wJ);
    easuAccumDirection(dir, lenSum, k, j, l, g, o, wK);

    float dirLenSq = dot(dir, dir);
    if (dirLenSq < 0.00001) {
        dir = vec2(1.0, 0.0);
    } else {
        dir *= inversesqrt(dirLenSq);
    }

    float len = clamp(lenSum * 0.5, 0.0, 1.0);
    len *= len;
    float stretch = (dir.x * dir.x + dir.y * dir.y) / max(abs(dir.x), abs(dir.y));
    lenScale = vec2(1.0 + (stretch - 1.0) * len, 1.0 - 0.5 * len);
    lobe = 0.5 - 0.29 * len;
}

ivec2 wrapOrClampArrayCoord(ivec2 coord, ivec2 size, bool clampEdges) {
    if (clampEdges)
        return clamp(coord, ivec2(0), size - ivec2(1));
    return ((coord % size) + size) % size;
}

vec4 fetchArrayTap(sampler2DArray tex, ivec2 coord, ivec2 size, int layer, bool clampEdges) {
    return texelFetch(tex, ivec3(wrapOrClampArrayCoord(coord, size, clampEdges), layer), 0);
}

vec4 sampleArrayUpscaledWithLod(sampler2DArray tex, vec2 uv, float layer, bool clampEdges, float texelsPerPixel) {
    vec4 baseSample = texture(tex, vec3(uv, layer));
    ivec2 size = textureSize(tex, 0).xy;
    if (size.x <= 2 || size.y <= 2)
        return baseSample;

    float blend = smoothstep(1.25, 0.75, texelsPerPixel);
    if (blend <= 0.001)
        return baseSample;

    vec2 fSize = vec2(size);
    vec2 pos = uv * fSize - 0.5;
    vec2 baseF = floor(pos);
    vec2 f = pos - baseF;
    ivec2 p = ivec2(baseF);
    int ilayer = int(layer + 0.5);

    vec4 b = fetchArrayTap(tex, p + ivec2(0, -1), size, ilayer, clampEdges);
    vec4 c = fetchArrayTap(tex, p + ivec2(1, -1), size, ilayer, clampEdges);
    vec4 e = fetchArrayTap(tex, p + ivec2(-1, 0), size, ilayer, clampEdges);
    vec4 pf = fetchArrayTap(tex, p + ivec2(0, 0), size, ilayer, clampEdges);
    vec4 g = fetchArrayTap(tex, p + ivec2(1, 0), size, ilayer, clampEdges);
    vec4 h = fetchArrayTap(tex, p + ivec2(2, 0), size, ilayer, clampEdges);
    vec4 i = fetchArrayTap(tex, p + ivec2(-1, 1), size, ilayer, clampEdges);
    vec4 j = fetchArrayTap(tex, p + ivec2(0, 1), size, ilayer, clampEdges);
    vec4 k = fetchArrayTap(tex, p + ivec2(1, 1), size, ilayer, clampEdges);
    vec4 l = fetchArrayTap(tex, p + ivec2(2, 1), size, ilayer, clampEdges);
    vec4 n = fetchArrayTap(tex, p + ivec2(0, 2), size, ilayer, clampEdges);
    vec4 o = fetchArrayTap(tex, p + ivec2(1, 2), size, ilayer, clampEdges);

    vec2 dir;
    vec2 lenScale;
    float lobe;
    computeEasuBasis(f, b, c, e, pf, g, h, i, j, k, l, n, o, dir, lenScale, lobe);

    float wB = easuTapWeight(vec2(0.0, -1.0) - f, dir, lenScale, lobe);
    float wC = easuTapWeight(vec2(1.0, -1.0) - f, dir, lenScale, lobe);
    float wE = easuTapWeight(vec2(-1.0, 0.0) - f, dir, lenScale, lobe);
    float wF = easuTapWeight(vec2(0.0, 0.0) - f, dir, lenScale, lobe);
    float wG = easuTapWeight(vec2(1.0, 0.0) - f, dir, lenScale, lobe);
    float wH = easuTapWeight(vec2(2.0, 0.0) - f, dir, lenScale, lobe);
    float wI = easuTapWeight(vec2(-1.0, 1.0) - f, dir, lenScale, lobe);
    float wJ = easuTapWeight(vec2(0.0, 1.0) - f, dir, lenScale, lobe);
    float wK = easuTapWeight(vec2(1.0, 1.0) - f, dir, lenScale, lobe);
    float wL = easuTapWeight(vec2(2.0, 1.0) - f, dir, lenScale, lobe);
    float wN = easuTapWeight(vec2(0.0, 2.0) - f, dir, lenScale, lobe);
    float wO = easuTapWeight(vec2(1.0, 2.0) - f, dir, lenScale, lobe);

    float wSum = wB + wC + wE + wF + wG + wH + wI + wJ + wK + wL + wN + wO;
    vec4 accum = b * wB + c * wC + e * wE + pf * wF + g * wG + h * wH
               + i * wI + j * wJ + k * wK + l * wL + n * wN + o * wO;
    vec4 upscaled = (abs(wSum) > 0.0001) ? accum / wSum : baseSample;

    vec4 min4 = min(min(pf, g), min(j, k));
    vec4 max4 = max(max(pf, g), max(j, k));
    upscaled = clamp(upscaled, min4, max4);

    return mix(baseSample, upscaled, blend);
}

vec4 sampleArrayUpscaled(sampler2DArray tex, vec2 uv, float layer, bool clampEdges) {
    vec2 fSize = vec2(textureSize(tex, 0).xy);
    vec2 dx = dFdx(uv * fSize);
    vec2 dy = dFdy(uv * fSize);
    float texelsPerPixel = sqrt(max(dot(dx, dx), dot(dy, dy)));
    return sampleArrayUpscaledWithLod(tex, uv, layer, clampEdges, texelsPerPixel);
}

vec4 fetchSpriteTexel(sampler2D tex, sampler2D paltex, ivec2 coord, ivec2 size, int paletteid) {
    ivec2 c = clamp(coord, ivec2(0), size - ivec2(1));
    vec4 raw = texelFetch(tex, c, 0);
    if (paletteid > 0) {
        int index = int(raw.r * 255.0 + 0.5);
        if (index == 0)
            return vec4(0.0);
        vec4 pal = texelFetch(paltex, ivec2(index, paletteid), 0);
        return vec4(pal.rgb, 1.0);
    }
    return raw;
}

vec4 sampleBaseSprite(sampler2D tex, sampler2D paltex, vec2 uv, int paletteid) {
    vec4 raw = texture(tex, uv);
    if (paletteid > 0) {
        int index = int(raw.r * 255.0);
        if (index > 0) {
            vec4 pal = texelFetch(paltex, ivec2(index, paletteid), 0);
            return vec4(pal.rgb, 1.0);
        }
        return vec4(0.0);
    }
    return raw;
}

vec4 sampleSpriteUpscaled(sampler2D tex, sampler2D paltex, vec2 uv, int paletteid, bool sharpenCutout) {
    ivec2 size = textureSize(tex, 0);
    vec2 fSize = vec2(size);
    vec2 dx = dFdx(uv * fSize);
    vec2 dy = dFdy(uv * fSize);
    float texelsPerPixel = sqrt(max(dot(dx, dx), dot(dy, dy)));

    vec4 baseSample = sampleBaseSprite(tex, paltex, uv, paletteid);
    if (size.x <= 2 || size.y <= 2)
        return baseSample;

    float blend = (paletteid > 0)
            ? smoothstep(1.6, 0.9, texelsPerPixel)
            : smoothstep(1.25, 0.75, texelsPerPixel);
    if (blend <= 0.001)
        return baseSample;

    vec2 pos = uv * fSize - 0.5;
    vec2 baseF = floor(pos);
    vec2 f = pos - baseF;
    ivec2 p = ivec2(baseF);

    vec4 b = fetchSpriteTexel(tex, paltex, p + ivec2(0, -1), size, paletteid);
    vec4 c = fetchSpriteTexel(tex, paltex, p + ivec2(1, -1), size, paletteid);
    vec4 e = fetchSpriteTexel(tex, paltex, p + ivec2(-1, 0), size, paletteid);
    vec4 pf = fetchSpriteTexel(tex, paltex, p + ivec2(0, 0), size, paletteid);
    vec4 g = fetchSpriteTexel(tex, paltex, p + ivec2(1, 0), size, paletteid);
    vec4 h = fetchSpriteTexel(tex, paltex, p + ivec2(2, 0), size, paletteid);
    vec4 i = fetchSpriteTexel(tex, paltex, p + ivec2(-1, 1), size, paletteid);
    vec4 j = fetchSpriteTexel(tex, paltex, p + ivec2(0, 1), size, paletteid);
    vec4 k = fetchSpriteTexel(tex, paltex, p + ivec2(1, 1), size, paletteid);
    vec4 l = fetchSpriteTexel(tex, paltex, p + ivec2(2, 1), size, paletteid);
    vec4 n = fetchSpriteTexel(tex, paltex, p + ivec2(0, 2), size, paletteid);
    vec4 o = fetchSpriteTexel(tex, paltex, p + ivec2(1, 2), size, paletteid);

    vec2 dir;
    vec2 lenScale;
    float lobe;
    computeEasuBasis(f, b, c, e, pf, g, h, i, j, k, l, n, o, dir, lenScale, lobe);

    float wB = easuTapWeight(vec2(0.0, -1.0) - f, dir, lenScale, lobe);
    float wC = easuTapWeight(vec2(1.0, -1.0) - f, dir, lenScale, lobe);
    float wE = easuTapWeight(vec2(-1.0, 0.0) - f, dir, lenScale, lobe);
    float wF = easuTapWeight(vec2(0.0, 0.0) - f, dir, lenScale, lobe);
    float wG = easuTapWeight(vec2(1.0, 0.0) - f, dir, lenScale, lobe);
    float wH = easuTapWeight(vec2(2.0, 0.0) - f, dir, lenScale, lobe);
    float wI = easuTapWeight(vec2(-1.0, 1.0) - f, dir, lenScale, lobe);
    float wJ = easuTapWeight(vec2(0.0, 1.0) - f, dir, lenScale, lobe);
    float wK = easuTapWeight(vec2(1.0, 1.0) - f, dir, lenScale, lobe);
    float wL = easuTapWeight(vec2(2.0, 1.0) - f, dir, lenScale, lobe);
    float wN = easuTapWeight(vec2(0.0, 2.0) - f, dir, lenScale, lobe);
    float wO = easuTapWeight(vec2(1.0, 2.0) - f, dir, lenScale, lobe);

    float wSum = wB + wC + wE + wF + wG + wH + wI + wJ + wK + wL + wN + wO;
    float aAccum = b.a * wB + c.a * wC + e.a * wE + pf.a * wF + g.a * wG + h.a * wH
                 + i.a * wI + j.a * wJ + k.a * wK + l.a * wL + n.a * wN + o.a * wO;
    float min4A = min(min(pf.a, g.a), min(j.a, k.a));
    float max4A = max(max(pf.a, g.a), max(j.a, k.a));
    float outA = clamp((abs(wSum) > 0.0001) ? aAccum / wSum : baseSample.a, min4A, max4A);
    if (sharpenCutout && paletteid != 0)
        outA = smoothstep(0.35, 0.65, outA);

    // Alpha-weighted RGB reconstruction avoids dark halos from transparent palette texels.
    float awB = wB * b.a;
    float awC = wC * c.a;
    float awE = wE * e.a;
    float awF = wF * pf.a;
    float awG = wG * g.a;
    float awH = wH * h.a;
    float awI = wI * i.a;
    float awJ = wJ * j.a;
    float awK = wK * k.a;
    float awL = wL * l.a;
    float awN = wN * n.a;
    float awO = wO * o.a;

    float awSum = awB + awC + awE + awF + awG + awH + awI + awJ + awK + awL + awN + awO;
    vec3 rgbAccum = b.rgb * awB + c.rgb * awC + e.rgb * awE + pf.rgb * awF + g.rgb * awG + h.rgb * awH
                  + i.rgb * awI + j.rgb * awJ + k.rgb * awK + l.rgb * awL + n.rgb * awN + o.rgb * awO;
    vec3 outRgb = (abs(awSum) > 0.0001) ? rgbAccum / awSum : baseSample.rgb;

    vec3 minRgb = vec3(1.0);
    vec3 maxRgb = vec3(0.0);
    bool anyOpaque = false;
    if (pf.a > 0.001) { minRgb = min(minRgb, pf.rgb); maxRgb = max(maxRgb, pf.rgb); anyOpaque = true; }
    if (g.a > 0.001)  { minRgb = min(minRgb, g.rgb);  maxRgb = max(maxRgb, g.rgb);  anyOpaque = true; }
    if (j.a > 0.001)  { minRgb = min(minRgb, j.rgb);  maxRgb = max(maxRgb, j.rgb);  anyOpaque = true; }
    if (k.a > 0.001)  { minRgb = min(minRgb, k.rgb);  maxRgb = max(maxRgb, k.rgb);  anyOpaque = true; }
    if (anyOpaque)
        outRgb = clamp(outRgb, minRgb, maxRgb);

    return mix(baseSample, vec4(outRgb, outA), blend);
}
