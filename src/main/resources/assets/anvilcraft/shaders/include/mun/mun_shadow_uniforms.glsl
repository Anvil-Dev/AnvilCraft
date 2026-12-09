layout(std140) uniform MunShadowGlobal {
    vec4 SolarReferenceData;
    vec4 ShadowScaleData;
    vec4 SolarHorizons[8];
};
layout(push_constant) uniform MunShadowChunk {
    vec4 SolarOriginData;
    vec4 ChunkOffsetData;
};
#define SolarReference SolarReferenceData.xyz
#define ShadowScale ShadowScaleData.xyz
#define SolarOrigin SolarOriginData.xyz
#define ChunkOffset ChunkOffsetData.xyz
#define SolarHorizon0 SolarHorizons[0].xy
#define SolarHorizon1 SolarHorizons[1].xy
#define SolarHorizon2 SolarHorizons[2].xy
#define SolarHorizon3 SolarHorizons[3].xy
#define SolarHorizon4 SolarHorizons[4].xy
#define SolarHorizon5 SolarHorizons[5].xy
#define SolarHorizon6 SolarHorizons[6].xy
#define SolarHorizon7 SolarHorizons[7].xy
