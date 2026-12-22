#version 450
#include "vk_fog.glsl"

layout(location = 0) in vec3 vaPos;
layout(location = 1) in float vaW;
layout(location = 2) in vec2 vaTexUV;
layout(location = 3) in float vaTexW;
layout(location = 4) in float vaScreenSpace;
layout(location = 5) in vec4 vaCol;

layout(location = 0) out vec4 colour;
layout(location = 1) out vec4 texuv;
layout(location = 2) out float screenspace;

layout(set = 0, binding = 0) uniform ForcePerUBO {
    mat4 projection;
    mat4 view;
    FogParam fog;
} ubo;

void main() {
    vec4 forcepos = vec4(vaPos.x * vaW, vaPos.y * vaW, vaPos.z * vaW, vaW);
    gl_Position = ubo.projection * ubo.view * forcepos;
    // Pull strictly inside the Vulkan [0, 1] far plane proportional to w so large sky vaW cannot lose precision.
    gl_Position.z = min(gl_Position.z, gl_Position.w * 0.999995);
    colour = vaCol;
    texuv = vec4(vaTexUV.x * vaTexW, vaTexUV.y * vaTexW, 0.0, vaTexW);
    screenspace = vaScreenSpace;
}
