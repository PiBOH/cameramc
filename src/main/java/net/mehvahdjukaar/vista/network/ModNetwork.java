package net.mehvahdjukaar.vista.network;

import net.mehvahdjukaar.vista.network.VistaNetwork;

public class ModNetwork {

    public static void init() {
        VistaNetwork.addNetworkRegistration(ModNetwork::registerMessages, 2);
    }

    private static void registerMessages(VistaNetwork.RegisterMessagesEvent event) {
        event.registerBidirectional(SyncViewFinderPacket.CODEC);
        event.registerServerBound(ServerBoundSyncWaveGatePacket.CODEC);
        event.registerClientBound(ClientBoundControlViewFinderPacket.CODEC);
        event.registerClientBound(ClientBoundSyncExtraChunksPacket.CODEC);
    }
}
