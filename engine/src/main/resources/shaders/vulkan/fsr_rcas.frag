#version 450

layout(location = 0) in vec2 texuv;
layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform RcasUBO {
    vec4 params; // x = sharpness (0..1), y = 1/fbW, z = 1/fbH
} ubo;

layout(set = 0, binding = 1) uniform sampler2D inputColor;

// AMD FidelityFX RCAS (Robust Contrast-Adaptive Sharpening) 5-tap cross filter.
void main() {
    vec2 texel = ubo.params.yz;
    vec3 e = texture(inputColor, texuv).rgb;
    float sharpness = clamp(ubo.params.x, 0.0, 1.0);
    if (sharpness <= 0.0001) {
        FragColour = vec4(e, 1.0);
        return;
    }

    vec3 b = texture(inputColor, texuv + vec2(0.0, -texel.y)).rgb;
    vec3 d = texture(inputColor, texuv + vec2(-texel.x, 0.0)).rgb;
    vec3 f = texture(inputColor, texuv + vec2(texel.x, 0.0)).rgb;
    vec3 h = texture(inputColor, texuv + vec2(0.0, texel.y)).rgb;

    // Approximate perceptual luminance for contrast-adaptive lobe calculation.
    float bL = b.b * 0.5 + (b.r * 0.5 + b.g);
    float dL = d.b * 0.5 + (d.r * 0.5 + d.g);
    float eL = e.b * 0.5 + (e.r * 0.5 + e.g);
    float fL = f.b * 0.5 + (f.r * 0.5 + f.g);
    float hL = h.b * 0.5 + (h.r * 0.5 + h.g);

    float nz = 0.25 * (bL + dL + fL + hL) - eL;
    float minL = min(min(min(bL, dL), min(fL, hL)), eL);
    float maxL = max(max(max(bL, dL), max(fL, hL)), eL);
    nz = clamp(abs(nz) / max(maxL - minL, 0.0001), 0.0, 1.0);
    nz = -0.5 * nz + 1.0;

    // Min and max of cross neighborhood.
    vec3 mn4 = min(min(b, d), min(f, h));
    vec3 mx4 = max(max(b, d), max(f, h));

    vec3 hitMin = mn4 / max(4.0 * mx4, vec3(0.0001));
    // Compute hitMax safely avoiding division by zero near white.
    vec3 denomMax = 4.0 * mn4 - 4.0;
    vec3 hitMax = mix(vec3(-1.0), (1.0 - mx4) / min(denomMax, vec3(-0.0001)), step(denomMax, vec3(-0.0001)));

    vec3 lobeRGB = max(-hitMin, hitMax);
    float lobe = max(-0.1875, min(max(lobeRGB.r, max(lobeRGB.g, lobeRGB.b)), 0.0)) * sharpness * nz;

    vec3 result = (lobe * (b + d + f + h) + e) / (4.0 * lobe + 1.0);
    FragColour = vec4(clamp(result, 0.0, 1.0), 1.0);
}
