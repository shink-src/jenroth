#version 450
#include "vk_fog.glsl"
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
layout(location = 6) out vec4 viewspace;

layout(set = 0, binding = 0) uniform OutBuildUBO {
    mat4 projection;
    mat4 view;
    vec4 cameraPosGamma;
    ivec4 timers; // x = waterframe, y = flowtimer, z = flowtimerms, w = watertiles
    ivec4 counts; // x = numPointLights
    FogParam fog;
    Sunlight sun;
    PointLight fspointlights[20];
} ubo;

void main() {
    viewspace = ubo.view * vec4(vaPos, 1.0);
    gl_Position = ubo.projection * viewspace;
    vertexColour = vec4(0.0, 0.0, 0.0, 1.0);
    texuv = vaTexUV;
    olayer = vaTexLayer;
    vsPos = vaPos;
    vsNorm = vaNormal;
    vsAttrib = int(vaAttrib);
}
