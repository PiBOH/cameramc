package net.mehvahdjukaar.vista.util;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A network reference to either a block entity position or an entity id.
 * Packets carry this so a client can name a view finder without trusting ids.
 */
public final class TileOrEntityTarget {

    private static final byte BLOCK = 0;
    private static final byte ENTITY = 1;

    private final byte kind;
    private final BlockPos pos;
    @Nullable
    private final UUID entityId;

    private TileOrEntityTarget(byte kind, BlockPos pos, @Nullable UUID entityId) {
        this.kind = kind;
        this.pos = pos;
        this.entityId = entityId;
    }

    public static TileOrEntityTarget of(BlockEntity blockEntity) {
        return new TileOrEntityTarget(BLOCK, blockEntity.getBlockPos(), null);
    }

    public static TileOrEntityTarget of(BlockPos pos) {
        return new TileOrEntityTarget(BLOCK, pos, null);
    }

    public static TileOrEntityTarget of(Entity entity) {
        return new TileOrEntityTarget(ENTITY, entity.blockPosition(), entity.getUUID());
    }

    public static TileOrEntityTarget read(FriendlyByteBuf buf) {
        byte kind = buf.readByte();
        BlockPos pos = buf.readBlockPos();
        UUID id = kind == ENTITY ? buf.readUUID() : null;
        return new TileOrEntityTarget(kind, pos, id);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(kind);
        buf.writeBlockPos(pos);
        if (kind == ENTITY && entityId != null) {
            buf.writeUUID(entityId);
        }
    }

    public boolean isEntity() {
        return kind == ENTITY;
    }

    public BlockPos pos() {
        return pos;
    }

    @Nullable
    public UUID entityId() {
        return entityId;
    }

    /** The block entity at the target, seeing through a block that delegates to one. */
    @Nullable
    public BlockEntity findTileOrContainedTile(Level level) {
        if (kind != BLOCK) return null;
        if (!level.isLoaded(pos)) return null;
        return level.getBlockEntity(pos);
    }

    @Nullable
    public Entity findEntity(Level level) {
        if (kind != ENTITY || entityId == null) return null;
        return level.getEntity(entityId);
    }

    @Override
    public String toString() {
        return kind == ENTITY ? "entity[" + entityId + "@" + pos + "]" : "block[" + pos + "]";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof TileOrEntityTarget other)) return false;
        return kind == other.kind && pos.equals(other.pos)
                && java.util.Objects.equals(entityId, other.entityId);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(kind, pos, entityId);
    }
}
