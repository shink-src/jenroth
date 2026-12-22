#version 450

layout(location = 0) in vec2 vaPos;
layout(location = 1) in vec4 vaCol;

layout(location = 0) out vec4 colour;

layout(set = 0, binding = 0) uniform MatrixUBO {
    mat4 projection;
    mat4 view;
} ubo;

void main() {
    vec4 adjpos = ubo.view * vec4(vaPos, 0.0, 1.0);
    adjpos.x += 0.5;
    adjpos.y += 0.5;
    gl_Position = ubo.projection * adjpos;
    colour = vaCol;
}
