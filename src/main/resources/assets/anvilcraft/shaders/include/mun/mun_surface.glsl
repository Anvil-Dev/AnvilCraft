// Solar declarations are shared with the shadow caster vertex shader.
#include <anvilcraft:mun/mun_solar.glsl>
#ifdef MUN_SHADOWS
uniform sampler2D ShadowAtlas;
uniform usampler2D TranslucentShadowAtlas;
layout(std140) uniform MunShadows {
    mat4 ShadowMatrix0;
    mat4 ShadowMatrix1;
    mat4 ShadowMatrix2;
    vec4 ShadowInfo0;
    vec4 ShadowInfo1;
    vec4 ShadowInfo2;
    ivec4 ShadowRect0;
    ivec4 ShadowRect1;
    ivec4 ShadowRect2;
    vec4 ShadowAnchorAndCount;
    vec4 ShadowSolarReferenceAndTranslucent;
    vec4 ShadowSolarOriginData;
    vec4 ShadowSolarHorizons[8];
};
#define ShadowAnchor ShadowAnchorAndCount.xyz
#define ShadowCount int(ShadowAnchorAndCount.w)
#define ShadowSolarReference ShadowSolarReferenceAndTranslucent.xyz
#define TranslucentShadows int(ShadowSolarReferenceAndTranslucent.w)
#define ShadowSolarOrigin ShadowSolarOriginData.xyz
#define ShadowSolarHorizon0 ShadowSolarHorizons[0].xy
#define ShadowSolarHorizon1 ShadowSolarHorizons[1].xy
#define ShadowSolarHorizon2 ShadowSolarHorizons[2].xy
#define ShadowSolarHorizon3 ShadowSolarHorizons[3].xy
#define ShadowSolarHorizon4 ShadowSolarHorizons[4].xy
#define ShadowSolarHorizon5 ShadowSolarHorizons[5].xy
#define ShadowSolarHorizon6 ShadowSolarHorizons[6].xy
#define ShadowSolarHorizon7 ShadowSolarHorizons[7].xy
const float SHADOW_BORDER = 0.002;

vec3 shadowSolarDirection(vec3 position) {
    vec2 horizon[8] = vec2[8](ShadowSolarHorizon0, ShadowSolarHorizon1, ShadowSolarHorizon2, ShadowSolarHorizon3,
        ShadowSolarHorizon4, ShadowSolarHorizon5, ShadowSolarHorizon6, ShadowSolarHorizon7);
    vec3 sun;
    vec3 latitude;
    solarFrame(position, ShadowSolarReference, ShadowSolarOrigin, horizon, sun, latitude);
    return sun;
}

vec3 shadowSolarProject(vec3 position, vec3 sun) {
    return position - vec3(sun.x, 0.0, sun.z) * ((position.y + ShadowSolarOrigin.y) / max(sun.y, 0.025));
}

float cascadeWeight(mat4 matrix, vec4 info, vec3 projected, float distance, float fadeStart) {
    vec3 point = (matrix * vec4(projected, 1.0)).xyz * 0.5 + 0.5;
    if (any(lessThanEqual(point, vec3(SHADOW_BORDER))) || any(greaterThanEqual(point, vec3(1.0 - SHADOW_BORDER)))) return 0.0;
    float edge = max(abs(point.x * 2.0 - 1.0), abs(point.y * 2.0 - 1.0)) / (1.0 - 2.0 * SHADOW_BORDER);
    return 1.0 - max(smoothstep(fadeStart, 1.0, edge), smoothstep(info.x * fadeStart, info.x, distance));
}

float cascadeVisibility(mat4 matrix, ivec4 rect, vec3 projected, vec3 along, vec3 across) {
    vec3 point = (matrix * vec4(projected, 1.0)).xyz * 0.5 + 0.5;
    vec3 first = (matrix * vec4(along, 0.0)).xyz * 0.5;
    vec3 second = (matrix * vec4(across, 0.0)).xyz * 0.5;
    float determinant = first.x * second.y - first.y * second.x;
    vec2 gradient = abs(determinant) > 1e-14
        ? vec2(first.z * second.y - first.y * second.z, first.x * second.z - first.z * second.x) / determinant
        : vec2(0.0);
    ivec2 size = rect.zw;
    vec2 location = point.xy * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(location));
    vec2 fraction = fract(location);
    float result = 0.0;
    for (int sampleIndex = 0; sampleIndex < 4; sampleIndex++) {
        ivec2 offset = ivec2(sampleIndex % 2, sampleIndex / 2);
        ivec2 pixel = clamp(base + offset, ivec2(0), size - 1);
        vec2 center = (vec2(pixel) + 0.5) / vec2(size);
        float receiverDepth = point.z + dot(gradient, center - point.xy) - 0.000004;
        float depth = texelFetch(ShadowAtlas, rect.xy + pixel, 0).r;
        float visible = step(receiverDepth, depth);
        vec2 weight = mix(1.0 - fraction, fraction, vec2(offset));
        result += visible * weight.x * weight.y;
    }
    return result;
}

vec3 shadowReceiver(vec3 position, vec3 normal, out vec3 along, out vec3 across) {
    vec3 axis = abs(normal);
    int perpendicular = axis.x > axis.y && axis.x > axis.z ? 0 : (axis.y >= axis.z ? 1 : 2);
    // The floating render origin is a whole block, so this grid stays fixed in world space.
    vec3 receiver = (floor(position * 16.0) + 0.5) / 16.0;
    receiver[perpendicular] += dot(position - receiver, normal) / normal[perpendicular];
    along = vec3(0.0);
    across = vec3(0.0);
    along[(perpendicular + 1) % 3] = 0.03125;
    across[(perpendicular + 2) % 3] = 0.03125;
    along[perpendicular] = -dot(along, normal) / normal[perpendicular];
    across[perpendicular] = -dot(across, normal) / normal[perpendicular];
    return receiver;
}

float worldShadowVisibility(vec3 position, vec3 normal, float skyAccess) {
    float fallback = skyAccess > 0.0 ? 1.0 : 0.0;
    if (ShadowCount == 0) return fallback;
    vec3 along;
    vec3 across;
    vec3 receiver = shadowReceiver(position, normal, along, across);
    float distance = length(receiver - ShadowAnchor);
    float groundDistance = length(receiver.xz - ShadowAnchor.xz);
    float radius = ShadowCount > 2 ? ShadowInfo2.x : (ShadowCount > 1 ? ShadowInfo1.x : ShadowInfo0.x);
    if ((ShadowCount > 2 ? groundDistance : distance) >= radius) return fallback;
    vec3 biased = receiver + normal * 0.004;
    vec3 sun = shadowSolarDirection(biased);
    vec2 slope = sun.xz / max(sun.y, 0.025);
    vec3 projected = shadowSolarProject(biased, sun);
    along.xz -= slope * along.y;
    across.xz -= slope * across.y;
    float visibility = 0.0;
    float remaining = 1.0;
    if (distance < ShadowInfo0.x) {
        float weight = cascadeWeight(ShadowMatrix0, ShadowInfo0, projected, distance, 0.8);
        if (weight > 0.0) {
            visibility += weight * cascadeVisibility(ShadowMatrix0, ShadowRect0, projected, along, across);
        }
        remaining -= weight;
        if (remaining <= 0.0) return step(0.5, visibility);
    }
    if (ShadowCount >= 2 && distance < ShadowInfo1.x) {
        float weight = remaining * cascadeWeight(ShadowMatrix1, ShadowInfo1, projected, distance, 0.85);
        if (weight > 0.0) {
            visibility += weight * cascadeVisibility(ShadowMatrix1, ShadowRect1, projected, along, across);
        }
        remaining -= weight;
        if (remaining <= 0.0) return step(0.5, visibility);
    }
    if (ShadowCount > 2 && groundDistance < ShadowInfo2.x) {
        float weight = remaining * cascadeWeight(ShadowMatrix2, ShadowInfo2, projected, groundDistance, 0.95);
        if (weight > 0.0) {
            visibility += weight * cascadeVisibility(ShadowMatrix2, ShadowRect2, projected, along, across);
        }
        remaining -= weight;
    }
    if (remaining >= 1.0) return fallback;
    return step(0.5, visibility + remaining * fallback);
}

vec3 translucentVisibility(mat4 matrix, ivec4 rect, vec3 projected, vec3 along, vec3 across) {
    vec3 point = (matrix * vec4(projected, 1.0)).xyz * 0.5 + 0.5;
    vec3 first = (matrix * vec4(along, 0.0)).xyz * 0.5;
    vec3 second = (matrix * vec4(across, 0.0)).xyz * 0.5;
    float determinant = first.x * second.y - first.y * second.x;
    vec2 gradient = abs(determinant) > 1e-14
        ? vec2(first.z * second.y - first.y * second.z, first.x * second.z - first.z * second.x) / determinant
        : vec2(0.0);
    ivec2 size = rect.zw;
    vec2 location = point.xy * vec2(size) - 0.5;
    ivec2 base = ivec2(floor(location));
    vec2 fraction = fract(location);
    vec3 result = vec3(0.0);
    for (int sampleIndex = 0; sampleIndex < 4; sampleIndex++) {
        ivec2 offset = ivec2(sampleIndex % 2, sampleIndex / 2);
        ivec2 pixel = clamp(base + offset, ivec2(0), size - 1);
        vec2 center = (vec2(pixel) + 0.5) / vec2(size);
        float receiverDepth = point.z + dot(gradient, center - point.xy) - 0.000004;
        uvec2 data = texelFetch(TranslucentShadowAtlas, rect.xy + pixel, 0).rg;
        vec3 transmission = vec3(data.x & 255u, (data.x >> 8u) & 255u, (data.x >> 16u) & 255u) / 255.0;
        vec2 weight = mix(1.0 - fraction, fraction, vec2(offset));
        result += (receiverDepth <= float(data.y) / 16777215.0 ? vec3(1.0) : transmission) * weight.x * weight.y;
    }
    return result;
}

vec3 worldShadowTransmission(vec3 position, vec3 normal) {
    if (TranslucentShadows == 0 || ShadowCount == 0) return vec3(1.0);
    vec3 along;
    vec3 across;
    vec3 receiver = shadowReceiver(position, normal, along, across);
    float distance = length(receiver - ShadowAnchor);
    float groundDistance = length(receiver.xz - ShadowAnchor.xz);
    float radius = ShadowCount > 2 ? ShadowInfo2.x : ShadowInfo1.x;
    if ((ShadowCount > 2 ? groundDistance : distance) >= radius) return vec3(1.0);
    vec3 biased = receiver + normal * 0.004;
    vec3 sun = shadowSolarDirection(biased);
    vec2 slope = sun.xz / max(sun.y, 0.025);
    vec3 projected = shadowSolarProject(biased, sun);
    along.xz -= slope * along.y;
    across.xz -= slope * across.y;
    float weight = distance < ShadowInfo0.x ? cascadeWeight(ShadowMatrix0, ShadowInfo0, projected, distance, 0.8) : 0.0;
    vec3 transmission = vec3(0.0);
    if (weight > 0.0) transmission += weight * translucentVisibility(ShadowMatrix0, ShadowRect0, projected, along, across);
    float remaining = 1.0 - weight;
    if (remaining > 0.0 && distance < ShadowInfo1.x) {
        weight = remaining * cascadeWeight(ShadowMatrix1, ShadowInfo1, projected, distance, 0.85);
        if (weight > 0.0) transmission += weight * translucentVisibility(ShadowMatrix1, ShadowRect1, projected, along, across);
        remaining -= weight;
    }
    if (remaining > 0.0 && ShadowCount > 2) {
        weight = remaining * cascadeWeight(ShadowMatrix2, ShadowInfo2, projected, groundDistance, 0.95);
        if (weight > 0.0) transmission += weight * translucentVisibility(ShadowMatrix2, ShadowRect2, projected, along, across);
        remaining -= weight;
    }
    return transmission + vec3(remaining);
}

#endif

vec4 surfaceLight(vec3 position, vec3 normal, float skyAccess) {
    vec3 sun;
    vec3 latitude;
    solarFrame(position, sun, latitude);
    float daylight = solarDaylight(sun, latitude);
    float direct = max(dot(normal, sun), 0.0) * daylight;
    #ifdef MUN_SHADOWS
    if (direct > 0.001 && ShadowCount > 0) {
        direct *= worldShadowVisibility(position, normal, skyAccess);
    }
    #endif
    vec3 sunlight = vec3(direct);
    #ifdef MUN_SHADOWS
    if (direct > 0.001) sunlight *= worldShadowTransmission(position, normal);
    #endif
    return vec4(sunlight, daylight);
}

vec3 surfaceColor(vec3 albedo, vec3 blockLight, vec3 direct, vec3 normal, float skyAccess, float daylight) {
    vec3 base = max(blockLight, vec3(AmbientFloor) * smoothstep(0.2, 1.0, skyAccess) * daylight);
    float ambient = mix(0.84, 1.0, max(normal.y, 0.0));
    vec3 indirect = mix(base * ambient, base, smoothstep(vec3(0.65), vec3(1.0), base));
    return pow(clamp(albedo * min(indirect + direct, vec3(1.0)), 0.0, 1.0), vec3(0.82));
}
