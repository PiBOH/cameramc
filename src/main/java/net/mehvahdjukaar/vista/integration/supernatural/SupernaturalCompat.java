package net.mehvahdjukaar.vista.integration.supernatural;

import net.minecraft.world.entity.LivingEntity;

/** Supernatural vampires are never visible without the mod installed. */
public final class SupernaturalCompat {

    private SupernaturalCompat() {
    }

    public static boolean isVampire(LivingEntity entity) {
        return false;
    }
}
