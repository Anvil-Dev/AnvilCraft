#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:projection.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:fullscreen_triangle.glsl>

layout(location = 0) out vec3 localRay;

vec3 unproject(mat4 inverseProjection, vec4 position) {
    vec4 unprojected = inverseProjection * position;
    return unprojected.xyz / unprojected.w;
}

void main() {
    vec2 position = fullscreen_triangle_position();
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    float z = 0.0;
    #else
    float z = -1.0;
    #endif
    gl_Position = vec4(position, z, 1.0);
    mat4 inverseProjection = inverse(ProjMat);
    vec3 viewRay = unproject(inverseProjection, vec4(position, 0.0, 1.0))
        - unproject(inverseProjection, vec4(position, 1.0, 1.0));
    localRay = mat3(inverse(ModelViewMat)) * viewRay;
}
