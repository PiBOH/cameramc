package net.mehvahdjukaar.vista.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** Maps an item to the dye color it is named after. */
public final class BlocksColorAPI {

    private BlocksColorAPI() {
    }

    /**
     * The dye color whose name appears in the item's id ({@code light_blue_dye} →
     * {@code LIGHT_BLUE}), or null when the id names none.
     */
    @Nullable
    public static DyeColor getColor(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        String path = id.getPath();
        // longest names first, so light_blue is not shadowed by blue
        DyeColor[] colors = DyeColor.values();
        DyeColor best = null;
        int bestLength = 0;
        for (DyeColor color : colors) {
            String name = color.getName();
            if (path.contains(name) && name.length() > bestLength) {
                best = color;
                bestLength = name.length();
            }
        }
        return best;
    }
}
