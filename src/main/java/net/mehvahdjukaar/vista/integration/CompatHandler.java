package net.mehvahdjukaar.vista.integration;

import net.mehvahdjukaar.vista.platform.Registrar;

/**
 * Optional mod integrations.
 *
 * <p>The port depends on the Fabric API at most, so no other mod's classes may
 * be referenced from this tree: every flag is false and every hook is a no-op.
 * Keeping the flags here means the rest of the code does not need to know that
 * the integrations were removed, and re-adding one later is a single class.
 */
public final class CompatHandler {

    public static final boolean EXPOSURE = false;
    public static final boolean DISTANT_HORIZONS = false;
    public static final boolean COMPUTER_CRAFT = false;
    public static final boolean SUPPLEMENTARIES = false;
    public static final boolean IRIS = false;
    public static final boolean SODIUM = false;
    public static final boolean ENTITYCULLING = false;
    public static final boolean ALEX_CAVES = false;
    public static final boolean FLASHBACK = false;
    public static final boolean VEIL = false;
    public static final boolean VEIL_BONK = false;
    public static final boolean IRIS_BONK = false;
    public static final boolean VAMPIRISM = false;
    public static final boolean SUPERNATURAL = false;
    public static final boolean CREATE = false;
    public static final boolean JOY_OF_PAINTING = false;
    public static final boolean REFURBISHED_FURNITURE = false;
    public static final boolean CAMERA_MOD = false;
    public static final boolean WATERMEDIA = false;

    private CompatHandler() {
    }

    public static void init() {
    }

    public static void addItemsToTabs(Registrar.ItemToTabEvent event) {
    }

    public static Runnable decorateRenderer(Runnable runTask) {
        return runTask;
    }
}
