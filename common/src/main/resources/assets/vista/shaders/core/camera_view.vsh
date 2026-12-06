#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;

out vec2 texCoord0;

flat out vec2 spriteSizePx;
flat out vec2 atlasSizePx;

flat out float vOverlayFrameHeightUV;
flat out vec2 vOverlayFrameOffsetUV;
flat out int vOverlayEnabled;

void main() {

    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);

    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);

    // TextureMat carries the per-draw parameters, see VistaRenderTypes
    atlasSizePx = vec2(textureSize(Sampler0, 0));
    spriteSizePx = TextureMat[0].xy * atlasSizePx;

    lightMapColor = sample_lightmap(Sampler2, UV2);

    texCoord0 = UV0;

    /* ===== OVERLAY ===== */

    int overlayIndex = int(TextureMat[0].z);
    vOverlayEnabled = overlayIndex > 0 ? 1 : 0;

    if (vOverlayEnabled == 1) {

        ivec2 texSize = textureSize(Sampler1, 0);
        int frameCount = texSize.y / texSize.x;

        vOverlayFrameHeightUV = 1.0 / float(frameCount);

        int millis = int(GameTime * 24000.0 * 0.05 * 1000.0);
        int frameIndex = int(millis * 0.01) % frameCount;

        vOverlayFrameOffsetUV = vec2(0.0, float(frameIndex) * vOverlayFrameHeightUV);
    } else {
        vOverlayFrameHeightUV = 0.0;
        vOverlayFrameOffsetUV = vec2(0.0);
    }
}
