package net.mehvahdjukaar.vista.common.cassette;

import net.mehvahdjukaar.vista.client.video_source.IVideoSource;
import net.mehvahdjukaar.vista.common.broadcast.BroadcastManager;
import net.mehvahdjukaar.vista.common.broadcast.IBroadcastLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public interface IBroadcastSource {

    default void ensureLinked(Level level, IBroadcastLocation location) {
        if (level instanceof ServerLevel sl) {
            whenBroadcastDataAvailable(sl, () -> BroadcastManager.getInstance(sl)
                    .linkFeed(this.getBroadcastUUID(), location));
        }
    }

    default void removeLink(Level level) {
        if (level instanceof ServerLevel sl) {
            whenBroadcastDataAvailable(sl, () -> BroadcastManager.getInstance(sl)
                    .unlinkFeed(this.getBroadcastUUID()));
        }
    }

    // called on the server thread, the manager is always ready by then
    private static void whenBroadcastDataAvailable(ServerLevel level, Runnable task) {
        task.run();
    }

    UUID getBroadcastUUID();

    @Nullable IVideoSource getBroadcastVideo();

}
