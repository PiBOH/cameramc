package net.mehvahdjukaar.vista.mixins;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a mixin that must only be applied when every listed class is present.
 * Targets are full class names; a mixin with a missing target is skipped
 * instead of failing the whole config.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface OptionalMixin {

    /** Full class names that must all be on the classpath for this mixin to apply. */
    String[] value();

    /** Mod ids that must be loaded, as a second guard. */
    String[] mods() default {};
}
