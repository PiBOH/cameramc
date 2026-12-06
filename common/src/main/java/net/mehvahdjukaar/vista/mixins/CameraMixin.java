package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    //26.1 folded the old setup(...) into update(DeltaTracker); the view finder overrides the result
    @Inject(method = "update", at = @At("TAIL"))
    public void vista$viewFinderCamera(DeltaTracker deltaTracker, CallbackInfo ci) {
        ViewFinderController.setupCamera((Camera) (Object) this,
                deltaTracker.getGameTimeDeltaPartialTick(false));
    }
}
