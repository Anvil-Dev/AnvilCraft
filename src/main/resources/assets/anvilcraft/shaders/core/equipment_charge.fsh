#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    float brightness = max(max(texel.r, texel.g), texel.b);
    fragColor = vec4(vec3(brightness), texel.a) * vertexColor * ColorModulator;
    if (fragColor.a < 0.1) discard;
}
