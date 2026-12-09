#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>
#include <anvilcraft:mun/mun_surface_uniforms.glsl>

#ifdef MUN_TERRAIN
#include <minecraft:globals.glsl>
#include <minecraft:terrainglobals.glsl>
#ifndef MULTIDRAW_TERRAIN
#include <minecraft:chunksection.glsl>
#endif

#ifdef MULTIDRAW_TERRAIN
layout(location = 0) in ivec3 ChunkPosition;
layout(location = 1) in float ChunkVisibility;
layout(location = 2) in ivec2 BufferStartOffsets;
#endif

uniform usamplerBuffer TerrainVertexBuffer;
#else
#include <minecraft:dynamictransforms.glsl>
#ifdef MUN_ENTITY
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;
#ifndef NO_OVERLAY
uniform sampler2D Sampler1;
#endif
#else
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV2;
#endif
#endif

uniform sampler2D Sampler2;

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 vertexColor;
layout(location = 3) out vec4 overlayColor;
layout(location = 4) out vec3 blockLight;
layout(location = 5) out float skyAccess;
layout(location = 6) out vec3 worldPosition;
layout(location = 7) out vec2 texCoord0;
layout(location = 8) out float chunkVisibility;
#ifdef GLINT
layout(location = 9) out vec2 texCoordGlint;
#endif

#ifdef MUN_TERRAIN
vec3 unpackPosition(int packed) {
    return vec3((packed & 0xFF) - 7, ((packed >> 8) & 0xFF) - 7, ((packed >> 16) & 0xFF) - 7) / 15.0f;
}

vec4 unpackUnorm(uint packed) {
    return vec4((packed & 0xFFu), ((packed >> 8u) & 0xFFu), ((packed >> 16u) & 0xFFu), ((packed >> 24u) & 0xFFu)) / 255.0f;
}

struct VertexData {
    vec3 position;
    vec4 color;
    vec2 UV0;
    vec2 UV2;
};

VertexData decodeVertex(usamplerBuffer vertexBuffer, ivec2 vertexBufferOffsets, int vertexID) {
    int faceID = vertexID >> 2;
    int cornerID = vertexID & 3;

    int startOffset = vertexBufferOffsets.x + faceID * PER_FACE_INCREMENT;

    uvec4 packedData1 = texelFetch(vertexBuffer, startOffset);
    uvec4 packedData2 = texelFetch(vertexBuffer, startOffset + 1);

    int posPacked = int(packedData1.x);
    uint colorPacked = packedData1.y;
    int bakedQuadIndex = int(packedData2.y);

    uint brightnessPacked = packedData1.z;
    uint brightnessShiftVal = 8u * uint(cornerID);
    uint brightnessUint = (brightnessPacked >> brightnessShiftVal) & 0xFFu;
    float brightness = brightnessUint / 255.0;

    uint lightCoord01 = packedData1.w;
    uint lightCoord23 = packedData2.r;
    uint lightCoordUint = ((cornerID >> 1) == 1) ? lightCoord23 : lightCoord01;

    uint shiftVal = 16u * (uint(cornerID) & 1u);
    lightCoordUint = (lightCoordUint >> shiftVal) & 0xFFFFu;
    vec2 UV2 = unpackUnorm(lightCoordUint).xy;

    int bakedQuadBufferIndex = vertexBufferOffsets.y + (bakedQuadIndex * PER_BAKED_FACE_INCREMENT) + cornerID * PER_BAKED_FACE_VERTEX_INCREMENT;
    vec4 bakedPackedData1 = uintBitsToFloat(texelFetch(vertexBuffer, bakedQuadBufferIndex));
    float uv0V = uintBitsToFloat(texelFetch(vertexBuffer, bakedQuadBufferIndex + 1).r);

    vec3 position = unpackPosition(posPacked) + vec3(bakedPackedData1.x, bakedPackedData1.y, bakedPackedData1.z);
    vec4 color = vec4(unpackUnorm(colorPacked).yzw * brightness, 1.0f);
    vec2 UV0 = vec2(bakedPackedData1.w, uv0V);

    return VertexData(position, color, UV0, UV2);
}
#endif

void main() {
#ifdef MUN_TERRAIN
    VertexData vertexData = decodeVertex(TerrainVertexBuffer, BufferStartOffsets, gl_VertexIndex);
    vec3 pos = vertexData.position + (ChunkPosition - CameraBlockPos) + CameraOffset;
    vertexColor = vertexData.color;
    blockLight = sample_lightmap(Sampler2, vec2(vertexData.UV2.x, 0.0)).rgb;
    skyAccess = clamp(vertexData.UV2.y * (255.0 / 240.0), 0.0, 1.0);
    texCoord0 = vertexData.UV0;
    const float chunkFullyVisibleRange = 16.0;
    float dist = length(pos);
    chunkVisibility = mix(1.0, ChunkVisibility, clamp((dist - chunkFullyVisibleRange) / chunkFullyVisibleRange, 0.0, 1.0));
#elif defined(MUN_ENTITY)
    vec3 pos = Position;
    vertexColor = Color;
    blockLight = sample_lightmap(Sampler2, ivec2(UV2.x, 0)).rgb;
    skyAccess = clamp(float(UV2.y) / 240.0, 0.0, 1.0);
    texCoord0 = UV0;
#ifdef APPLY_TEXTURE_MATRIX
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
#ifdef GLINT
    texCoordGlint = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
#endif
    chunkVisibility = 1.0;
#else
    vec3 pos = Position + ModelOffset;
    vertexColor = Color;
    blockLight = sample_lightmap(Sampler2, ivec2(UV2.x, 0)).rgb;
    skyAccess = clamp(float(UV2.y) / 240.0, 0.0, 1.0);
    texCoord0 = UV0;
    chunkVisibility = 1.0;
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    worldPosition = pos + CameraPosition;
#if defined(MUN_ENTITY) && !defined(NO_OVERLAY)
    overlayColor = texelFetch(Sampler1, UV1, 0);
#else
    overlayColor = vec4(0.0, 0.0, 0.0, 1.0);
#endif
}
