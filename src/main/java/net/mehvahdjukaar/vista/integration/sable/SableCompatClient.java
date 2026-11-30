package net.mehvahdjukaar.vista.integration.sable;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Sable sub-level compatibility, client side: identity projections, no sub-levels. */
public final class SableCompatClient {

    private SableCompatClient() {
    }

    public static boolean isOnSubLevel(BlockEntity blockEntity) {
        return false;
    }

    public static Vec3 projectIntoSubLevel(BlockEntity blockEntity, Vec3 worldPos) {
        return worldPos;
    }

    public static Vec3 projectIntoSubLevel(BlockEntity blockEntity, Vec3 worldPos, float partialTicks) {
        return worldPos;
    }

    public static Vec3 projectOutOfSubLevel(BlockEntity blockEntity, Vec3 worldPos) {
        return worldPos;
    }
}
