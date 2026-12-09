#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord;
layout(location = 1) in vec2 opacity;
layout(location = 2) in vec4 shadowColor;
layout(location = 0) out uvec2 fragColor;

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    ivec2 pixel = clamp(ivec2(texCoord * vec2(size)), ivec2(0), size - 1);
    vec4 texel = texelFetch(Sampler0, pixel, 0) * shadowColor;
    if (texel.a <= 0.0 || texel.a >= 1.0) discard;
    vec3 transmission = (1.0 - texel.a) * mix(vec3(1.0), texel.rgb, texel.a);
    uvec3 color = uvec3(round(clamp(transmission, 0.0, 1.0) * 255.0));
    // Pack RGB and 24-bit depth into one integer sampler without losing depth precision.
    fragColor = uvec2(color.r | (color.g << 8u) | (color.b << 16u), uint(gl_FragCoord.z * 16777215.0));
}
