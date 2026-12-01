package net.mehvahdjukaar.vista.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A block entity that holds exactly one item and renders it.
 *
 * <p>This is the base of the television (the cassette) and of the view finder
 * (the lens). It is a plain {@link Container} over a one-element list, so the
 * hopper, the menu and the item renderer all see the same stack.
 */
public class ItemDisplayTile extends BlockEntity implements Container, Nameable {

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);

    public ItemDisplayTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack getDisplayedItem() {
        return items.get(0);
    }

    // ------------------------------------------------------------------ nameable

    protected Component getDefaultName() {
        return Component.translatable("container.vista.item_display");
    }

    @Override
    public Component getName() {
        return getDefaultName();
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    // ------------------------------------------------------- interaction hooks

    public SoundEvent getAddItemSound() {
        return SoundEvents.ITEM_FRAME_ADD_ITEM;
    }

    public InteractionResult interactWithPlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        return interactWithPlayerItem(player, hand, stack, 0);
    }

    public InteractionResult interactWithPlayerItem(Player player, InteractionHand hand, ItemStack stack, int slot) {
        return interactWithPlayerItem(player, hand, stack, slot, null);
    }

    /** Puts the held stack in the slot when the slot takes it. */
    public InteractionResult interactWithPlayerItem(Player player, InteractionHand hand, ItemStack stack, int slot,
                                                    @Nullable BlockHitResult hit) {
        if (!stack.isEmpty() && canPlaceItem(slot, stack) && getItem(slot).isEmpty()) {
            if (!player.isCreative()) {
                setItem(slot, stack.split(1));
            } else {
                setItem(slot, stack.copyWithCount(1));
            }
            if (level != null) {
                level.playSound(player, getBlockPos(), getAddItemSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            }
            return (level != null && level.isClientSide()) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** Called after the stored stack changed on the server. */
    public void serverSideUpdateWhenChanged(HolderLookup.Provider registries) {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    /** Called after the stored stack changed on the client. */
    public void clientSideUpdateWhenChanged(HolderLookup.Provider registries) {
    }

    public void setDisplayedItem(ItemStack stack) {
        setItem(0, stack);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return getDisplayedItem().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(0);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = ContainerHelper.removeItem(items, slot, amount);
        if (!stack.isEmpty()) setChanged();
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(0, stack);
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(getBlockPos()) == this
                && player.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5,
                getBlockPos().getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        items.set(0, ItemStack.EMPTY);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.set(0, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Drops the displayed item at the block, used when the block is broken. */
    public void dropDisplayedItem() {
        if (level != null && !level.isClientSide() && !isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, getBlockPos().getX(), getBlockPos().getY(),
                    getBlockPos().getZ(), getDisplayedItem());
            clearContent();
        }
    }
}
