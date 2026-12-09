#version 330
#extension GL_ARB_separate_shader_objects : require

#define MUN_SHADOW_CASTER
#include <anvilcraft:mun/mun_shadow_uniforms.glsl>
#include <anvilcraft:mun/mun_solar.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec2 texCoord;
layout(location = 1) out vec2 opacity;
layout(location = 2) out vec4 shadowColor;

void main() {
    // Resolve model-local world rays before introducing the movable map window.
    vec3 projected = solarProject(Position);
    vec2 subpixel = floor(projected.xz * ShadowScale.z * 256.0 + 0.5) / (ShadowScale.z * 256.0);
    float clipZ = projected.y * ShadowScale.y + ChunkOffset.z;
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    clipZ = clipZ * 0.5 + 0.5;
    #endif
    gl_Position = vec4(subpixel.x * ShadowScale.x + ChunkOffset.x,
        -subpixel.y * ShadowScale.x + ChunkOffset.y, clipZ, 1.0);
    texCoord = UV0;
    opacity = Color.ra;
    shadowColor = Color;
}
