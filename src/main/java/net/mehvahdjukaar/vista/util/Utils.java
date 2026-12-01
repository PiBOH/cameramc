package net.mehvahdjukaar.vista.util;

import net.mehvahdjukaar.vista.client.IScreenProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Registry helpers. */
public final class Utils {

    private Utils() {
    }

    /** The registry id of an item, or {@code minecraft:air} when it is unregistered. */
    public static Identifier getID(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem());
    }

    public static Identifier getID(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Parses a namespace-path id, falling back to {@code minecraft} for a bare path. */
    public static Identifier parseId(String value) {
        return value.contains(":")
                ? Identifier.parse(value)
                : Identifier.withDefaultNamespace(value);
    }

    public static Item itemOrNull(Identifier id) {
        return BuiltInRegistries.ITEM.getValue(id);
    }

    /** Hands an advancement to a player, ignoring the ones that are not loaded. */
    public static void awardAdvancement(ServerPlayer player, Identifier id) {
        var server = player.level().getServer();
        if (server == null) return;
        var holder = server.getAdvancements().get(id);
        if (holder == null) return;
        var criteria = holder.value().criteria().keySet().iterator();
        if (criteria.hasNext()) {
            player.getAdvancements().award(holder, criteria.next());
        }
    }

    /** Opens the screen a block entity provides, if it provides one. */
    public static void openGuiIfPossible(BlockEntity tile, ServerPlayer player, ItemStack stack,
                                         Direction direction, Vec3 hitLocation) {
        if (tile instanceof IScreenProvider provider) {
            provider.openScreen(player, tile.getBlockPos());
        }
    }
}
