package net.mehvahdjukaar.vista.client.ui.picture_tape;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class SherdTapeEntryRenderer implements TapeEntryRenderer {

    @Override
    public boolean matches(ItemStack stack) {
        return patternName(stack) != null;
    }

    @Override
    @Nullable
    public Identifier getTexture(ItemStack stack) {
        String name = patternName(stack);
        if (name == null) return null;
        return Identifier.withDefaultNamespace("textures/entity/decorated_pot/" + name + "_pottery.png");
    }

    /**
     * 26.2 removed DecoratedPotPatterns.getPatternFromItem(Item); the pattern is derived from
     * the sherd's registry id, which is what the old lookup did internally.
     */
    @Nullable
    private static String patternName(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (!path.endsWith("_pottery_sherd")) return null;
        return path.substring(0, path.length() - "_pottery_sherd".length());
    }
}
