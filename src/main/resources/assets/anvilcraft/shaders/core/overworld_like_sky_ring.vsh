#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV2;

uniform sampler2D Sampler2;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 texCoord0;
layout(location = 2) out vec3 skyPosition;

void main() {
    vec3 pos = Position + ModelOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    // Sky geometry belongs at the far plane, independently of the terrain view distance.
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    gl_Position.z = 0.0;
    #else
    gl_Position.z = -gl_Position.w;
    #endif
    vertexColor = Color * sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
    skyPosition = pos;
}
