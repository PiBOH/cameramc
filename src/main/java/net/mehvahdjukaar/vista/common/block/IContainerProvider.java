package net.mehvahdjukaar.vista.common.block;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * A block entity that owns a menu. Implemented by the menus that need to be
 * reopened on the client after a sync.
 */
public interface IContainerProvider {

    /** The menu type this provider opens, or null when it opens none. */
    default MenuType<? extends AbstractContainerMenu> getMenuType() {
        return null;
    }
}
