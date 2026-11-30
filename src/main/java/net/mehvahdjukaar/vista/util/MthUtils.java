package net.mehvahdjukaar.vista.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Small geometry helpers used when laying out a connected block surface. */
public final class MthUtils {

    private MthUtils() {
    }

    /**
     * Walks {@code right} steps along the block's local X and {@code up} steps
     * along its local Y, from the given origin.
     */
    public static BlockPos relativePos(BlockPos origin, Direction facing, int right, int up, int back) {
        Direction localRight = rightOf(facing);
        return origin.relative(localRight, right).relative(Direction.UP, up).relative(facing.getOpposite(), back);
    }

    /** The horizontal direction to the viewer's right for a block facing {@code facing}. */
    public static Direction rightOf(Direction facing) {
        return switch (facing) {
            case NORTH -> Direction.WEST;
            case SOUTH -> Direction.EAST;
            case EAST -> Direction.NORTH;
            case WEST -> Direction.SOUTH;
            default -> Direction.EAST;
        };
    }

    /** Rotates a vector around Y by the rotation that maps {@code direction}'s facing to +Z. */
    public static Vec3 rotateVec3(Vec3 vec, Direction direction) {
        return switch (direction) {
            case SOUTH -> vec;
            case NORTH -> new Vec3(-vec.x, vec.y, -vec.z);
            case EAST -> new Vec3(-vec.z, vec.y, vec.x);
            case WEST -> new Vec3(vec.z, vec.y, -vec.x);
            default -> vec;
        };
    }

    public static double lerp(double delta, double start, double end) {
        return start + delta * (end - start);
    }

    public static int packLight(int blockLight, int skyLight) {
        return (blockLight & 0xFFFF) | ((skyLight & 0xFFFF) << 16);
    }
}
