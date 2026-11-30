package net.mehvahdjukaar.vista.platform;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import org.jetbrains.annotations.Nullable;

/**
 * A registered attachment, paired with the kind of object it hangs off.
 * <p>
 * The target type is not bound to {@link AttachmentTarget} because Fabric injects that
 * interface into vanilla classes at runtime only: the cast happens here, once, instead of
 * at every call site.
 */
public interface IAttachmentType<A, T> {

    AttachmentType<A> type();

    /** The value, or the type's initializer if it was never set. */
    default A get(T target) {
        return cast(target).getAttachedOrCreate(type());
    }

    /** The value, or null when it was never set. */
    @Nullable
    default A getOrNull(T target) {
        return cast(target).getAttached(type());
    }

    default A getOrCreate(T target) {
        return cast(target).getAttachedOrCreate(type());
    }

    /** Sets the value, or clears it when null is passed. */
    default void set(T target, @Nullable A value) {
        AttachmentTarget holder = cast(target);
        if (value == null) {
            holder.removeAttached(type());
        } else {
            holder.setAttached(type(), value);
        }
    }

    default boolean has(T target) {
        return cast(target).hasAttached(type());
    }

    default void remove(T target) {
        cast(target).removeAttached(type());
    }

    private static AttachmentTarget cast(Object target) {
        return (AttachmentTarget) target;
    }
}
