package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    //26.1 replaced loadEffect(Identifier) with checkEntityPostEffect(Entity)
    @Inject(method = "checkEntityPostEffect", at = @At("HEAD"), cancellable = true)
    public void vista$blockNewEffects(Entity entity, CallbackInfo ci) {
        if (VistaLevelRenderer.isRenderingLiveFeed()) {
            ci.cancel();
        }
    }
}
