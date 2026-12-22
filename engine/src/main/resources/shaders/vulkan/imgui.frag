#version 450

layout(location = 0) in vec4 inColor;
layout(location = 1) in vec2 inUv;

layout(location = 0) out vec4 outColor;

layout(set = 0, binding = 0) uniform sampler2D fontTex;

void main() {
    outColor = inColor * texture(fontTex, inUv);
}
