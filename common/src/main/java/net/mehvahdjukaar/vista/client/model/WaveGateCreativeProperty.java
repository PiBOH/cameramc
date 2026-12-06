package net.mehvahdjukaar.vista.client.model;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.configs.CommonConfigs;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Selects the wave gate's item model. The gate defaults to its creative-only blockstate exactly
 * when it is not craftable, so the item shows the matching textures instead of a variant that can
 * never be placed.
 */
public final class WaveGateCreativeProperty implements RangeSelectItemModelProperty {

    public static final MapCodec<WaveGateCreativeProperty> CODEC = MapCodec.unit(new WaveGateCreativeProperty());

    private WaveGateCreativeProperty() {
    }

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return CommonConfigs.isWaveGateCraftable() ? 0.0F : 1.0F;
    }

    @Override
    public MapCodec<? extends RangeSelectItemModelProperty> type() {
        return CODEC;
    }
}
