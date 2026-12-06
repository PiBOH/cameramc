package net.mehvahdjukaar.vista.client.renderer;

import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.chunk_tracking.ClientPinnedChunksManager;
import net.mehvahdjukaar.vista.common.chunk_tracking.ExtraChunkViewData;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.Set;

public class VistaChunksDebugRenderer implements DebugRenderer.SimpleDebugRenderer {

    public static final VistaChunksDebugRenderer INSTANCE = new VistaChunksDebugRenderer();

    private static final int SCAN_RADIUS = 32;

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess access,
                           Frustum frustum, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!ClientConfigs.rendersDebug()) return;

        ClientChunkCache chunkSource = mc.level.getChunkSource();
        Map<Long, LevelChunk> pinned = ClientPinnedChunksManager.view();
        int pcx = (int) Math.floor(camX) >> 4;
        int pcz = (int) Math.floor(camZ) >> 4;
        int viewDist = mc.options.renderDistance().get();

        MinecraftServer server = PlatHelper.getCurrentServer();
        ServerLevel sl = (server != null) ? server.getLevel(mc.level.dimension()) : null;

        double slabTop = Math.floor(camY) - 1;
        double slabBottom = slabTop - 5;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                int cx = pcx + dx;
                int cz = pcz + dz;

                boolean serverHas = sl != null && sl.getChunkSource().hasChunk(cx, cz);
                boolean clientHas = chunkSource.getChunk(cx, cz, ChunkStatus.FULL, false) != null;

                if (serverHas) {
                    chunkBox(cx, cz, slabBottom - 1, slabBottom, 0.1f, 0.1f, 0.8f, 0.6f);
                }
                if (clientHas) {
                    chunkBox(cx, cz, slabBottom, slabBottom + 1, 0.25f, 0.55f, 0.9f, 0.7f);
                }
            }
        }

        ExtraChunkViewData zoneData = VistaModClient.CLIENT_EXTRA_CHUNK_VIEW_DATA;
        if (zoneData.getZones().isEmpty()) return;

        for (ExtraChunkViewData.Zone zone : zoneData.getZones()) {
            ChunkPos c = zone.center();
            double wx = c.getMinBlockX() + 8;
            double wz = c.getMinBlockZ() + 8;
            Gizmos.cuboid(new AABB(
                            wx - 1, slabBottom, wz - 1,
                            wx + 1, slabBottom + 12, wz + 1),
                    GizmoStyle.stroke(ARGB.color((int) (1f * 255), 255, 135, 0)));
        }

        Set<ChunkPos> allZone = zoneData.getAllChunks();
        for (ChunkPos pos : allZone) {
            if (Math.abs(pos.x() - pcx) > SCAN_RADIUS || Math.abs(pos.z() - pcz) > SCAN_RADIUS) continue;

            boolean hasPinned = pinned.containsKey(pos.pack());
            boolean inView = Math.abs(pos.x() - pcx) <= viewDist && Math.abs(pos.z() - pcz) <= viewDist;

            float r, g, b;
            if (!hasPinned && !inView) {
                r = 1f;
                g = 0.2f;
                b = 0.2f;   // RED: missing
            } else if (hasPinned && inView) {
                r = 1f;
                g = 0.87f;
                b = 0f;     // YELLOW: pinned + normal view
            } else if (hasPinned) {
                r = 0.2f;
                g = 1f;
                b = 0.35f;   // LIME: pinned outside view
            } else {
                r = 0f;
                g = 0.87f;
                b = 1f;     // CYAN: normal view
            }
            // taller slab, slightly inset
            chunkBox(pos.x(), pos.z(), slabTop, slabTop + 5, r, g, b, 1f);
        }
    }

    private static void chunkBox(int cx, int cz,
                                 double yMin, double yMax,
                                 float r, float g, float b, float a) {
        double x0 = cx * 16.0 + 0.1;
        double z0 = cz * 16.0 + 0.1;
        double x1 = x0 + 15.8;
        double z1 = z0 + 15.8;
        Gizmos.cuboid(new AABB(x0, yMin, z0, x1, yMax, z1),
                GizmoStyle.stroke(ARGB.color((int) (a * 255),
                        (int) (r * 255), (int) (g * 255), (int) (b * 255))));
    }
}
