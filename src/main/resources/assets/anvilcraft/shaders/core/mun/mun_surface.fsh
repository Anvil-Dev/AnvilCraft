#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:oit.glsl>
#include <anvilcraft:mun/mun_surface_uniforms.glsl>
#include <anvilcraft:mun/mun_surface.glsl>
#ifdef MUN_TERRAIN
#include <minecraft:globals.glsl>
#include <minecraft:terrainglobals.glsl>
#include <minecraft:texture_sampling.glsl>
#ifdef CHECK_WATER_MASK
uniform sampler2D WaterMaskSampler;
#endif
#define ColorModulator vec4(1.0)
#else
#include <minecraft:dynamictransforms.glsl>
#ifdef GLINT
#include <minecraft:globals.glsl>
uniform sampler2D GlintSampler;
#endif
#endif

uniform sampler2D Sampler0;
#ifdef DISSOLVE
uniform sampler2D DissolveMaskSampler;
#endif

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec4 overlayColor;
layout(location = 4) in vec3 blockLight;
layout(location = 5) in float skyAccess;
layout(location = 6) in vec3 worldPosition;
layout(location = 7) in vec2 texCoord0;
layout(location = 8) in float chunkVisibility;
#ifdef GLINT
layout(location = 9) in vec2 texCoordGlint;
#endif

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 geometricNormal = cross(dFdx(worldPosition), dFdy(worldPosition));
    vec3 normal = normalize(dot(geometricNormal, geometricNormal) > 1e-12 ? geometricNormal : vec3(0.0, 1.0, 0.0));
    if (!gl_FrontFacing) normal = -normal;
#ifdef MUN_TERRAIN
    vec4 texel = UseRgss == 1 ? sampleRGSS(Sampler0, texCoord0, 1.0 / TextureSize)
        : sampleNearest(Sampler0, texCoord0, 1.0 / TextureSize);
#else
    vec4 texel = texture(Sampler0, texCoord0);
#endif
#ifdef ALPHA_CUTOUT
    if (texel.a < ALPHA_CUTOUT) discard;
#endif
#if defined(MUN_TERRAIN) && defined(CHECK_WATER_MASK)
    float waterMaskDepth = texelFetch(WaterMaskSampler, ivec2(gl_FragCoord.xy), 0).r;
    if (gl_FragCoord.z <= waterMaskDepth) discard;
#endif
    vec4 light = surfaceLight(worldPosition, normal, skyAccess);
    vec3 albedo = texel.rgb * vertexColor.rgb * ColorModulator.rgb;
    albedo = mix(overlayColor.rgb, albedo, overlayColor.a);
    float vertexAlpha = vertexColor.a;
#ifdef DISSOLVE
    if (vertexAlpha < texture(DissolveMaskSampler, texCoord0).a) discard;
    vertexAlpha = 1.0;
#endif
    float alpha = texel.a * vertexAlpha * ColorModulator.a;
#ifdef OIT_ADDITIVE
    alpha = min(0.99, alpha);
#endif
#ifdef GLINT
    vec4 glintColor = GlintAlpha * texture(GlintSampler, texCoordGlint);
    albedo += glintColor.rgb * glintColor.rgb;
    alpha = max(alpha, GlintAlpha);
#endif
    vec4 color = vec4(surfaceColor(albedo, blockLight, light.rgb, normal, skyAccess, light.a), alpha);
#ifdef MUN_TERRAIN
    color = mix(FogColor * vec4(1, 1, 1, color.a), color, chunkVisibility);
#endif
    color = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
#ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
#endif
    fragColor = color;
}
