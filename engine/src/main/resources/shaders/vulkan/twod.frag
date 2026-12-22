#version 450
#include "vk_texupscale.glsl"

layout(location = 0) in vec4 colour;
layout(location = 1) in vec2 texuv;
layout(location = 2) flat in int paletteid;

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform TwoDUBO {
    mat4 projection;
    mat4 view;
    vec4 params; // x = textureUpscaling
} ubo;

layout(set = 0, binding = 1) uniform sampler2D texture0;
layout(set = 0, binding = 2) uniform sampler2D paltex2D;

void main() {
    vec4 fragcol;
    if (ubo.params.x > 0.5) {
        fragcol = sampleSpriteUpscaled(texture0, paltex2D, texuv, paletteid, false);
    } else {
        fragcol = texture(texture0, texuv);
        int index = int(fragcol.r * 255.0);
        vec4 newcol = texelFetch(paltex2D, ivec2(index, paletteid), 0);

        if (paletteid > 0 && index > 0)
            fragcol = vec4(newcol.r, newcol.g, newcol.b, 1.0);
    }

    FragColour = fragcol * colour;
}
