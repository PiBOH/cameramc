#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <vista:crt_effects.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

/* per-draw parameters packed by VistaRenderTypes in the texture matrix.
   TextureMat[0] = (spriteW, spriteH, overlayIndex, noiseIntensity)
   TextureMat[1] = (fadeAnimation, triadsPerPixel.x, triadsPerPixel.y, smear)
   TextureMat[2] = (vignetteIntensity, enableEnergyNormalize, -, -)
   TextureMat[3] = (tintR, tintG, tintB, tintOn) */
#define SpriteDimensions  TextureMat[0].xy
#define OverlayIndex      int(TextureMat[0].z)
#define NoiseIntensity    TextureMat[0].w
#define FadeAnimation     TextureMat[1].x
#define TriadsPerPixel    TextureMat[1].yz
#define Smear             TextureMat[1].w
#define VignetteIntensity TextureMat[2].x
#define EnableEnergyNormalize TextureMat[2].y
// colour filter of the view finder behind this feed: (r, g, b, on)
#define TintColor         TextureMat[3].rgb
#define TintEnabled       TextureMat[3].a

// Base kernel radius used if the dynamic one computes smaller.
// (Dynamic radius grows with Smear; this is a floor.)
const int TriadKernelRadius = 1;// 0 => fastest/sharpest (no neighbors)

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
flat in vec2 atlasSizePx;
flat in vec2 spriteSizePx;

flat in float vOverlayFrameHeightUV;
flat in vec2  vOverlayFrameOffsetUV;
flat in int   vOverlayEnabled;

in vec2 texCoord0;

out vec4 fragColor;

/* ===================== Helpers ===================== */

float beamFalloff(float d) {
    float expLike = exp2(-d * d * 2.5 - 0.3);
    float softTail = 0.05 / (d * d * d * 0.45 + 0.055);
    return mix(expLike, softTail, 0.65) * 0.99;
}

float triadDistance(vec2 triadA, vec2 triadB) {
    vec2 delta = (triadA - triadB) * (vec2(1.25, 1.8) * 0.905 * Smear);
    float cheb = max(abs(delta.x), abs(delta.y));
    float eucl = length(delta * vec2(1.05, 1.0)) * 0.85;
    return mix(cheb, eucl, 0.3);
}

vec2 normalizedTriadPerPixel() {
    vec2 invFrame = 96.0 / spriteSizePx;
    return TriadsPerPixel * invFrame;
}

vec2 triadToUV(vec2 triadP, vec2 frameOriginUV, vec2 invTpp) {
    vec2 pix = triadP * invTpp;
    vec2 localUV = pix / spriteSizePx;
    return frameOriginUV + localUV * SpriteDimensions;
}

vec2 clampToSpriteTexelCenters(vec2 uv, vec2 frameOriginUV) {
    vec2 p = (uv - frameOriginUV) * atlasSizePx;
    vec2 lo = vec2(0.5);
    vec2 hi = max(spriteSizePx - vec2(0.5), lo);
    p = clamp(p, lo, hi);
    return frameOriginUV + p / atlasSizePx;
}

/* Fast x^1.18 approximation (max error < 0.012 in [0,1]) */
vec3 fastGamma(vec3 x) {
    return x * (1.0 + 0.18 * (1.0 - x));
}

/* ===================== Sampling ===================== */

vec3 sampleImage(
    vec2 uv,
    vec2 frameOriginUV,
    vec2 tpp
) {
    float colorAdd = 0.0;

    if (OverlayIndex == 1) {
        vec3 uvAndCol = vcr_pause(
            uv, frameOriginUV,
            SpriteDimensions,
            atlasSizePx,
            GameTime,
            tpp
        );
        uv = uvAndCol.xy;
        colorAdd = uvAndCol.z;
    }

    vec3 color = texture(Sampler0, uv).rgb;
    if (TintEnabled > 0.5) {
        //a coloured lens darkens the channels it does not let through, like the old grade pass
        color *= mix(vec3(1.0), TintColor, 0.7);
    }

    if (vOverlayEnabled == 1) {
        vec2 spriteUV = (uv - frameOriginUV) / SpriteDimensions;
        spriteUV.y = spriteUV.y * vOverlayFrameHeightUV + vOverlayFrameOffsetUV.y;

        vec4 overlayColor = texture(Sampler1, spriteUV);
        color += overlayColor.rgb * overlayColor.a;
    }

    return color + colorAdd;
}

float squareWave(float x, float period) {
    return 1.0 - 2.0 * step(period * 0.5, mod(x, period));
}


/* ===================== Phosphor ===================== */

vec3 accumulateTriadResponse(
    vec2 pixelPos,
    vec2 localUV,
    vec2 frameOriginUV
) {
    vec2 tpp = normalizedTriadPerPixel();
    vec2 invTpp = 1.0 / max(tpp, vec2(1e-6));

    vec2 triadPos = pixelPos * tpp - 0.25;

    vec2 dx = dFdx(triadPos);
    vec2 dy = dFdy(triadPos);
    float cpp = max(length(dx), length(dy));

    float invCpp = 0.5 / max(cpp, 1e-5);
    float t = min(invCpp, 1.0);
    float contrast = t * t;

    float amp = 0.03 * clamp(1.0 / max(tpp.x, 1e-6), 0.25, 1.0);

    float offset = 0.0;
    float fx = floor(triadPos.x);

    offset += squareWave(fx, 3.0) * amp;
    offset += squareWave(fx, 5.0) * amp * 0.6;
    offset += squareWave(fx, 7.0) * amp * 0.4;

    vec2 jittered = triadPos;
    jittered.y += offset;

    vec2 triadCell = floor(triadPos) + 0.5;

    const float lr = 0.25;
    const float up = 0.2;

    vec2 rBase = jittered + vec2(0.0, up);
    vec2 gBase = jittered + vec2(lr, 0.0);
    vec2 bBase = jittered + vec2(-lr, 0.0);

    vec3 sum = vec3(0.0);
    float wr = 0.0;
    float wg = 0.0;
    float wb = 0.0;

    int dynRadius = max(TriadKernelRadius, int(ceil(2.5 * Smear)));

    for (int dy_i = -dynRadius; dy_i <= dynRadius; ++dy_i) {
        for (int dx_i = -dynRadius; dx_i <= dynRadius; ++dx_i) {

            vec2 cellCenter = triadCell + vec2(dx_i, dy_i);

            float wR = beamFalloff(triadDistance(cellCenter, rBase));
            float wG = beamFalloff(triadDistance(cellCenter, gBase));
            float wB = beamFalloff(triadDistance(cellCenter, bBase));

            vec2 uvR = clampToSpriteTexelCenters(
                triadToUV(rBase, frameOriginUV, invTpp),
                frameOriginUV
            );
            vec2 uvG = clampToSpriteTexelCenters(
                triadToUV(gBase, frameOriginUV, invTpp),
                frameOriginUV
            );
            vec2 uvB = clampToSpriteTexelCenters(
                triadToUV(bBase, frameOriginUV, invTpp),
                frameOriginUV
            );

            vec3 sR = fastGamma(sampleImage(uvR, frameOriginUV, tpp)) * 1.08;
            vec3 sG = fastGamma(sampleImage(uvG, frameOriginUV, tpp)) * 1.08;
            vec3 sB = fastGamma(sampleImage(uvB, frameOriginUV, tpp)) * 1.08;

            sum.r += sR.r * wR; wr += wR;
            sum.g += sG.g * wG; wg += wG;
            sum.b += sB.b * wB; wb += wB;
        }
    }

    if (EnableEnergyNormalize > 0.5) {
        sum.r /= max(wr, 1e-6);
        sum.g /= max(wg, 1e-6);
        sum.b /= max(wb, 1e-6);
    }

    vec3 triadOut = clamp(sum, 0.0, 1.0);

    // Low-frequency fallback (no triad) using the sprite-local UV
    // compute frame-local UVs for fallback
    vec2 fallbackUV = frameOriginUV + localUV * SpriteDimensions;

    vec3 fallback = sampleImage(fallbackUV, frameOriginUV, tpp);

    return mix(fallback, triadOut, contrast);
}

/* ===================== Main ===================== */

void main() {
    // infer frame origin from texCoord0
    vec2 frameOriginUV = floor(texCoord0 / SpriteDimensions) * SpriteDimensions;;
    // frame-local UVs
    vec2 localUV = (texCoord0 - frameOriginUV) / SpriteDimensions;
    // frame-local pixel position for triad math
    vec2 pixelPos = localUV * spriteSizePx;

    vec3 triadRGB;

    if (NoiseIntensity >= 1.0) {
        triadRGB = vec3(0.0);
    } else {
        triadRGB = accumulateTriadResponse(
            pixelPos,
            localUV,
            frameOriginUV
        );
    }

    vec4 color = vec4(triadRGB, 1.0) * vertexColor;

    /* ---- Noise ---- */

    if (NoiseIntensity >= 0.0) {
        vec4 noise = crt_noise(texCoord0, GameTime);
        color.rgb =
        color.rgb * (1.0 - NoiseIntensity)
        + noise.rgb * NoiseIntensity;
    }

    /* ---- AC beat ---- */

    float acBeat = vhs_wave(localUV, frameOriginUV, SpriteDimensions, GameTime);

    color.rgb += (acBeat - 0.5) * (0.03 + (NoiseIntensity * 0.4));

    /* ---- Vignette ---- */

    float vFactor = crt_vignette(localUV);
    float vignette = mix(1.0, vFactor, clamp(VignetteIntensity, 0.0, 1.0));

    color.rgb *= vignette;

    /* ---- Fade animation ---- */

    if (FadeAnimation != 0.0) {
        color = crt_turn_on(
            color,
            pixelPos,
            spriteSizePx,
            FadeAnimation
        );
    }

    color *= lightMapColor;

    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}