package net.mehvahdjukaar.vista.integration.sable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sable sub-level compatibility, server side.
 *
 * <p>Without Sable there are no sub-levels: every projection is the identity and
 * nothing is ever on one.
 */
public final class SableCompat {

    private SableCompat() {
    }

    public static boolean isOnSubLevel(Level level, BlockPos pos) {
        return false;
    }

    public static Vec3 projectOutOfSubLevel(Level level, Vec3 worldPos) {
        return worldPos;
    }

    public static ChunkPos projectChunkOutOfSubLevel(Level level, BlockPos pos) {
        return new ChunkPos(pos);
    }
}
