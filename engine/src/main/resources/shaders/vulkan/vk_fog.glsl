struct FogParam {
    vec4 colorWeak;          // rgb = color, a = weakDensity
    vec4 densitiesDistances; // x = strongDensity, y = weakDistance, z = strongDistance, w = clipDistance
};

float safeSmooth(float edge0, float edge1, float x) {
    if (edge0 >= edge1)
        return 0.0;
    return smoothstep(edge0, edge1, x);
}

float getFogRatio(FogParam fog, float dist) {
    float weakDensity = fog.colorWeak.a;
    float strongDensity = fog.densitiesDistances.x;
    float weakDistance = fog.densitiesDistances.y;
    float strongDistance = fog.densitiesDistances.z;
    float clipDistance = fog.densitiesDistances.w;
    return weakDensity
        + (strongDensity - weakDensity) * safeSmooth(weakDistance, strongDistance, dist)
        + (1.0 - strongDensity) * safeSmooth(strongDistance, clipDistance, dist);
}

float getFogAlpha(FogParam fog, float dist) {
    return 1.0 - safeSmooth(fog.densitiesDistances.z, fog.densitiesDistances.w, dist);
}
