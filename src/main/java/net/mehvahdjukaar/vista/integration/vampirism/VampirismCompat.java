package net.mehvahdjukaar.vista.integration.vampirism;

import net.minecraft.world.entity.player.Player;

/** Vampirism vampires are never visible without the mod installed. */
public final class VampirismCompat {

    private VampirismCompat() {
    }

    public static boolean isVampire(Player player) {
        return false;
    }
}
