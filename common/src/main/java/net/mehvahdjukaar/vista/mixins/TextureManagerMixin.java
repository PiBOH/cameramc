package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.client.textures.perspective.PerspectiveTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureManager.class)
public class TextureManagerMixin {

    /**
     * Drawing a feed or a mirror renders the level, and that render can register another dynamic
     * texture (a mirror it found, another feed, a cassette strip). Registering during the loop in
     * TextureManager#tick throws ConcurrentModificationException, so the drawing waits here.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void vista$drawDynamicTextures(CallbackInfo ci) {
        PerspectiveTexture.tickAll();
    }
}
