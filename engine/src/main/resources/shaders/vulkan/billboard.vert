#version 450
#include "vk_fog.glsl"

layout(location = 0) in vec3 vaPos;
layout(location = 1) in vec2 vaTexUV;
layout(location = 2) in vec4 vaCol;
layout(location = 3) in float vaScreenSpace;
layout(location = 4) in float vaTexId;
layout(location = 5) in float palid;

layout(location = 0) out vec4 colour;
layout(location = 1) out vec2 texuv;
layout(location = 2) out float screenspace;
layout(location = 3) flat out int paletteid;

layout(set = 0, binding = 0) uniform BillboardUBO {
    mat4 projection;
    mat4 view;
    FogParam fog;
    vec4 params; // x = gamma
} ubo;

void main() {
    gl_Position = ubo.projection * ubo.view * vec4(vaPos, 1.0);
    colour = vec4(vaCol.r, vaCol.g, vaCol.b, 1.0);
    texuv = vaTexUV;
    screenspace = vaScreenSpace;
    paletteid = int(palid);
}
