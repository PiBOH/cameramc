package net.mehvahdjukaar.vista.client.renderer;

import net.mehvahdjukaar.moonlight.api.misc.RollingBuffer;
import net.mehvahdjukaar.vista.client.AdaptiveUpdateScheduler;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class ScreenDebugText {

    private static final Map<UUID, RollingBuffer<Long>> UPDATE_TIMES = new HashMap<>();

    public static void recordUpdate(UUID id) {
        if (!ClientConfigs.rendersDebug()) return;
        UPDATE_TIMES.computeIfAbsent(id, k -> new RollingBuffer<>(20)).push(System.nanoTime());
    }

    public static void clear() {
        UPDATE_TIMES.clear();
    }

    //worldPos is just in front of the screen, the lines stack downwards from it
    public static void draw(UUID id, AdaptiveUpdateScheduler<?> scheduler, Vec3 worldPos, String... extraLines) {
        RollingBuffer<Long> updateTimes = UPDATE_TIMES.get(id);
        if (updateTimes == null) return;

        List<String> lines = new ArrayList<>();
        double intervalMs = averageIntervalMs(updateTimes);
        lines.add(String.format("up fps %.1f", intervalMs == 0 ? 0 : 1000 / intervalMs));
        lines.add(String.format("up time %.3f ms", scheduler.getAverageUpdateMsPerFrame()));

        for (String l : extraLines) {
            if (l != null) lines.add(l);
        }

        double y = 0;
        for (String line : lines) {
            Gizmos.billboardText(line, worldPos.add(0, y, 0), TextGizmo.Style.whiteAndCentered());
            y -= 0.25;
        }
    }

    private static double averageIntervalMs(RollingBuffer<Long> times) {
        int size = times.size();
        if (size < 2) return 0;

        long totalDiff = 0;
        for (int i = 1; i < size; i++) {
            totalDiff += times.get(i) - times.get(i - 1);
        }
        return totalDiff / (size - 1d) / 1_000_000.0;
    }


}
