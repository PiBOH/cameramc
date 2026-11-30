package net.mehvahdjukaar.vista.util;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * A registry entry referred to by key instead of by holder, so a field can be declared
 * before the registry it lives in exists (the jukebox song is created during the same
 * static initialisation that creates the item that uses it).
 */
public final class HolderRef<T> {

    private final ResourceKey<T> key;

    private HolderRef(ResourceKey<T> key) {
        this.key = key;
    }

    public static <T> HolderRef<T> of(Identifier id, ResourceKey<? extends Registry<T>> registry) {
        return new HolderRef<>(ResourceKey.create(registry, id));
    }

    public ResourceKey<T> getKey() {
        return key;
    }

    public Holder<T> resolve(Registry<T> registry) {
        return registry.getOrThrow(key);
    }
}
