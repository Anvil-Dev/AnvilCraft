#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:fog.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 texCoord0;
layout(location = 2) in vec3 skyPosition;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    // Sky haze follows elevation, so terrain render distance cannot hide the orbital rings.
    float elevation = max(normalize(skyPosition).y, 0.0);
    float haze = 1.0 - 0.65 * elevation;
    fragColor = vec4(mix(color.rgb, FogColor.rgb, haze * FogColor.a), color.a);
}
