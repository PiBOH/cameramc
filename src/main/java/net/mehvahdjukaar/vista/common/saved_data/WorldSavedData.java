package net.mehvahdjukaar.vista.common.saved_data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-level data written to {@code data/<id>.dat}. Subclasses know their own
 * {@link WorldSavedDataType} and are fetched with {@link #get(ServerLevel, WorldSavedDataType)}.
 */
public abstract class WorldSavedData extends SavedData {

    public abstract WorldSavedDataType<? extends WorldSavedData> getType();

    @SuppressWarnings("unchecked")
    public static <T extends WorldSavedData> T get(ServerLevel level, WorldSavedDataType<T> type) {
        return level.getDataStorage().computeIfAbsent(type.factory(), type.id().toLanguageKey());
    }

    /** Hook for subclasses that read their state from nbt. */
    protected abstract void read(CompoundTag tag, HolderLookup.Provider registries);
}
