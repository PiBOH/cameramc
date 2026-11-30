package net.mehvahdjukaar.vista.util;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A pitch/yaw pair in Minecraft degrees (pitch positive down, yaw around Y),
 * with conversions to and from quaternions.
 */
public record EntityAngles(float pitch, float yaw) {

    public static EntityAngles of(float pitch, float yaw) {
        return new EntityAngles(pitch, yaw);
    }

    public static EntityAngles fromQuaternion(Quaternionf quaternion) {
        Vector3f forward = new Vector3f(0, 0, 1).rotate(quaternion);
        return fromVector(forward);
    }

    public static EntityAngles fromVector(Vector3f forward) {
        double horizontal = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(forward.x, forward.z)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(forward.y, horizontal)));
        return new EntityAngles(pitch, yaw);
    }

    public Quaternionf toQuaternion() {
        return new Quaternionf().rotationYXZ(
                (float) Math.toRadians(-yaw),
                (float) Math.toRadians(pitch),
                0);
    }

    public Vector3f forwardVector() {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        return new Vector3f(
                (float) (Math.sin(yawRad) * Math.cos(pitchRad)),
                (float) (-Math.sin(pitchRad)),
                (float) (Math.cos(yawRad) * Math.cos(pitchRad)));
    }
}
