package net.mehvahdjukaar.vista.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.function.Function;

/**
 * A packet that carries itself over the vanilla payload system: it owns its
 * codec, its type and what to do when it arrives.
 */
public interface Message extends CustomPacketPayload {

    /** Writes the body; the header is handled by the payload system. */
    void write(RegistryFriendlyByteBuf buf);

    /** Runs on the thread that owns the receiving side. */
    void handle(Context context);

    interface Context {
        Player getPlayer();

        boolean isClient();
    }

    interface TypeAndCodec<B extends FriendlyByteBuf, T extends Message> extends StreamCodec<B, T> {
        CustomPacketPayload.Type<T> type();
    }

    static <T extends Message> TypeAndCodec<RegistryFriendlyByteBuf, T> makeType(
            ResourceLocation id, Function<FriendlyByteBuf, T> decoder) {
        CustomPacketPayload.Type<T> type = new CustomPacketPayload.Type<>(id);
        return new TypeAndCodec<>() {
            @Override
            public CustomPacketPayload.Type<T> type() {
                return type;
            }

            @Override
            public T decode(RegistryFriendlyByteBuf buf) {
                return decoder.apply(buf);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, T message) {
                message.write(buf);
            }
        };
    }
}
