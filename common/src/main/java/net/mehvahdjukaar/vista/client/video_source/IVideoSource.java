package net.mehvahdjukaar.vista.client.video_source;

import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.renderer.VideoFrame;
import net.mehvahdjukaar.vista.client.textures.ScreenFit;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.mehvahdjukaar.vista.common.cassette.CassetteItem;
import net.mehvahdjukaar.vista.common.picture_tape.PictureTapeItem;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public interface IVideoSource {

    IVideoSource EMPTY = new Empty();
    IVideoSource NO_ENERGY = new NoEnergy();
    IVideoSource NO_SIGNAL = new NoSignal();

    /**
     * The frame to draw on the screen, already carrying the render type the 26.1 submit pipeline
     * needs. Null means nothing is drawn this frame (fully faded out, or no texture at all).
     */
    @Nullable
    VideoFrame getVideoFrame(
            TVBlockEntity tv, float partialTick,
            boolean shouldUpdate, Vec2i screenSize, Vec2i pixelEffectRes,
            int videoAnimationTick, boolean paused,
            IntAnimationState switchAnim, IntAnimationState staticAnim, boolean showsTime);

    default void updateAudio(TVBlockEntity tv, boolean playing) {
    }

    default boolean isPlayingMusic(TVBlockEntity tv) {
        return false;
    }

    static void notifyNearbyDancers(TVBlockEntity tv, boolean playing) {
        Level level = tv.getLevel();
        AABB hearingArea = tv.getScreenBlocksBox().inflate(3);
        //players are included so their shoulder birds react too
        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, hearingArea)) {
            mob.setRecordPlayingNearby(tv.getNearestScreenTile(mob.position()), playing);
        }
    }

    default ScreenFit getScreenFit() {
        return ScreenFit.FILL;
    }

    static IVideoSource create(ItemStack stack) {
        //we could have also implemented in the item but its better separation like this
        if (stack.getItem() instanceof CassetteItem) {
            var tape = stack.get(VistaMod.CASSETTE_TAPE_COMPONENT.get());
            if (tape != null) return new CassetteTapeVideoSource(tape);
        } else if (stack.getItem() instanceof PictureTapeItem) {
            return new PictureTapeVideoSource(stack);
        } else if (stack.has(VistaMod.LINKED_FEED_COMPONENT.get())) {
            return new BroadcastVideoSource(stack.get(VistaMod.LINKED_FEED_COMPONENT.get()));
        }
        return stack.isEmpty() ? EMPTY : NO_SIGNAL;
    }

    class Empty implements IVideoSource {

        @Override
        public @Nullable VideoFrame getVideoFrame(
                TVBlockEntity tv, float partialTick,
                boolean shouldUpdate, Vec2i screenSize, Vec2i pixelEffectRes,
                int videoAnimationTick, boolean paused,
                IntAnimationState switchAnim, IntAnimationState staticAnim, boolean showsTime) {

            if (VistaModClient.isFFmpegDownloading()) {
                int progress = VistaModClient.getFFmpegDownloadProgress();
                if (progress >= 0) {
                    return TvScreenVertexConsumers.getDownloadingFrame(pixelEffectRes, progress, switchAnim);
                }
            }
            return TvScreenVertexConsumers.getBarsFrame(pixelEffectRes, switchAnim);
        }
    }

    class NoEnergy implements IVideoSource {

        @Override
        public @Nullable VideoFrame getVideoFrame(
                TVBlockEntity tv, float partialTick,
                boolean shouldUpdate, Vec2i screenSize, Vec2i pixelEffectRes,
                int videoAnimationTick, boolean paused,
                IntAnimationState switchAnim, IntAnimationState staticAnim, boolean showsTime) {

            return TvScreenVertexConsumers.getNoEnergyFrame(pixelEffectRes, switchAnim);
        }
    }

    class NoSignal implements IVideoSource {
        @Override
        public @Nullable VideoFrame getVideoFrame(
                TVBlockEntity tv, float partialTick,
                boolean shouldUpdate, Vec2i screenSize, Vec2i pixelEffectRes,
                int videoAnimationTick, boolean paused,
                IntAnimationState switchAnim, IntAnimationState staticAnim, boolean showsTime) {

            return TvScreenVertexConsumers.getNoiseFrame(pixelEffectRes, switchAnim);
        }
    }
}
