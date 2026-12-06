package net.mehvahdjukaar.vista.integration;

import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.mehvahdjukaar.moonlight.api.platform.configs.ConfigBuilder;
import net.mehvahdjukaar.vista.VistaMod;

/**
 * 26.x has no builds of the optional integrations, so none of them is wired up
 * here: the flags stay because the code that used to branch on them still reads
 * them, and every branch with a hard reference was removed with its mod.
 */
public class CompatHandler {

    public static final boolean EXPOSURE = PlatHelper.isModLoaded("exposure");
    public static final boolean DISTANT_HORIZONS = PlatHelper.isModLoaded("distanthorizons");
    public static final boolean COMPUTER_CRAFT = PlatHelper.isModLoaded("computercraft");
    public static final boolean SUPPLEMENTARIES = PlatHelper.isModLoaded("supplementaries");
    public static final boolean IRIS = PlatHelper.isModLoaded("iris") || PlatHelper.isModLoaded("oculus");
    public static final boolean SODIUM = PlatHelper.isModLoaded("sodium") || PlatHelper.isModLoaded("embeddium");
    public static final boolean ENTITYCULLING = PlatHelper.isModLoaded("entityculling");
    public static final boolean ALEX_CAVES = PlatHelper.isModLoaded("alexs-caves");
    public static final boolean FLASHBACK = PlatHelper.isModLoaded("flashback");
    public static final boolean VEIL = PlatHelper.isModLoaded("veil");
    public static final boolean VEIL_BONK = PlatHelper.isModLoaded("veil_bonk");
    public static final boolean IRIS_BONK = PlatHelper.isModLoaded("iris_bonk");
    public static final boolean VAMPIRISM = PlatHelper.isModLoaded("vampirism");
    public static final boolean SUPERNATURAL = PlatHelper.isModLoaded("supernatural");
    public static final boolean CREATE = PlatHelper.isModLoaded("create");
    public static final boolean JOY_OF_PAINTING = PlatHelper.isModLoaded("xercapaint");
    public static final boolean REFURBISHED_FURNITURE = PlatHelper.isModLoaded("refurbished_furniture");
    public static final boolean CAMERA_MOD = PlatHelper.isModLoaded("camera");
    public static final boolean WATERMEDIA = PlatHelper.isModLoaded("watermedia");

    public static void init() {
        //nothing to wire: no optional integration has a 26.x build
    }

    public static void addItemsToTabs(RegHelper.ItemToTabEvent event) {
    }

    public static void addConfigs(ConfigBuilder builder) {
    }

    public static Runnable decorateRenderer(Runnable runTask) {
        return runTask;
    }
}
