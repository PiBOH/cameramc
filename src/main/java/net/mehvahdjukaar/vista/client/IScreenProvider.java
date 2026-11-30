package net.mehvahdjukaar.vista.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A block entity that opens a screen for the player. The screen itself is
 * registered through the Fabric menu-screen event.
 */
public interface IScreenProvider {

    /** Called on the server when a player requests the screen. */
    default void openScreen(Player player, BlockPos pos) {
        Level level = player.level();
        if (level.getBlockEntity(pos) instanceof BlockEntity be
                && be instanceof IScreenProvider provider) {
            provider.sendScreenData(player);
        }
    }

    /** Sends whatever the client needs before the screen is built. */
    default void sendScreenData(Player player) {
    }
}
