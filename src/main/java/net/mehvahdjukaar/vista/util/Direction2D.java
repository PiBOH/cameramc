package net.mehvahdjukaar.vista.util;

/** One of the four in-plane directions, used for texture edge matching. */
public enum Direction2D {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    private final int stepX;
    private final int stepY;

    Direction2D(int stepX, int stepY) {
        this.stepX = stepX;
        this.stepY = stepY;
    }

    public int stepX() {
        return stepX;
    }

    public int stepY() {
        return stepY;
    }

    public Direction2D opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    /** The direction whose unit vector best matches the given offset. */
    public static Direction2D closest(double dx, double dy) {
        Direction2D best = RIGHT;
        double bestDot = Double.NEGATIVE_INFINITY;
        for (Direction2D dir : values()) {
            double dot = dir.stepX * dx + dir.stepY * dy;
            if (dot > bestDot) {
                bestDot = dot;
                best = dir;
            }
        }
        return best;
    }

    public static Direction2D closest(Vec2i offset) {
        return closest(offset.x(), offset.y());
    }
}
