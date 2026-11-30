package net.mehvahdjukaar.vista.util;

import net.minecraft.core.Direction;
import org.joml.Quaternionf;

/** Rotation helpers for block model geometry. */
public final class RotHlpr {

    private RotHlpr() {
    }

    /** The rotation that turns a +Z facing quad towards the given block direction. */
    public static Quaternionf rot(Direction direction) {
        return switch (direction) {
            case NORTH -> new Quaternionf().rotationY((float) Math.PI);
            case SOUTH -> new Quaternionf();
            case EAST -> new Quaternionf().rotationY((float) -Math.PI / 2f);
            case WEST -> new Quaternionf().rotationY((float) Math.PI / 2f);
            case UP -> new Quaternionf().rotationX((float) -Math.PI / 2f);
            case DOWN -> new Quaternionf().rotationX((float) Math.PI / 2f);
        };
    }

    public static Quaternionf rotX(double degrees) {
        return new Quaternionf().rotationX((float) Math.toRadians(degrees));
    }

    public static Quaternionf rotY(double degrees) {
        return new Quaternionf().rotationY((float) Math.toRadians(degrees));
    }

    public static Quaternionf rotZ(double degrees) {
        return new Quaternionf().rotationZ((float) Math.toRadians(degrees));
    }
}
