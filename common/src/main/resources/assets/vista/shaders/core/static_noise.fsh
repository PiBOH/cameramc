#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <vista:crt_effects.glsl>

/* per-draw parameters packed by VistaRenderTypes in the texture matrix */
#define NoiseIntensity    TextureMat[0].x
#define VignetteIntensity TextureMat[0].y

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;


void main() {
    vec4 noise = crt_noise(texCoord0, GameTime);
    vec4 tint = vertexColor * ColorModulator * lightMapColor;
    vec4 shaded = NoiseIntensity * noise * tint;

    float vignette = mix(1.0, crt_vignette(texCoord0), clamp(VignetteIntensity, 0.0, 1.0));
    shaded.rgb *= vignette;

    fragColor = apply_fog(shaded, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
