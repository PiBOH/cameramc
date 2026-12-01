package net.mehvahdjukaar.vista.mixins.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * SpriteSourceType is gone: the source kinds are a {@code LateBoundIdMapper} of
 * map codecs inside SpriteSources, so a mod source is one more entry in it.
 */
@Mixin(SpriteSources.class)
public interface SpriteSourcesAccessor {

    @Accessor("ID_MAPPER")
    static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> getIDMapper() {
        throw new AssertionError();
    }
}
