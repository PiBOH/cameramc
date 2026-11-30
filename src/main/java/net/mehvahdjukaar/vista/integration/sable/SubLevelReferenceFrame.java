package net.mehvahdjukaar.vista.integration.sable;

import net.mehvahdjukaar.vista.common.view_finder.WorldReferenceFrame;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Quaternionf;

/**
 * A reference frame living on a Sable sub-level.
 *
 * <p>Without Sable nothing is on a sub-level, so the frame is the ordinary world
 * one: same position, same rotation, same network target.
 */
public class SubLevelReferenceFrame extends WorldReferenceFrame {

    public SubLevelReferenceFrame(BlockEntity blockEntity) {
        super(blockEntity);
    }

    @Override
    public Quaternionf getRotation(float partialTicks) {
        return super.getRotation(partialTicks);
    }
}
