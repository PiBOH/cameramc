package net.mehvahdjukaar.vista.platform;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemLike;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Registration helpers built on vanilla registries plus Fabric API events.
 * This replaces Moonlight's {@code RegHelper}: same call shapes, no dependency.
 */
public final class Registrar {

    private Registrar() {
    }

    /** Registers into any vanilla registry and returns a supplier for the result. */
    public static <T> RegSupplier<T> register(ResourceLocation id, Supplier<? extends T> factory,
                                              ResourceKey<Registry<T>> registryKey) {
        Registry<T> registry = registryOf(registryKey);
        T value = factory.get();
        Registry.register(registry, id, value);
        return () -> value;
    }

    @SuppressWarnings("unchecked")
    private static <T> Registry<T> registryOf(ResourceKey<Registry<T>> key) {
        return (Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.location());
    }

    // ------------------------------------------------------------------- blocks

    public static <T extends Block> RegSupplier<T> registerBlock(ResourceLocation id, Supplier<T> factory) {
        return register(id, factory, Registries.BLOCK);
    }

    public static <T extends Block> RegSupplier<T> registerBlockWithItem(ResourceLocation id, Supplier<T> factory) {
        return registerBlockWithItem(id, factory, new Item.Properties());
    }

    public static <T extends Block> RegSupplier<T> registerBlockWithItem(ResourceLocation id, Supplier<T> factory,
                                                                        Item.Properties properties) {
        RegSupplier<T> block = registerBlock(id, factory);
        registerItem(id, () -> new BlockItem(block.get(), properties));
        return block;
    }

    // -------------------------------------------------------------------- items

    public static <T extends Item> RegSupplier<T> registerItem(ResourceLocation id, Supplier<T> factory) {
        return register(id, factory, Registries.ITEM);
    }

    // ----------------------------------------------------------- block entities

    public static <T extends BlockEntity> RegSupplier<BlockEntityType<T>> registerBlockEntityType(
            ResourceLocation id, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block>... blocks) {
        return register(id, () -> {
            List<Block> list = new ArrayList<>();
            for (Supplier<? extends Block> block : blocks) {
                list.add(block.get());
            }
            return BlockEntityType.Builder.of(factory, list.toArray(Block[]::new)).build();
        }, Registries.BLOCK_ENTITY_TYPE);
    }

    // -------------------------------------------------------------------- menus

    public static <T extends AbstractContainerMenu> RegSupplier<MenuType<T>> registerMenuType(
            ResourceLocation id, BiFunction<Integer, net.minecraft.world.entity.player.Inventory, T> factory) {
        return register(id, () -> new MenuType<>(factory::apply), Registries.MENU);
    }

    // ------------------------------------------------------------------- sounds

    public static RegSupplier<SoundEvent> registerSound(ResourceLocation id) {
        return register(id, () -> SoundEvent.createVariableRangeEvent(id), Registries.SOUND_EVENT);
    }

    // ------------------------------------------------------------------- loot

    public static <T extends net.minecraft.world.level.storage.loot.functions.LootItemFunction>
    RegSupplier<LootItemFunctionType<T>> registerLootFunction(ResourceLocation id,
                                                              com.mojang.serialization.MapCodec<T> codec) {
        return register(id, () -> new LootItemFunctionType<>(codec), Registries.LOOT_FUNCTION_TYPE);
    }

    public static <T extends net.minecraft.world.level.storage.loot.predicates.LootItemCondition>
    RegSupplier<LootItemConditionType> registerLootCondition(ResourceLocation id,
                                                             com.mojang.serialization.MapCodec<T> codec) {
        return register(id, () -> new LootItemConditionType(codec), Registries.LOOT_CONDITION_TYPE);
    }

    /** Subscribes to the loot-table build event (Fabric API), for table injections. */
    public static void addLootTableInjects(Consumer<LootInjectEvent> listener) {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) return;
            listener.accept(new LootInjectEvent(key, tableBuilder, registries));
        });
    }

    public record LootInjectEvent(ResourceKey<LootTable> id,
                                  LootTable.Builder builder,
                                  net.minecraft.core.HolderLookup.Provider registries) {

        public ResourceLocation id() {
            return id.location();
        }

        public void addLoot(net.minecraft.world.level.storage.loot.LootPool.Builder pool) {
            builder.withPool(pool);
        }
    }

    // --------------------------------------------------------- creative tabs

    public interface ItemToTabEvent {
        void add(ResourceKey<CreativeModeTab> tab, ItemLike... items);

        void add(ResourceKey<CreativeModeTab> tab, ItemStack... stacks);

        void addAfter(ResourceKey<CreativeModeTab> tab, Predicate<ItemStack> after, ItemLike... items);

        CreativeModeTab.ItemDisplayParameters getParameters();

        CreativeModeTab getTab();
    }

    public static void addItemsToTabsRegistration(Consumer<ItemToTabEvent> listener) {
        for (ResourceKey<CreativeModeTab> key : TABS) {
            ItemGroupEvents.modifyEntriesEvent(key).register(entries -> {
                // The tab currently being modified is tracked so listeners can ask for it
                // and for the display parameters, exactly like the old event did.
                itemTabContext.set(new TabContext(key, entries.getParameters(), entries.getTab()));
                try {
                    listener.accept(new ItemToTabEvent() {
                        @Override
                        public void add(ResourceKey<CreativeModeTab> tab, ItemLike... items) {
                            if (!tab.equals(key)) return;
                            for (ItemLike item : items) {
                                entries.accept(item);
                            }
                        }

                        @Override
                        public void add(ResourceKey<CreativeModeTab> tab, ItemStack... stacks) {
                            if (!tab.equals(key)) return;
                            for (ItemStack stack : stacks) {
                                entries.accept(stack);
                            }
                        }

                        @Override
                        public void addAfter(ResourceKey<CreativeModeTab> tab, Predicate<ItemStack> after,
                                             ItemLike... items) {
                            if (!tab.equals(key)) return;
                            for (ItemLike item : items) {
                                entries.addAfter(after, new ItemStack(item));
                            }
                        }

                        @Override
                        public CreativeModeTab.ItemDisplayParameters getParameters() {
                            return entries.getParameters();
                        }

                        @Override
                        public CreativeModeTab getTab() {
                            return entries.getTab();
                        }
                    });
                } finally {
                    itemTabContext.remove();
                }
            });
        }
    }

    private static final List<ResourceKey<CreativeModeTab>> TABS = List.of(
            CreativeModeTabs.REDSTONE_BLOCKS,
            CreativeModeTabs.FUNCTIONAL_BLOCKS,
            CreativeModeTabs.INGREDIENTS,
            CreativeModeTabs.TOOLS_AND_UTILITIES,
            CreativeModeTabs.OP_BLOCKS
    );

    private record TabContext(ResourceKey<CreativeModeTab> key,
                              CreativeModeTab.ItemDisplayParameters parameters,
                              CreativeModeTab tab) {
    }

    private static final ThreadLocal<TabContext> itemTabContext = new ThreadLocal<>();

    // --------------------------------------------------- custom registries

    /**
     * Creates a registry that is filled at runtime by mod code (the broadcast
     * location types). Returned lazily: the registry itself is created during
     * bootstrap, before any registry is frozen.
     */
    public static <T> Registry<T> createDynamicRegistry(ResourceLocation id, boolean synced) {
        return CustomRegistries.create(id, synced);
    }

    /** Declares a datapack-loaded registry (cassette tapes) and returns its key. */
    public static <T> ResourceKey<Registry<T>> registerDatapackRegistry(ResourceLocation id) {
        return CustomRegistries.datapackKey(id);
    }

    @Nullable
    public static <T> ResourceKey<Registry<T>> keyOf(Registry<T> registry) {
        return registry.key();
    }

    public static <T> Function<ResourceLocation, ResourceKey<Registry<T>>> registryKeyFactory() {
        return id -> ResourceKey.createRegistryKey(id);
    }
}
