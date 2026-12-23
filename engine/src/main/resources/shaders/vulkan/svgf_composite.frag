#version 450

layout(location = 0) in vec2 texuv;
layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform CompositeUBO {
    vec4 fogColorGamma; // rgb = fog color (sRGB), w = gamma
} ubo;

layout(set = 0, binding = 1) uniform sampler2D denoisedIrradiance;
layout(set = 0, binding = 2) uniform sampler2D ptAlbedo;
layout(set = 0, binding = 3) uniform sampler2D rawIrradiance;

// Midtone-preserving C1-continuous soft-shoulder tone mapper (1:1 identity below 0.75).
vec3 ptTonemap(vec3 hdr) {
    vec3 x = max(hdr, vec3(0.0));
    vec3 over = max(x - vec3(0.75), vec3(0.0));
    return min(x, vec3(0.75)) + over / (vec3(1.0) + over * 4.0);
}

void main() {
    vec4 rawIrr = texture(rawIrradiance, texuv);
    // Preserve sky pixels rendered by DrawOutdoorSky() into the main color target.
    if (rawIrr.a < 0.5)
        discard;

    vec3 irr = max(texture(denoisedIrradiance, texuv).rgb, vec3(0.0));
    vec4 albFog = texture(ptAlbedo, texuv);
    vec3 albedoLin = pow(max(albFog.rgb, vec3(0.001)), vec3(2.2));

    vec3 hdr = irr * albedoLin;
    vec3 ldr = ptTonemap(hdr);
    vec3 srgb = pow(ldr, vec3(1.0 / 2.2));
    vec3 fogged = mix(srgb, ubo.fogColorGamma.rgb, albFog.a);
    FragColour = vec4(pow(max(fogged, vec3(0.0)), vec3(1.0 / max(ubo.fogColorGamma.w, 0.001))), 1.0);
}
