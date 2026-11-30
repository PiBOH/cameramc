package net.mehvahdjukaar.vista.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Registers each payload for the direction it travels in and sends it.
 * Replacements for the little bit of Moonlight's networking the mod used.
 */
public final class VistaNetwork {

    private static final List<Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message>> CLIENT_BOUND = new ArrayList<>();
    private static final List<Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message>> SERVER_BOUND = new ArrayList<>();

    private VistaNetwork() {
    }

    public interface RegisterMessages {
        void registerBidirectional(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec);

        void registerServerBound(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec);

        void registerClientBound(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec);
    }

    /** Records the payloads; the actual registration happens in {@link #init()}. */
    public static void addNetworkRegistration(Consumer<RegisterMessages> listener, int protocolVersion) {
        listener.accept(new RegisterMessages() {
            @Override
            public void registerBidirectional(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec) {
                CLIENT_BOUND.add(codec);
                SERVER_BOUND.add(codec);
            }

            @Override
            public void registerServerBound(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec) {
                SERVER_BOUND.add(codec);
            }

            @Override
            public void registerClientBound(Message.TypeAndCodec<RegistryFriendlyByteBuf, ? extends Message> codec) {
                CLIENT_BOUND.add(codec);
            }
        });
    }

    /** Must run from the mod initializer, on both sides. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void init() {
        for (var codec : CLIENT_BOUND) {
            PayloadTypeRegistry.playS2C().register((net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type) codec.type(),
                    (net.minecraft.network.codec.StreamCodec) codec);
            ServerPlayNetworking.registerGlobalReceiver((net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type) codec.type(),
                    (payload, context) -> {
                        Message message = (Message) payload;
                        context.server().execute(() -> message.handle(new ServerContext(context.player())));
                    });
        }
        for (var codec : SERVER_BOUND) {
            PayloadTypeRegistry.playC2S().register((net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type) codec.type(),
                    (net.minecraft.network.codec.StreamCodec) codec);
            ClientPlayNetworking.registerGlobalReceiver((net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type) codec.type(),
                    (payload, context) -> {
                        Message message = (Message) payload;
                        context.client().execute(() -> message.handle(new ClientContext()));
                    });
        }
    }

    // ---------------------------------------------------------------- sending

    public static void sendToServer(Message message) {
        ClientPlayNetworking.send(message);
    }

    public static void sendToClientPlayer(ServerPlayer player, Message message) {
        ServerPlayNetworking.send(player, message);
    }

    /** Sends to every player who can see the given block position, from the server. */
    public static void sendToAllClientPlayersInDefaultRange(ServerLevel level, Vec3 pos, Message message) {
        ChunkPos center = new ChunkPos(net.minecraft.core.BlockPos.containing(pos));
        for (ServerPlayer player : PlayerLookup.tracking(level, center)) {
            ServerPlayNetworking.send(player, message);
        }
    }

    private record ServerContext(ServerPlayer player) implements Message.Context {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public boolean isClient() {
            return false;
        }
    }

    private record ClientContext() implements Message.Context {
        @Override
        public Player getPlayer() {
            return Minecraft.getInstance().player;
        }

        @Override
        public boolean isClient() {
            return true;
        }
    }
}
