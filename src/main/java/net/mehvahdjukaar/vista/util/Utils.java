package net.mehvahdjukaar.vista.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Registry helpers. */
public final class Utils {

    private Utils() {
    }

    /** The registry id of an item, or {@code minecraft:air} when it is unregistered. */
    public static ResourceLocation getID(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }

    public static ResourceLocation getID(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Parses a namespace-path id, falling back to {@code minecraft} for a bare path. */
    public static ResourceLocation parseId(String value) {
        return value.contains(":")
                ? ResourceLocation.parse(value)
                : ResourceLocation.withDefaultNamespace(value);
    }

    public static Item itemOrNull(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }
}
