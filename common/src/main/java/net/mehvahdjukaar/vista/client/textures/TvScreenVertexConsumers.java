package net.mehvahdjukaar.vista.client.textures;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.CrtOverlay;
import net.mehvahdjukaar.vista.client.VistaRenderTypes;
import net.mehvahdjukaar.vista.client.renderer.VideoFrame;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.mehvahdjukaar.vista.common.cassette.CassetteTape;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Function;

public class TvScreenVertexConsumers {
    private static final Identifier DUMMY_TEXTURE = VistaMod.res("textures/cassette_tape/color_bars_static.png");

    private static final Map<Smile, Identifier> SMILES = Map.of(
            Smile.HAPPY, VistaModClient.SMILE_SCREEN,
            Smile.NEUTRAL, VistaModClient.NEUTRAL_SCREEN,
            Smile.SAD, VistaModClient.SAD_SCREEN
    );

    private enum Smile {
        HAPPY, NEUTRAL, SAD;

        public static Smile fromHealth(LivingEntity entity) {
            float health = entity.getHealth() / entity.getMaxHealth();
            if (health > 0.66f) {
                return HAPPY;
            } else if (health > 0.33f) {
                return NEUTRAL;
            } else {
                return SAD;
            }
        }
    }

    @Nullable
    public static VideoFrame getTapeFrame(@Nullable Holder<CassetteTape> tapeHolder, Vec2i scale,
                                          int tickCount, CrtOverlay overlay, IntAnimationState switchAnim) {
        if (tapeHolder == null) return null;
        Identifier tapeTexture = tapeHolder.value().assetId();
        return createAnimatedStripFrame(tapeTexture, scale, tickCount, overlay, switchAnim);
    }

    @Nullable
    public static VideoFrame getNoiseFrame(Vec2i scale, IntAnimationState switchAnim) {
        return createFrame(DUMMY_TEXTURE, scale, 1, 1,
                CrtOverlay.NONE, switchAnim, IntAnimationState.MAX_ANIM, 0, VideoFrame::of);
    }

    @Nullable
    public static VideoFrame getDownloadingFrame(Vec2i scale, int progressPercent, IntAnimationState switchAnim) {
        return createProgressStripFrame(VistaModClient.DOWNLOADING_SCREEN, scale, progressPercent, CrtOverlay.NONE, switchAnim);
    }

    @Nullable
    public static VideoFrame getWaitingFrame(Vec2i scale, int tickCount, IntAnimationState switchAnim) {
        return createAnimatedStripFrame(VistaModClient.BLACK_LOADING_SCREEN, scale, tickCount, CrtOverlay.NONE, switchAnim);
    }

    // same loading dots as getWaitingFrame but orange, for a transient failure being retried
    @Nullable
    public static VideoFrame getRetryingFrame(Vec2i scale, int tickCount, IntAnimationState switchAnim) {
        return createAnimatedStripFrame(VistaModClient.RETRYING_SCREEN, scale, tickCount, CrtOverlay.NONE, switchAnim);
    }

    // full screen error card: black screen with just the symbol
    @Nullable
    public static VideoFrame getErrorFrame(Vec2i scale, Identifier screen, IntAnimationState switchAnim) {
        return createStaticStripFrame(screen, scale, 0, CrtOverlay.NONE, switchAnim);
    }

    @Nullable
    public static VideoFrame getAudioOnlyFrame(Vec2i scale, int tickCount,
                                               CrtOverlay overlay, IntAnimationState switchAnim) {
        return createAnimatedStripFrame(VistaModClient.AUDIO_ONLY_SCREEN, scale, tickCount, overlay, switchAnim);
    }

    @Nullable
    public static VideoFrame getNoEnergyFrame(Vec2i scale, IntAnimationState switchAnim) {
        return createStaticStripFrame(VistaModClient.NO_ENERGY_SCREEN, scale, 0, CrtOverlay.NONE, switchAnim);
    }

    @Nullable
    public static VideoFrame getBarsFrame(Vec2i scale, IntAnimationState switchAnim) {
        return createStaticStripFrame(VistaModClient.BARS_SCREEN, scale, 0, CrtOverlay.NONE, switchAnim);
    }

    @Nullable
    public static VideoFrame getChannelFrame(Identifier assetId, Vec2i scale, int tickCount) {
        return createAnimatedStripFrame(assetId, scale, tickCount, CrtOverlay.NONE, IntAnimationState.NO_ANIM);
    }

    @Nullable
    public static VideoFrame getSmileTapeFrame(@Nullable LivingEntity player) {
        Smile smile = player == null ? Smile.HAPPY : Smile.fromHealth(player);
        Identifier id = SMILES.get(smile);
        Vec2i scale = new Vec2i(12, 12); //always on a 1x1 tv
        int tickCount = player == null ? 0 : player.tickCount;
        return createStaticStripFrame(id, scale, tickCount, CrtOverlay.NONE, IntAnimationState.NO_ANIM);
    }

    @Nullable
    private static VideoFrame createAnimatedStripFrame(Identifier id,
                                                       Vec2i scale, int tickCount,
                                                       CrtOverlay overlay,
                                                       IntAnimationState switchAnim) {
        return createStripFrame(id, scale, tickCount, overlay, switchAnim, false);
    }

    @Nullable
    private static VideoFrame createStaticStripFrame(Identifier id,
                                                      Vec2i scale, int tickCount,
                                                      CrtOverlay overlay,
                                                      IntAnimationState switchAnim) {
        return createStripFrame(id, scale, tickCount, overlay, switchAnim, false);
    }

    @Nullable
    private static VideoFrame createProgressStripFrame(Identifier id,
                                                       Vec2i scale, int progressPercent,
                                                       CrtOverlay overlay,
                                                       IntAnimationState switchAnim) {
        return createStripFrame(id, scale, progressPercent, overlay, switchAnim, true);
    }

    @Nullable
    private static VideoFrame createStripFrame(Identifier id,
                                               Vec2i scale, int value,
                                               CrtOverlay overlay,
                                               IntAnimationState switchAnim,
                                               boolean directFrameIndex) {
        AnimatedStripTexture animatedStrip = CassetteTexturesManager.INSTANCE.getAnimatedTexture(id);
        if (animatedStrip == null) {
            return getNoiseFrame(scale, switchAnim); //missing
        }

        Identifier textureId = animatedStrip.getTextureLocation();
        AnimationStripData stripData = animatedStrip.getStripData();
        int frameIndex = directFrameIndex ? progressToFrameIndex(stripData, value) : value;

        return createFrame(textureId, scale, stripData.frameRelativeW(), stripData.frameRelativeH(),
                overlay, switchAnim, IntAnimationState.NO_ANIM, 0,
                rt -> VideoFrame.of(rt, buffer ->
                        new AnimatedStripVertexConsumer(frameIndex, stripData, buffer, directFrameIndex)));
    }

    private static int progressToFrameIndex(AnimationStripData stripData, int progressPercent) {
        int clamped = Mth.clamp(progressPercent, 0, 100);
        int maxFrameIndex = Math.max(0, stripData.frameCount() - 1);
        return Mth.clamp(Math.round(clamped * maxFrameIndex / 100.0f), 0, maxFrameIndex);
    }

    @Nullable
    public static VideoFrame getSingleTextureFrame(Identifier textureId,
                                                    CrtOverlay overlay,
                                                    Vec2i scale,
                                                    IntAnimationState switchAnim,
                                                    IntAnimationState noiseAnim) {
        return createFrame(textureId, scale, 1, 1,
                overlay, switchAnim, noiseAnim, 0, VideoFrame::of);
    }

    /**
     * A live feed is drawn into a render target instead of being loaded from a file, and a render
     * target is sampled bottom up: the quad has to flip V itself, or the picture hangs upside down.
     * Sprite sheets (a cassette, a picture, a web image) are loaded top down and must not flip.
     */
    @Nullable
    public static VideoFrame getRenderTargetFrame(Identifier textureId,
                                                  CrtOverlay overlay,
                                                  Vec2i scale,
                                                  IntAnimationState switchAnim,
                                                  IntAnimationState noiseAnim,
                                                  int tint) {
        return createFrame(textureId, scale, 1, 1,
                overlay, switchAnim, noiseAnim, tint,
                rt -> VideoFrame.of(rt, FlipVerticalVertexConsumer::new));
    }

    private static final class FlipVerticalVertexConsumer implements VertexConsumer {

        private final VertexConsumer delegate;

        private FlipVerticalVertexConsumer(VertexConsumer delegate) {
            this.delegate = delegate;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, 1 - v);
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.delegate.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            this.delegate.setColor(color);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            this.delegate.setLineWidth(width);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            this.delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v,
                              int packedOverlay, int packedLight,
                              float normalX, float normalY, float normalZ) {
            this.delegate.addVertex(x, y, z, color, u, 1 - v,
                    packedOverlay, packedLight, normalX, normalY, normalZ);
        }
    }

    @Nullable
    public static VideoFrame createFrame(Identifier texture,
                                         Vec2i scale, float frameW, float frameH,
                                         CrtOverlay overlay,
                                         IntAnimationState switchAnim,
                                         IntAnimationState noiseAnim,
                                         int tint,
                                         Function<RenderType, VideoFrame> func) {
        boolean hasSfx = hasSfx();
        if (!hasSfx && switchAnim.isDecreasing()) return null;

        RenderType rt = hasSfx ?
                VistaRenderTypes.crtRenderType(texture, scale,
                        frameW, frameH,
                        switchAnim, noiseAnim, overlay, tint) :
                RenderTypes.entitySolid(texture); //for normal
        return func.apply(rt);
    }


    public static boolean hasSfx() {
        return !VistaLevelRenderer.isRenderingLiveFeed() &&
                Minecraft.getInstance().options.graphicsPreset().get() != GraphicsPreset.FAST
                && ClientConfigs.SCREEN_EFFECTS.get();
    }
}
