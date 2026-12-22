#version 450
#include "vk_fog.glsl"

layout(location = 0) in vec3 vaPos;
layout(location = 1) in vec2 vaTexUV;
layout(location = 2) in float vaTexLayer;
layout(location = 3) in vec4 vaColours;

layout(location = 0) out vec4 vertexColour;
layout(location = 1) out vec2 texuv;
layout(location = 2) out vec4 viewspace;

layout(set = 0, binding = 0) uniform DecalUBO {
    mat4 projection;
    mat4 view;
    vec4 params; // x = decalbias
    FogParam fog;
} ubo;

void main() {
    viewspace = ubo.view * vec4(vaPos, 1.0);
    gl_Position = ubo.projection * viewspace;
    gl_Position.z -= ubo.params.x;
    vertexColour = vec4(vaColours.rgb, 1.0);
    texuv = vaTexUV;
}
