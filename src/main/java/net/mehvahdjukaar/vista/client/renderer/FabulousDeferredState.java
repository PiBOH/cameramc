package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.resources.Identifier;

/**
 * The deferred-rendering targets of the level renderer, taken out of the way while a feed
 * is drawn into its own texture.
 * <p>
 * 1.21.11 keeps these handles on a {@link LevelTargetBundle} that the frame graph fills in
 * for the frame, instead of on individual fields of {@code LevelRenderer}; the transparency
 * post chain is no longer a field either, it is a pass of the level frame graph. Capturing
 * the handles and clearing the bundle makes the frame graph fall back to drawing straight
 * into the main target, and restoring them puts the deferred passes back for the real frame.
 */
public record FabulousDeferredState(
        ResourceHandle<RenderTarget> main,
        ResourceHandle<RenderTarget> translucent,
        ResourceHandle<RenderTarget> itemEntity,
        ResourceHandle<RenderTarget> particles,
        ResourceHandle<RenderTarget> weather,
        ResourceHandle<RenderTarget> clouds,
        ResourceHandle<RenderTarget> entityOutline,
        RenderTarget entityOutlineTarget) {

    public static FabulousDeferredState captureAndDisable(LevelRenderer lr) {
        LevelTargetBundle targets = lr.targets;
        FabulousDeferredState state = new FabulousDeferredState(
                targets.main, targets.translucent, targets.itemEntity, targets.particles,
                targets.weather, targets.clouds, targets.entityOutline,
                lr.entityOutlineTarget);
        targets.clear();
        lr.entityOutlineTarget = null;
        return state;
    }

    public void restore(LevelRenderer lr) {
        LevelTargetBundle targets = lr.targets;
        put(targets, LevelTargetBundle.MAIN_TARGET_ID, main);
        put(targets, LevelTargetBundle.TRANSLUCENT_TARGET_ID, translucent);
        put(targets, LevelTargetBundle.ITEM_ENTITY_TARGET_ID, itemEntity);
        put(targets, LevelTargetBundle.PARTICLES_TARGET_ID, particles);
        put(targets, LevelTargetBundle.WEATHER_TARGET_ID, weather);
        put(targets, LevelTargetBundle.CLOUDS_TARGET_ID, clouds);
        put(targets, LevelTargetBundle.ENTITY_OUTLINE_TARGET_ID, entityOutline);
        lr.entityOutlineTarget = entityOutlineTarget;
    }

    /** A target that was never allocated for this frame is left absent, not put back as null. */
    private static void put(LevelTargetBundle targets, Identifier id, ResourceHandle<RenderTarget> handle) {
        if (handle != null) {
            targets.replace(id, handle);
        }
    }
}
