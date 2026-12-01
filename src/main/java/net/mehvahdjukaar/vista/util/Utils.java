package net.mehvahdjukaar.vista.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Registry helpers. */
public final class Utils {

    private Utils() {
    }

    /** The registry id of an item, or {@code minecraft:air} when it is unregistered. */
    public static Identifier getID(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }

    public static Identifier getID(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Parses a namespace-path id, falling back to {@code minecraft} for a bare path. */
    public static Identifier parseId(String value) {
        return value.contains(":")
                ? Identifier.parse(value)
                : Identifier.withDefaultNamespace(value);
    }

    public static Item itemOrNull(Identifier id) {
        return BuiltInRegistries.ITEM.getValue(id);
    }
}
