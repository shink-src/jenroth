#version 450
#include "vk_fog.glsl"

layout(location = 0) in vec4 colour;
layout(location = 1) in vec4 texuv;
layout(location = 2) in float screenspace;

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform ForcePerUBO {
    mat4 projection;
    mat4 view;
    FogParam fog;
} ubo;

layout(set = 0, binding = 1) uniform sampler2D texture0;

void main() {
    vec4 fragcol = textureProj(texture0, texuv) * colour;
    float fograt = getFogRatio(ubo.fog, screenspace);
    if (fragcol.a < 0.004) fograt = 0.0;
    FragColour = mix(fragcol, vec4(ubo.fog.colorWeak.rgb, 1.0), fograt);
}
