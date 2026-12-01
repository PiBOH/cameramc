package net.mehvahdjukaar.vista.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * UUID storage for {@link CompoundTag}.
 * <p>
 * 1.21.11 dropped {@code putUUID}/{@code getUUID}/{@code hasUUID} from the tag
 * classes, so the four-int array form vanilla used to write is kept here.
 */
public final class NbtUtils {

    private static final int[] EMPTY = new int[0];

    private NbtUtils() {
    }

    public static void putUUID(CompoundTag tag, String key, @Nullable UUID id) {
        if (id == null) {
            tag.remove(key);
            return;
        }
        long most = id.getMostSignificantBits();
        long least = id.getLeastSignificantBits();
        tag.putIntArray(key, new int[]{
                (int) (most >> 32), (int) most,
                (int) (least >> 32), (int) least});
    }

    public static void putUUID(ValueOutput out, String key, @Nullable UUID id) {
        if (id == null) {
            out.discard(key);
            return;
        }
        long most = id.getMostSignificantBits();
        long least = id.getLeastSignificantBits();
        out.putIntArray(key, new int[]{
                (int) (most >> 32), (int) most,
                (int) (least >> 32), (int) least});
    }

    @Nullable
    public static UUID getUUID(ValueInput in, String key) {
        int[] value = in.getIntArray(key).orElse(EMPTY);
        if (value.length != 4) return null;
        long most = ((long) value[0] << 32) | (value[1] & 0xFFFFFFFFL);
        long least = ((long) value[2] << 32) | (value[3] & 0xFFFFFFFFL);
        return new UUID(most, least);
    }

    @Nullable
    public static UUID getUUID(CompoundTag tag, String key) {
        int[] value = tag.getIntArray(key).orElse(EMPTY);
        if (value.length != 4) return null;
        long most = ((long) value[0] << 32) | (value[1] & 0xFFFFFFFFL);
        long least = ((long) value[2] << 32) | (value[3] & 0xFFFFFFFFL);
        return new UUID(most, least);
    }

    public static boolean hasUUID(CompoundTag tag, String key) {
        return tag.getIntArray(key).map(v -> v.length == 4).orElse(false);
    }
}
