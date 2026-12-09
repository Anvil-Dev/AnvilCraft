#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 colorGame = texture(DiffuseSampler, texCoord);
    vec4 bloom = texture(BloomSampler, texCoord);
    vec3 finalColor = colorGame.rgb + bloom.rgb * pow(0.08, length(colorGame.rgb) * 0.8);
    fragColor = vec4(finalColor, colorGame.a + bloom.a);
}
