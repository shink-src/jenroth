#version 450

layout(location = 0) in vec2 texuv;
layout(location = 1) in vec4 col0;
layout(location = 2) in vec4 col1;
layout(location = 3) in vec4 col2;
layout(location = 4) in vec4 col3;

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 1) uniform sampler2D texture0;

void main() {
    vec4 weights = texture(texture0, texuv);
    FragColour = mat4(col0, col1, col2, col3) * weights;
}
