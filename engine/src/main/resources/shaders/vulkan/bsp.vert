#version 450
#include "vk_lighting.glsl"

layout(location = 0) in vec3 vaPos;
layout(location = 1) in vec2 vaTexUV;
layout(location = 2) in float vaTexLayer;
layout(location = 3) in vec3 vaNormal;
layout(location = 4) in float vaAttrib;

layout(location = 0) out vec4 vertexColour;
layout(location = 1) out vec2 texuv;
layout(location = 2) flat out float olayer;
layout(location = 3) out vec3 vsPos;
layout(location = 4) out vec3 vsNorm;
layout(location = 5) flat out int vsAttrib;

layout(set = 0, binding = 0) uniform BspUBO {
    mat4 projection;
    mat4 view;
    vec4 cameraPosGamma;
    ivec4 timers; // x = waterframe, y = flowtimer, z = flowtimerms, w = watertiles
    ivec4 counts; // x = numPointLights
    Sunlight sun;
    PointLight fspointlights[40];
} ubo;

void main() {
    gl_Position = ubo.projection * ubo.view * vec4(vaPos, 1.0);
    vertexColour = vec4(0.0005 * vaPos.y, 0.30, 0.30, 1.0);
    texuv = vaTexUV;
    olayer = vaTexLayer;
    vsPos = vaPos;
    vsNorm = vaNormal;
    vsAttrib = int(vaAttrib);
}
