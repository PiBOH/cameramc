package net.mehvahdjukaar.vista.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block whose block entity is optional: a feature that can be turned off in
 * the config still needs its block, but must not spawn a ticking entity.
 */
public interface IOptionalEntityBlock {

    /** Whether this block should have a block entity in the given state. */
    default boolean shouldHaveBlockEntity(Level level, BlockPos pos, BlockState state) {
        return true;
    }
}
