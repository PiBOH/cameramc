package net.mehvahdjukaar.vista.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;

/**
 * The two kinds of registry the mod owns, built on vanilla plus the Fabric API only.
 */
public final class CustomRegistries {

    private CustomRegistries() {
    }

    /**
     * A datapack registry: entries are JSON files under {@code data/<namespace>/<id>/},
     * loaded with the world, and it is added to the synced list so a client receives the
     * same entries the server has. Required for anything referenced by a holder codec,
     * like the cassette tape component.
     */
    public static <T> ResourceKey<Registry<T>> datapack(Identifier id, Codec<T> codec) {
        ResourceKey<Registry<T>> key = ResourceKey.createRegistryKey(id);
        RegistryDataLoader.RegistryData<T> data = new RegistryDataLoader.RegistryData<>(key, codec, false);
        RegistryDataLoader.WORLDGEN_REGISTRIES = appended(RegistryDataLoader.WORLDGEN_REGISTRIES, data);
        RegistryDataLoader.SYNCHRONIZED_REGISTRIES = appended(RegistryDataLoader.SYNCHRONIZED_REGISTRIES, data);
        return key;
    }

    /**
     * A registry filled from code rather than from files, for values that are behaviour
     * as much as data (the broadcast location types). Nothing travels over the network:
     * both sides run the same static initialisers, so ids match, and the registry only
     * has to exist in the root registry, which is where the buffer codecs look it up.
     */
    public static <T> Registry<T> runtime(Identifier id) {
        ResourceKey<Registry<T>> key = ResourceKey.createRegistryKey(id);
        MappedRegistry<T> registry = new MappedRegistry<>(key, Lifecycle.stable());
        Registry.register(BuiltInRegistries.REGISTRY, id.toString(), registry);
        return registry;
    }

    private static List<RegistryDataLoader.RegistryData<?>> appended(
            List<RegistryDataLoader.RegistryData<?>> original,
            RegistryDataLoader.RegistryData<?> extra) {
        List<RegistryDataLoader.RegistryData<?>> copy = new ArrayList<>(original.size() + 1);
        copy.addAll(original);
        copy.add(extra);
        return copy;
    }
}
