package net.mehvahdjukaar.vista.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Collection;
import java.util.function.Consumer;

/**
 * Platform queries and hooks, backed only by Fabric Loader and Fabric API.
 * Replaces what the mod used to take from Moonlight's VistaPlatform.
 */
public final class VistaPlatform {

    private static MinecraftServer currentServer;

    private VistaPlatform() {
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> currentServer = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
    }

    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    /** The physical side this game instance runs on. */
    public static PhysicalSide side() {
        return new PhysicalSide(isClient());
    }

    /** The mod loader this build runs on, which is always Fabric here. */
    public static Loader platform() {
        return new Loader();
    }

    /** Same as {@link #platform()}, kept for the call sites the port inherited. */
    public static Loader getPlatform() {
        return platform();
    }

    public record PhysicalSide(boolean isClient) {
        public boolean isDedicatedServer() {
            return !isClient;
        }
    }

    public record Loader() {
        public boolean isFabric() {
            return true;
        }

        public String name() {
            return "fabric";
        }
    }

    public static boolean isDev() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    public static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static boolean isAnyModLoaded(String... modIds) {
        for (String id : modIds) {
            if (isModLoaded(id)) return true;
        }
        return false;
    }

    @Nullable
    public static String getModVersion(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse(null);
    }

    @Nullable
    public static MinecraftServer getCurrentServer() {
        return currentServer;
    }

    public static Path getGamePath() {
        return FabricLoader.getInstance().getGameDir();
    }

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir();
    }

    /**
     * Runs the given task once the game reaches its common setup stage (server start),
     * which is the only stage where registry-backed content is guaranteed to be ready.
     */
    public static void addCommonSetup(Runnable task) {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> task.run());
    }

    /**
     * Fabric API has no "common reload" hook; data reloads are exposed per listener instead.
     * Kept so content that used to register itself here stays readable.
     */
    public static void addReloadableCommonSetup(Consumer<Object> task) {
        // no-op: the reload listeners this used to feed are registered explicitly now
    }

    public static Collection<String> getLoadedModIds() {
        return FabricLoader.getInstance().getAllMods().stream()
                .map(c -> c.getMetadata().getId())
                .toList();
    }
}
