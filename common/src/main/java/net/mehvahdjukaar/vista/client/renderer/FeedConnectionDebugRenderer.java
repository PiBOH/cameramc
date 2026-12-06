package net.mehvahdjukaar.vista.client.renderer;

import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.vista.common.broadcast.BroadcastManager;
import net.mehvahdjukaar.vista.common.broadcast.IBroadcastLocation;
import net.mehvahdjukaar.vista.common.broadcast.LevelBEBroadcastLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ARGB;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class FeedConnectionDebugRenderer implements DebugRenderer.SimpleDebugRenderer {

    public static final FeedConnectionDebugRenderer INSTANCE = new FeedConnectionDebugRenderer();

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess access,
                           Frustum frustum, float partialTick) {

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        renderAll(level, level, 0.9f, 0.9f, 0.1f, 0);

        MinecraftServer server = PlatHelper.getCurrentServer();
        if (server != null) {
            Level serverLevel = server.getLevel(level.dimension());
            if (serverLevel != null) {
                renderAll(serverLevel, level, 0.1f, 0.9f, 0.4f, 0.1f);
            }
        }
    }

    private void renderAll(Level l, ClientLevel level, float red, float green, float blue, float offset) {
        BroadcastManager manager = BroadcastManager.getInstance(l);
        if (manager == null) return;

        for (var p : manager.getAll()) {

            IBroadcastLocation loc = p.getValue();
            GlobalPos from;
            //TODO: render others too
            if (loc instanceof LevelBEBroadcastLocation beLoc) {
                from = beLoc.globalPos();
            } else {
                continue;
            }
            UUID feedId = p.getKey();
            if (from.dimension() == level.dimension()) {
                BlockPos pos = from.pos();
                this.highlightPosition(pos, 0.02 + 0 + offset, red, green, blue);

                int j = ARGB.color(255,
                        (int) (red * 255),
                        (int) (green * 255),
                        (int) (blue * 255));
                Gizmos.billboardText(String.valueOf(feedId.getLeastSignificantBits()),
                        new Vec3((double) pos.getX() + (double) 0.5F,
                                (double) pos.getY() + (double) 1.25F + (offset * 4),
                                (double) pos.getZ() + (double) 0.5F),
                        TextGizmo.Style.forColorAndCentered(j));

                UUID feedProv = manager.getIdOfFeedAt(loc);
                if (feedProv != null) {
                    j = feedProv.equals(feedId) ? j : 0xffff0000;
                    Gizmos.billboardText(String.valueOf(feedId.getLeastSignificantBits()),
                            new Vec3((double) pos.getX() + (double) 0.5F,
                                    (double) pos.getY() + (double) 1.25F + (offset * 4 + 0.2),
                                    (double) pos.getZ() + (double) 0.5F),
                            TextGizmo.Style.forColorAndCentered(j));
                }

            }
        }
    }

    private void highlightPosition(BlockPos pos, double bias, float red, float green, float blue) {
        double x = pos.getX() - 2.0F * bias;
        double y = pos.getY() - 2.0F * bias;
        double z = pos.getZ() - 2.0F * bias;
        double x1 = x + 1.0F + 4.0F * bias;
        double y1 = y + 1.0F + 4.0F * bias;
        double z1 = z + 1.0F + 4.0F * bias;
        int color = ARGB.color((int) (0.4F * 255),
                (int) (red * 255), (int) (green * 255), (int) (blue * 255));
        Gizmos.cuboid(new AABB(x, y, z, x1, y1, z1), GizmoStyle.stroke(color));
    }
}
