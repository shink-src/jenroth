#version 450
#include "vk_fog.glsl"
#include "vk_texupscale.glsl"

layout(location = 0) in vec4 colour;
layout(location = 1) in vec2 texuv;
layout(location = 2) in float screenspace;
layout(location = 3) flat in int paletteid;

layout(location = 0) out vec4 FragColour;

layout(set = 0, binding = 0) uniform BillboardUBO {
    mat4 projection;
    mat4 view;
    FogParam fog;
    vec4 params; // x = gamma, y = textureUpscaling
} ubo;

layout(set = 0, binding = 1) uniform sampler2D texture0;
layout(set = 0, binding = 2) uniform sampler2D paltex2D;

void main() {
    vec4 fragcol;
    if (ubo.params.y > 0.5) {
        fragcol = sampleSpriteUpscaled(texture0, paltex2D, texuv, paletteid, true);
    } else {
        fragcol = texture(texture0, texuv);
        int index = int(fragcol.r * 255.0);
        vec4 newcol = texelFetch(paltex2D, ivec2(index, paletteid), 0);

        if (paletteid > 0 && index > 0)
            fragcol = vec4(newcol.r, newcol.g, newcol.b, 1.0);
    }

    fragcol *= colour;

    float fograt = getFogRatio(ubo.fog, screenspace);
    if (fragcol.a < 0.004) fograt = 0.0;

    float alpha = getFogAlpha(ubo.fog, screenspace);
    FragColour = mix(fragcol, vec4(ubo.fog.colorWeak.rgb, alpha), fograt);
    FragColour.rgb = pow(max(FragColour.rgb, vec3(0.0)), vec3(1.0 / max(ubo.params.x, 0.001)));
}
