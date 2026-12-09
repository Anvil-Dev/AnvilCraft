#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord;
layout(location = 1) in vec2 opacity;
layout(location = 2) in vec4 shadowColor;

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    ivec2 pixel = clamp(ivec2(texCoord * vec2(size)), ivec2(0), size - 1);
#ifdef MUN_SHADOW_OPAQUE_ONLY
    vec4 texel = texelFetch(Sampler0, pixel, 0) * shadowColor;
    if (texel.a < 1.0) discard;
#else
    if (opacity.x < 0.5) {
        if (texelFetch(Sampler0, pixel, 0).a * opacity.y < 0.5) discard;
    }
#endif
}
