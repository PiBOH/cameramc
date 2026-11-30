package net.mehvahdjukaar.vista.platform;

import java.util.function.Supplier;

/**
 * A supplier for a registered registry object. Thin alias over {@link Supplier}
 * so registration helpers read the same way they did with the old library.
 */
@FunctionalInterface
public interface RegSupplier<T> extends Supplier<T> {
}
