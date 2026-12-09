#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:fog.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 0) out vec3 localPosition;
layout(location = 1) out float vertexDistance;
layout(location = 2) out float cylindricalVertexDistance;
layout(location = 3) out float atmosphereOpacity;
layout(location = 4) flat out vec3 CameraLocal;
layout(location = 5) flat out vec3 LightLocal;
layout(location = 6) out vec3 AtmosphereColor;

void main() {
    vec4 position = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * position;
    vertexDistance = length(position.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(position.xyz);
    atmosphereOpacity = Color.a;
    mat4 inversePose = inverse(TextureMat);
    localPosition = (inversePose * vec4(Position, 1.0)).xyz - vec3(0.5);
    CameraLocal = (inversePose * vec4(0.0, 0.0, 0.0, 1.0)).xyz - vec3(0.5);
    LightLocal = normalize(mat3(inversePose) * normalize(vec3(0.7, 0.5, 0.5)));
    AtmosphereColor = Color.rgb;
}
