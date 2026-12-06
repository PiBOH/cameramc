package net.mehvahdjukaar.vista.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.chunk_tracking.ILevelRendererExt;
import net.mehvahdjukaar.vista.client.chunk_tracking.IViewAreaExt;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin implements ILevelRendererExt {

    @Shadow
    private SectionOcclusionGraph sectionOcclusionGraph;

    @Shadow
    @Nullable
    private ViewArea viewArea;

    @Unique
    @Override
    public void vista$refreshPinnedSections() {
        VistaLevelRenderer.removePinnedFromVisibleSections((LevelRenderer) (Object) this);
        if (viewArea instanceof IViewAreaExt va) {
            va.vista$rebuildPinnedSections();
        }
        if (sectionOcclusionGraph != null) {
            sectionOcclusionGraph.invalidate();
        }
        VistaLevelRenderer.invalidateManagedGraphs();
    }

    @ModifyReturnValue(method = "shouldShowEntityOutlines", at = @At(value = "RETURN"))
    public boolean vista$disableEntityOutlines(boolean original) {
        if (VistaLevelRenderer.isRenderingLiveFeed()) {
            return false;
        }
        return original;
    }

    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"))
    private void vista$dirtyPinnedSection(int sectionX, int sectionY, int sectionZ, boolean reRenderOnMainThread, CallbackInfo ci) {
        if (viewArea instanceof IViewAreaExt va
                && VistaModClient.CLIENT_EXTRA_CHUNK_VIEW_DATA.containsChunk(sectionX, sectionZ)) {
            va.vista$setPinnedSectionDirty(sectionX, sectionY, sectionZ, reRenderOnMainThread);
        }
    }

    @ModifyReturnValue(method = "isSectionCompiledAndVisible", at = @At("RETURN"))
    private boolean vista$pinnedSectionCompiled(boolean original, BlockPos pos) {
        if (original) return true;
        int secX = SectionPos.blockToSectionCoord(pos.getX());
        int secZ = SectionPos.blockToSectionCoord(pos.getZ());
        if (viewArea instanceof IViewAreaExt va
                && VistaModClient.CLIENT_EXTRA_CHUNK_VIEW_DATA.containsChunk(secX, secZ)) {
            return va.vista$isPinnedSectionCompiled(secX, SectionPos.blockToSectionCoord(pos.getY()), secZ);
        }
        return original;
    }

    /**
     * 26.1 drops the local player unless it is the camera's own entity, and a feed camera is parked
     * on a dummy block display, so through a view finder or a mirror the player was never extracted
     * and never drawn. Answer that one comparison with the player: the other three {@code Camera#entity()}
     * reads in the method (camera identity and sleeping checks) keep seeing the dummy.
     */
    @ModifyExpressionValue(method = "extractVisibleEntities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;entity()Lnet/minecraft/world/entity/Entity;",
                    ordinal = 3),
            require = 1)
    public Entity vista$showLocalPlayerInFeed(Entity original, @Local(ordinal = 0) Entity entity) {
        if (VistaLevelRenderer.isRenderingLiveFeed() && entity instanceof LocalPlayer) {
            return entity;
        }
        return original;
    }

    /**
     * Drops entities the current feed must not see before the submit pass runs.
     */
    @Inject(method = "extractVisibleEntities", at = @At("TAIL"))
    private void vista$hideEntitiesFromFeed(CallbackInfo ci) {
        boolean mirror = VistaLevelRenderer.isRenderingMirrorReflection();
        boolean tv = VistaLevelRenderer.isRenderingCameraFeed();
        if (!mirror && !tv) return;
        var state = ((LevelRendererAccessor) (Object) this).vista$getLevelRenderState();
        state.entityRenderStates.removeIf(s -> s.entityType != null
                && ((mirror && s.entityType.builtInRegistryHolder().is(VistaMod.CANT_SEE_THROUGH_MIRROR))
                || (tv && s.entityType.builtInRegistryHolder().is(VistaMod.CANT_SEE_THROUGH_TV))));
    }

    @Inject(method = "allChanged", at = @At("TAIL"))
    public void vista$onAllChanged(CallbackInfo ci) {
        VistaLevelRenderer.onLevelRendererAllChanged();
    }
}
