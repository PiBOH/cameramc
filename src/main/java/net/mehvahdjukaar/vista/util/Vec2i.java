package net.mehvahdjukaar.vista.util;

import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Two integer components. Replaces the vector type the mod used to import. */
public record Vec2i(int x, int y) {

    public static final Vec2i ZERO = new Vec2i(0, 0);
    public static final Vec2i ONE = new Vec2i(1, 1);

    public static final Codec<Vec2i> CODEC = Codec.INT.listOf().comapFlatMap(
            list -> list.size() == 2
                    ? com.mojang.serialization.DataResult.success(new Vec2i(list.get(0), list.get(1)))
                    : com.mojang.serialization.DataResult.error(() -> "Expected two integers"),
            vec -> java.util.List.of(vec.x, vec.y));

    public static final StreamCodec<FriendlyByteBuf, Vec2i> STREAM_CODEC =
            StreamCodec.of((buf, vec) -> {
                buf.writeVarInt(vec.x);
                buf.writeVarInt(vec.y);
            }, buf -> new Vec2i(buf.readVarInt(), buf.readVarInt()));

    public Vec2i add(Vec2i other) {
        return new Vec2i(x + other.x, y + other.y);
    }

    public Vec2i add(int dx, int dy) {
        return new Vec2i(x + dx, y + dy);
    }

    public Vec2i subtract(Vec2i other) {
        return new Vec2i(x - other.x, y - other.y);
    }

    public Vec2i scale(int factor) {
        return new Vec2i(x * factor, y * factor);
    }

    public int lengthSquared() {
        return x * x + y * y;
    }

    public Vec2i max(Vec2i other) {
        return new Vec2i(Math.max(x, other.x), Math.max(y, other.y));
    }

    public Vec2i min(Vec2i other) {
        return new Vec2i(Math.min(x, other.x), Math.min(y, other.y));
    }

    public int area() {
        return x * y;
    }

    public boolean isZero() {
        return x == 0 && y == 0;
    }

    public float aspectRatio() {
        return y == 0 ? 0 : (float) x / y;
    }
}
