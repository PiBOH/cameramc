package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {


    //we need here so we can cancel normal press. cant use event
    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"),
            cancellable = true)
    protected void vista$onKeyPressCancellable(long windowPointer, int action, KeyEvent event, CallbackInfo ci) {
        if (ViewFinderController.onEarlyKeyPress(event.key(), event.scancode(), action, event.modifiers())) {
            ci.cancel();
        }
    }
}
