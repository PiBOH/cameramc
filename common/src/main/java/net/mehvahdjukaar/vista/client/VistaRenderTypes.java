package net.mehvahdjukaar.vista.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorReflectionTexture;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.1 has no loose uniforms any more: a draw only gets the default uniform buffers, the textures and
 * the buffers a {@link RenderSetup} names. Per-draw values therefore travel in the texture matrix of
 * the setup, which is written to the {@code DynamicTransforms} UBO before every draw and which our
 * shaders read as {@code TextureMat} (they build their own UVs, so the matrix is free for this).
 * <p>
 * Layout used by the shaders, one vec4 per matrix column:
 * <ul>
      *     <li>camera view: (spriteW, spriteH, overlayIndex, noiseIntensity), (fadeAnimation, tpp.x, tpp.y, smear), (vignette, energyNormalize, -, -), (tintR, tintG, tintB, tintOn)</li>
 *     <li>mirror: (tilesX, tilesY, fade, distortion)</li>
 *     <li>noise: (noiseIntensity, vignette, -, -)</li>
 * </ul>
 */
public class VistaRenderTypes {

    private static final RenderPipeline CAMERA_VIEW_PIPELINE = RenderPipeline.builder()
            .withLocation(VistaMod.res("pipeline/camera_view"))
            .withVertexShader(VistaMod.res("core/camera_view"))
            .withFragmentShader(VistaMod.res("core/camera_view"))
            .withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                    .withUniform("Lighting", UniformType.UNIFORM_BUFFER)
                    .withUniform("Globals", UniformType.UNIFORM_BUFFER)
                    .build())
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();

    private static final RenderPipeline MIRROR_MATERIAL_PIPELINE = RenderPipeline.builder()
            .withLocation(VistaMod.res("pipeline/mirror_material"))
            .withVertexShader(VistaMod.res("core/mirror_material"))
            .withFragmentShader(VistaMod.res("core/mirror_material"))
            .withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                    .withUniform("Lighting", UniformType.UNIFORM_BUFFER)
                    .build())
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();

    private static final RenderPipeline NOISE_PIPELINE = RenderPipeline.builder()
            .withLocation(VistaMod.res("pipeline/noise"))
            .withVertexShader(VistaMod.res("core/static_noise"))
            .withFragmentShader(VistaMod.res("core/static_noise"))
            .withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                    .withUniform("Lighting", UniformType.UNIFORM_BUFFER)
                    .withUniform("Globals", UniformType.UNIFORM_BUFFER)
                    .build())
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();

    private static final RenderPipeline WAVE_GATE_PIPELINE = RenderPipeline.builder()
            .withLocation(VistaMod.res("pipeline/wave_gate"))
            .withVertexShader(VistaMod.res("core/wave_gate"))
            .withFragmentShader(VistaMod.res("core/wave_gate"))
            .withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .build())
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();

    private record CrtKey(Identifier texture, float frameW, float frameH, Vec2i scale,
                          IntAnimationState turnOnAnim, IntAnimationState staticAnim,
                          CrtOverlay overlay, int tint) {
    }

    private static final Map<CrtKey, RenderType> CRT_RENDER_TYPES = new ConcurrentHashMap<>();

    public static RenderType crtRenderType(
            Identifier id, Vec2i scale, float frameW, float frameH,
            IntAnimationState turnOnAnim, IntAnimationState staticAnim, CrtOverlay overlay,
            int tint) {
        CrtKey key = new CrtKey(id, frameW, frameH, scale, turnOnAnim, staticAnim, overlay, tint);
        return CRT_RENDER_TYPES.computeIfAbsent(key, VistaRenderTypes::createCrtRenderType);
    }

    private static RenderType createCrtRenderType(CrtKey key) {
        RenderSetup.RenderSetupBuilder setup = RenderSetup.builder(CAMERA_VIEW_PIPELINE)
                .withTexture("Sampler0", key.texture, () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        if (key.overlay != CrtOverlay.NONE) {
            // the animated overlay sheet, not the entity hurt overlay: Sampler1 is ours here
            setup.withTexture("Sampler1", key.overlay.texture,
                    () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        }
        return RenderType.create("vista_camera_view", setup
                //the quad writes an overlay byte, and 1.21's NEW_ENTITY had one: without it the
                //shader reads an attribute the format does not carry and the screen comes out black
                .useLightmap()
                .useOverlay()
                // wins over the coplanar block face without a manual forward nudge
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .setTextureTransform(cameraViewParams(key))
                .affectsCrumbling()
                .createRenderSetup());
    }

    private static TextureTransform cameraViewParams(CrtKey key) {
        return new TextureTransform("vista_camera_view_params", () -> {
            float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            float pixelDensity = ClientConfigs.PIXEL_DENSITY.get() / 12f;
            return params(
                    key.frameW, key.frameH, key.overlay.ordinal(), key.staticAnim.getValue(pt),
                    key.turnOnAnim.getValue(pt),
                    pixelDensity * key.scale.x(), pixelDensity * key.scale.y(), 1f, // Smear
                    ClientConfigs.VIGNETTE.get(),
                    0f, // EnableEnergyNormalize
                    0f, 0f, // TextureMat[2].zw stay unused, the tint owns the whole fourth column
                    // colour filter on the screen: the post chain ran on the feed target but never
                    // showed up, so the tint is applied where the frame is sampled instead
                    key.tint == 0 ? 1f : ((key.tint >> 16) & 0xFF) / 255f,
                    key.tint == 0 ? 1f : ((key.tint >> 8) & 0xFF) / 255f,
                    key.tint == 0 ? 1f : (key.tint & 0xFF) / 255f,
                    key.tint == 0 ? 0f : 1f
            );
        });
    }

    private record MirrorKey(Identifier reflectionTexture, int wTiles, int hTiles, boolean smooth) {
    }

    private static final Map<MirrorKey, RenderType> MIRROR_RENDER_TYPES = new ConcurrentHashMap<>();

    public static RenderType mirrorMaterial(Identifier reflectionTexture, int wTiles, int hTiles) {
        MirrorKey key = new MirrorKey(reflectionTexture, wTiles, hTiles, ClientConfigs.MIRROR_SMOOTH.get());
        return MIRROR_RENDER_TYPES.computeIfAbsent(key, VistaRenderTypes::createMirrorRenderType);
    }

    private static RenderType createMirrorRenderType(MirrorKey key) {
        return RenderType.create("vista_mirror_material", RenderSetup.builder(MIRROR_MATERIAL_PIPELINE)
                .withTexture("Sampler0", key.reflectionTexture,
                        () -> RenderSystem.getSamplerCache().getClampToEdge(key.smooth ? FilterMode.LINEAR : FilterMode.NEAREST))
                .withTexture("Sampler1", VistaModClient.MIRROR_UNDERLAY,
                        () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                .withTexture("Sampler3", VistaModClient.MIRROR_OVERLAY,
                        () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
                .useLightmap()
                .useOverlay()
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .setTextureTransform(mirrorParams(key))
                .affectsCrumbling()
                .createRenderSetup());
    }

    private static TextureTransform mirrorParams(MirrorKey key) {
        return new TextureTransform("vista_mirror_params", () -> {
            // default to fully faded so a missing texture never draws un-silvered
            float fade = 1f;
            var t = DynamicTextureRenderer.getTextureIfPresent(key.reflectionTexture);
            if (t instanceof MirrorReflectionTexture mrt) fade = mrt.getFadeProgress();
            float distortion = 0.17f;
            return params(key.wTiles, key.hTiles, fade, distortion);
        });
    }

    public static final RenderType NOISE = RenderType.create("vista_noise", RenderSetup.builder(NOISE_PIPELINE)
            .useLightmap()
            .useOverlay()
            .setTextureTransform(new TextureTransform("vista_noise_params",
                    () -> params(1f, ClientConfigs.VIGNETTE.get())))
            .affectsCrumbling()
            .createRenderSetup());

    public static final RenderType WAVE_PARTICLE = RenderType.create("vista_wave_gate",
            RenderSetup.builder(WAVE_GATE_PIPELINE)
                    .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                    .affectsCrumbling()
                    .createRenderSetup());

    public static Identifier getColoredShader(DyeColor c) {
        return VistaMod.res(c.getSerializedName() + "_tint");
    }

    /**
     * Packs up to 12 per-draw floats into the texture matrix, column by column: {@code TextureMat[0] = (v0, v1, v2, v3)}.
     */
    private static Matrix4f params(float... values) {
        float[] v = new float[]{0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f};
        System.arraycopy(values, 0, v, 0, Math.min(values.length, v.length));
        return new Matrix4f(
                v[0], v[1], v[2], v[3],
                v[4], v[5], v[6], v[7],
                v[8], v[9], v[10], v[11],
                v[12], v[13], v[14], v[15]);
    }
}