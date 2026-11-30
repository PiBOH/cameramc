package net.mehvahdjukaar.vista;

import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.platform.VistaPlatStuffImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Platform hooks, common side: no client types may be referenced here because a
 * dedicated server links this class.
 *
 * <p>The build used to split these between loaders; with a single Fabric module
 * the body is the implementation, and this class stays as the stable name the
 * rest of the code calls into.
 */
public class VistaPlatStuff {

    public static void tickEnergy(TVBlockEntity tv) {
        VistaPlatStuffImpl.tickEnergy(tv);
    }

    public static void invalidateBlockCapabilities(Level level, BlockPos pos) {
        VistaPlatStuffImpl.invalidateBlockCapabilities(level, pos);
    }
}
