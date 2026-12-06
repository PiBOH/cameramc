package net.mehvahdjukaar.vista.mixins;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {

    /**
     * The render state the extract pass fills, readable so the caller can hand it to renderLevel.
     */
    @Accessor("levelRenderState")
    LevelRenderState vista$getLevelRenderState();
}
