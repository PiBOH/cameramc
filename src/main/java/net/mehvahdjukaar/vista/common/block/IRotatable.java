package net.mehvahdjukaar.vista.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A block that can be rotated in place by its owner (wrench, scroll wheel, redstone). */
public interface IRotatable {

    /** Turns the block one step and returns whether anything changed. */
    default boolean rotateBlock(Level level, BlockPos pos, BlockState state, boolean counterClockwise) {
        return false;
    }
}
