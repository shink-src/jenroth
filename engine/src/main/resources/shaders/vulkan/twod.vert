#version 450

layout(location = 0) in vec3 vaPos;
layout(location = 1) in vec2 vaTexUV;
layout(location = 2) in vec4 vaCol;
layout(location = 3) in float vaTexId;
layout(location = 4) in float palid;

layout(location = 0) out vec4 colour;
layout(location = 1) out vec2 texuv;
layout(location = 2) flat out int paletteid;

layout(set = 0, binding = 0) uniform TwoDUBO {
    mat4 projection;
    mat4 view;
    vec4 params; // x = textureUpscaling
} ubo;

void main() {
    gl_Position = ubo.projection * ubo.view * vec4(vaPos, 1.0);
    colour = vaCol;
    texuv = vaTexUV;
    paletteid = int(palid);
}
