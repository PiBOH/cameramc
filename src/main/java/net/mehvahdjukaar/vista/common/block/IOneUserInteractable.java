package net.mehvahdjukaar.vista.common.block;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A block entity that can be controlled by one player at a time, so two players
 * cannot fight over the same view finder.
 */
public interface IOneUserInteractable {

    @Nullable
    UUID getCurrentUser();

    void setCurrentUser(@Nullable UUID user);

    default boolean isFree() {
        return getCurrentUser() == null;
    }
}
