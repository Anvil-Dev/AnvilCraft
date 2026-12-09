#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) out uvec2 fragColor;

void main() {
    fragColor = uvec2(0xFFFFFFu, 0xFFFFFFu);
}
