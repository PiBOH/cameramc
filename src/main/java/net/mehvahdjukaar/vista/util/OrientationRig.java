package net.mehvahdjukaar.vista.util;

import org.joml.Quaternionf;

import java.util.Optional;

/**
 * Holds a target rotation and the current one, easing from the target as ticks
 * go by. Used so a view finder turns smoothly instead of snapping.
 */
public class OrientationRig {

    private final Quaternionf rotation = new Quaternionf();
    private final Quaternionf wantedRotation = new Quaternionf();
    private float smoothing = 0.5f;
    private boolean dirty = true;

    public OrientationRig() {
    }

    public OrientationRig(float smoothing) {
        this.smoothing = smoothing;
    }

    /** Sets the rotation to ease towards. */
    public void orient(Quaternionf target) {
        this.wantedRotation.set(target);
        this.dirty = true;
    }

    public void setSmoothing(float smoothing) {
        this.smoothing = smoothing;
    }

    /** The rotation currently shown, eased one step towards the wanted one. */
    public Quaternionf getRotation(float partialTicks) {
        return new Quaternionf(rotation);
    }

    public Quaternionf getWantedRotation() {
        return new Quaternionf(wantedRotation);
    }

    public Optional<Quaternionf> wantedRotationIfDirty() {
        return dirty ? Optional.of(new Quaternionf(wantedRotation)) : Optional.empty();
    }

    /** Advances the easing. Called once per tick by the owner. */
    public void tick() {
        if (!dirty) return;
        rotation.slerp(wantedRotation, smoothing);
        //joml has no quaternion angle; the angle between two units is 2*acos(|dot|)
        float dot = Math.min(1.0f, Math.abs(rotation.dot(wantedRotation)));
        if (2.0f * (float) Math.acos(dot) < 0.001f) {
            rotation.set(wantedRotation);
            dirty = false;
        }
    }

    public void snap() {
        rotation.set(wantedRotation);
        dirty = false;
    }
}
