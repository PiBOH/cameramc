package net.mehvahdjukaar.vista.integration.supplementaries;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** Supplementaries easter eggs and filter shaders, disabled: that mod is not a dependency. */
public final class SuppCompat {

    private SuppCompat() {
    }

    /** Never funny without the mod that provides the joke. */
    public static boolean isFunny() {
        return false;
    }

    @Nullable
    public static Identifier getShaderForItem(Item item) {
        return null;
    }
}
