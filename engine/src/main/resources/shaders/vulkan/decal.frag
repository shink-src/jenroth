#version 450
#include "vk_fog.glsl"

layout(location = 0) in vec4 vertexColour;
layout(location = 1) in vec2 texuv;
layout(location = 2) in vec4 viewspace;

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform DecalUBO {
    mat4 projection;
    mat4 view;
    vec4 params; // x = decalbias
    FogParam fog;
} ubo;

layout(set = 0, binding = 1) uniform sampler2D texture0;

void main() {
    vec4 fragcol = texture(texture0, texuv) * vertexColour;
    float fograt = getFogRatio(ubo.fog, abs(viewspace.z / max(abs(viewspace.w), 0.0001)));
    if (fragcol.a < 0.004) fograt = 0.0;
    FragColour = mix(fragcol, vec4(0.0), fograt);
}
