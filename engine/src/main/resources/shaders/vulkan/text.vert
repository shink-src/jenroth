#version 450

layout(location = 0) in vec3 vaPos;
layout(location = 1) in vec2 vaTexUV;
layout(location = 2) in vec4 vaCol0;
layout(location = 3) in vec4 vaCol1;
layout(location = 4) in vec4 vaCol2;
layout(location = 5) in vec4 vaCol3;

layout(location = 0) out vec2 texuv;
layout(location = 1) out vec4 col0;
layout(location = 2) out vec4 col1;
layout(location = 3) out vec4 col2;
layout(location = 4) out vec4 col3;

layout(set = 0, binding = 0) uniform MatrixUBO {
    mat4 projection;
    mat4 view;
} ubo;

void main() {
    gl_Position = ubo.projection * ubo.view * vec4(vaPos, 1.0);
    texuv = vaTexUV;
    col0 = vaCol0;
    col1 = vaCol1;
    col2 = vaCol2;
    col3 = vaCol3;
}
