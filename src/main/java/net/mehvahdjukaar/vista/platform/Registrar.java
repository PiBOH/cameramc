package net.mehvahdjukaar.vista.platform;

import net.mehvahdjukaar.vista.platform.RegSupplier;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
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
    public static <T> RegSupplier<T> register(Identifier id, Supplier<? extends T> factory,
                                              ResourceKey<Registry<T>> registryKey) {
        Registry<T> registry = registryOf(registryKey);
        T value = factory.get();
        Registry.register(registry, id, value);
        return () -> value;
    }

    /**
     * Same as {@link #register} for the registries whose key is typed on a wildcard
     * ({@code Registry<BlockEntityType<?>>}); the cast is what the old API did for us.
     */
    @SuppressWarnings("unchecked")
    private static <T, R> RegSupplier<T> registerTyped(Identifier id, Supplier<T> factory,
                                                      ResourceKey<Registry<R>> registryKey) {
        Registry<R> registry = registryOf(registryKey);
        T value = factory.get();
        Registry.register(registry, id, (R) value);
        return () -> value;
    }

    @SuppressWarnings("unchecked")
    private static <T> Registry<T> registryOf(ResourceKey<Registry<T>> key) {
        return (Registry<T>) BuiltInRegistries.REGISTRY.getValue(key.identifier());
    }

    // ------------------------------------------------------------------- blocks

    public static <T extends Block> RegSupplier<T> registerBlock(Identifier id, Supplier<T> factory) {
        return registerTyped(id, factory, Registries.BLOCK);
    }

    public static <T extends Block> RegSupplier<T> registerBlockWithItem(Identifier id, Supplier<T> factory) {
        return registerBlockWithItem(id, factory, new Item.Properties());
    }

    public static <T extends Block> RegSupplier<T> registerBlockWithItem(Identifier id, Supplier<T> factory,
                                                                        Item.Properties properties) {
        RegSupplier<T> block = registerBlock(id, factory);
        registerItem(id, () -> new BlockItem(block.get(), properties));
        return block;
    }

    // -------------------------------------------------------------------- items

    public static <T extends Item> RegSupplier<T> registerItem(Identifier id, Supplier<T> factory) {
        return registerTyped(id, factory, Registries.ITEM);
    }

    // ----------------------------------------------------------- block entities

    public static <T extends BlockEntity> RegSupplier<BlockEntityType<T>> registerBlockEntityType(
            Identifier id, FabricBlockEntityTypeBuilder.Factory<? extends T> factory,
            Supplier<? extends Block>... blocks) {
        return registerTyped(id, () -> {
            List<Block> list = new ArrayList<>();
            for (Supplier<? extends Block> block : blocks) {
                list.add(block.get());
            }
            return FabricBlockEntityTypeBuilder.create(factory, list.toArray(Block[]::new)).build();
        }, Registries.BLOCK_ENTITY_TYPE);
    }

    // -------------------------------------------------------------------- menus

    public static <T extends AbstractContainerMenu> RegSupplier<MenuType<T>> registerMenuType(
            Identifier id, BiFunction<Integer, net.minecraft.world.entity.player.Inventory, T> factory) {
        return registerTyped(id, () -> new MenuType<>(factory::apply), Registries.MENU);
    }

    // --------------------------------------------------------- data components

    public static <A> RegSupplier<net.minecraft.core.component.DataComponentType<A>> registerDataComponent(
            Identifier id, Supplier<net.minecraft.core.component.DataComponentType<A>> factory) {
        return registerTyped(id, factory, Registries.DATA_COMPONENT_TYPE);
    }

    // ------------------------------------------------------------------- sounds

    public static RegSupplier<SoundEvent> registerSound(Identifier id) {
        return register(id, () -> SoundEvent.createVariableRangeEvent(id), Registries.SOUND_EVENT);
    }

    // ------------------------------------------------------------------- loot

    public static <T extends net.minecraft.world.level.storage.loot.functions.LootItemFunction>
    RegSupplier<LootItemFunctionType<T>> registerLootFunction(Identifier id,
                                                              com.mojang.serialization.MapCodec<T> codec) {
        return registerTyped(id, () -> new LootItemFunctionType<>(codec), Registries.LOOT_FUNCTION_TYPE);
    }

    public static <T extends net.minecraft.world.level.storage.loot.predicates.LootItemCondition>
    RegSupplier<LootItemConditionType> registerLootCondition(Identifier id,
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

        public Identifier id() {
            return id.identifier();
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
     * Declares a datapack-loaded, client-synced registry and returns its key.
     * Entries are JSON files under {@code data/<namespace>/<id>/}.
     */
    public static <T> ResourceKey<Registry<T>> registerDataPackRegistry(Identifier id, Codec<T> codec,
                                                                        Codec<T> networkCodec) {
        // 1.21.11 carries one codec per registry entry: the same one is used for files and for the sync.
        return CustomRegistries.datapack(id, codec);
    }

    /**
     * Creates a registry filled from code (the broadcast location types). {@code synced}
     * is accepted for call-site compatibility: both sides build the same entries during
     * their static initialisers, so the ids already match and nothing is sent.
     */
    public static <T> Registry<T> registerRegistry(Identifier id, boolean synced) {
        return CustomRegistries.runtime(id);
    }

    public static <T> Registry<T> createDynamicRegistry(Identifier id, boolean synced) {
        return CustomRegistries.runtime(id);
    }

    // --------------------------------------------------- attachments

    /** Builder for the options Fabric's attachment API takes. */
    public static final class AttachmentBuilder<A> {

        private final Supplier<A> initializer;
        private Codec<A> codec;
        private boolean copyOnDeath;

        private AttachmentBuilder(Supplier<A> initializer) {
            this.initializer = initializer;
        }

        public static <A> AttachmentBuilder<A> create(Supplier<A> initializer) {
            return new AttachmentBuilder<>(initializer);
        }

        /** Saves the value with the holder's data. */
        public AttachmentBuilder<A> persistent(Codec<A> codec) {
            this.codec = codec;
            return this;
        }

        public AttachmentBuilder<A> copyOnDeath() {
            this.copyOnDeath = true;
            return this;
        }

        private net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> build(Identifier id) {
            var builder = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.<A>builder()
                    .initializer(initializer);
            if (codec != null) builder.persistent(codec);
            if (copyOnDeath) builder.copyOnDeath();
            return builder.buildAndRegister(id);
        }
    }

    /**
     * Registers an attachment on a kind of object. Fabric injects the attachment API into
     * the vanilla classes it supports (entities, item stacks, levels, chunks), which is why
     * the target only has to be named here and not implemented by the caller.
     */
    public static <A, T> IAttachmentType<A, T> registerDataAttachment(
            Identifier id, Supplier<AttachmentBuilder<A>> builder, Class<T> targetClass) {
        net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> type = builder.get().build(id);
        return new IAttachmentType<>() {
            @Override
            public net.fabricmc.fabric.api.attachment.v1.AttachmentType<A> type() {
                return type;
            }
        };
    }

    @Nullable
    public static <T> ResourceKey<Registry<T>> keyOf(Registry<T> registry) {
        return registry.key();
    }

    public static <T> Function<Identifier, ResourceKey<Registry<T>>> registryKeyFactory() {
        return id -> ResourceKey.createRegistryKey(id);
    }
}
