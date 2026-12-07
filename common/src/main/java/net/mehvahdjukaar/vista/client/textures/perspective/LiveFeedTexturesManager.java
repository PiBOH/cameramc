package net.mehvahdjukaar.vista.client.textures.perspective;

import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.client.AdaptiveUpdateScheduler;
import net.mehvahdjukaar.vista.client.renderer.ScreenDebugText;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.VisibleForDebug;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Supplier;

public class LiveFeedTexturesManager {

    @Nullable
    private static AdaptiveUpdateScheduler<Identifier> scheduler;

    @VisibleForDebug
    public static final Supplier<AdaptiveUpdateScheduler<Identifier>> SCHEDULER = () -> {
        if (scheduler == null) {
            scheduler = AdaptiveUpdateScheduler.builder()
                    .maxUpdatesPerSecond(ClientConfigs.MAX_UPDATE_FPS.get())
                    .minUpdatesPerSecond(ClientConfigs.MIN_UPDATE_FPS.get())
                    .budgetMsPerFrame(ClientConfigs.THROTTLING_UPDATE_MS.get()) //10% of a frame which at 60fps = 16.6ms is ~1.66ms which should lower fps from 60 to 54. in other words at most a 6fps drop
                    .evictUnseenAfterSeconds(5)
                    .slowDownBelowFps(60) //if we go under 60 fps, be more aggressive
                    .build();
        }
        return scheduler;
    };

    public static void resetScheduler() {
        scheduler = null;
    }

    public static class Handle {

        private final Identifier textureId;
        private final UUID uuid;
        private final Vec2i screenSize;

        public Handle(UUID uuid, Vec2i screenSize) {
            this.textureId = VistaMod.res("live_feed_" + uuid + "_" + screenSize.x() + "x" + screenSize.y());
            this.uuid = uuid;
            this.screenSize = screenSize;
        }

        @Nullable
        public LiveFeedTexture getTexture(@Nullable Identifier postShader, boolean requiresUpdate, boolean showsTime) {

            float boost = ClientConfigs.LIVE_FEED_RESOLUTION_SCALE.get() * screenBoost(screenSize);
            LiveFeedTexture texture = DynamicTextureRenderer.requestTexture(textureId, () ->
                    new LiveFeedTexture(textureId,
                            Math.round(screenSize.x() * boost),
                            Math.round(screenSize.y() * boost),
                            uuid));


            if (texture == null) {
                SCHEDULER.get().forceUpdateNextFrame(textureId);
                return null;
            }

            texture.markReferenced(requiresUpdate);

            if (texture.setPostChain(postShader)) {
                requiresUpdate = true;
            }
            if (requiresUpdate && !canUpdateFromCurrentPass(uuid)) {
                requiresUpdate = false;
            }
            texture.setShowsTime(showsTime);
            if (requiresUpdate) {
                texture.setUpdateNextTick(true);
            }
            return texture;
        }
    }

    /**
     * A feed renders the world, so a 1x1 screen samples 96 texels across ~12 pixels and looks blocky
     * next to cassette art, which is authored at the shared size. Small screens get a sharper
     * picture; walls of 4 blocks or more keep the shared scale, where the extra samples would only
     * cost fill rate.
     */
    public static float screenBoost(Vec2i screenSize) {
        int blocks = Math.max(1, (Math.max(screenSize.x(), screenSize.y())
                + (16 - TVBlockEntity.MIN_SCREEN_PIXEL_SIZE)) / 16);
        return switch (blocks) {
            case 1 -> 1.7f;
            case 2 -> 1.5f;
            case 3 -> 1.3f;
            default -> 1f;
        };
    }

    private static boolean canUpdateFromCurrentPass(UUID uuid) {
        if (VistaLevelRenderer.isRenderingLiveFeed()) {
            if (VistaLevelRenderer.isFeedOnRenderStack(uuid)) {
                return false;
            }
            if (ClientConfigs.MIRROR_RECURSION_MODE.get() == ClientConfigs.MirrorRecursionMode.OFF) {
                return false;
            }
            return VistaLevelRenderer.getCurrentDepth() <= ClientConfigs.MIRROR_MAX_RECURSION_DEPTH.get();
        } else {
            return true;
        }
    }

    public static Handle createHandle(UUID uuid, Vec2i screenSize) {
        return new Handle(uuid, screenSize);
    }

    @SuppressWarnings("ConstantConditions")
    public static void clear() {
        ScreenDebugText.clear();
        //TODO: change just invalidate our own
        DynamicTextureRenderer.clearCache();
    }

    public static void onRenderTickEnd() {
        SCHEDULER.get().onEndOfFrame();
    }
}
