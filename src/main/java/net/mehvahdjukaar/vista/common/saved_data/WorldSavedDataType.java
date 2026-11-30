package net.mehvahdjukaar.vista.common.saved_data;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;

/** Identity of a piece of per-level saved data, so callers do not repeat its id. */
public final class WorldSavedDataType<T extends WorldSavedData> {

    private final Identifier id;
    private final SavedData.Factory<T> factory;

    public WorldSavedDataType(Identifier id, SavedData.Factory<T> factory) {
        this.id = id;
        this.factory = factory;
    }

    public Identifier id() {
        return id;
    }

    public SavedData.Factory<T> factory() {
        return factory;
    }
}
