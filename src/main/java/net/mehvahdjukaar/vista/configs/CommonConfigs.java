package net.mehvahdjukaar.vista.configs;

import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.mehvahdjukaar.vista.platform.config.VistaConfig;
import net.minecraft.server.level.ServerLevel;

import java.util.function.Supplier;

public class CommonConfigs {

    /** The config file this class owns: {@code config/vista-common.json}. */
    public static final VistaConfig SPEC = VistaConfig.create(VistaMod.MOD_ID, "common");

    public static final Supplier<Integer> TV_MAX_CONNECTED_TV_SIZE = SPEC.integer(
            "television.max_connected_size", 8, 1, 24);
    public static final Supplier<Boolean> TV_SQUARE_ASPECT_RATIO = SPEC.bool(
            "television.square_aspect_ratio", true);
    public static final Supplier<Boolean> TV_SNEAK_TO_EJECT = SPEC.bool(
            "television.sneak_to_eject", false);
    public static final Supplier<Boolean> TV_CONSUME_ENERGY = SPEC.bool(
            "television.consume_energy", false);
    public static final Supplier<Integer> TV_ENERGY_CONSUMPTION_RATE = SPEC.integer(
            "television.energy_consumption_rate", 20, 1, 10000);
    public static final Supplier<Boolean> TV_USE_FURNITURE_ELECTRICITY = SPEC.bool(
            "television.use_furniture_electricity", false);

    public static final Supplier<Boolean> PICTURE_TAPE_ENABLED = SPEC.bool(
            "picture_tape.enabled", true);
    public static final Supplier<Integer> PICTURE_TAPE_MAX_ENTRIES = SPEC.integer(
            "picture_tape.max_entries", 32, 1, 256);

    public static final Supplier<Boolean> MIRROR_ENABLED = SPEC.bool(
            "mirror.enabled", true);
    public static final Supplier<Integer> MAX_CONNECTED_MIRROR_SIZE = SPEC.integer(
            "mirror.max_connected_size", 8, 1, 24);
    public static final Supplier<Boolean> MIRROR_SQUARE_ASPECT_RATIO = SPEC.bool(
            "mirror.square_aspect_ratio", true);
    public static final Supplier<MirrorPlacement> MIRROR_PLACEMENT = SPEC.enumValue(
            "mirror.placement", MirrorPlacement.class, MirrorPlacement.BOTH);

    public static final Supplier<Boolean> WAVE_GATE_ENABLED = SPEC.bool(
            "wave_gate.enabled", true);
    public static final Supplier<Boolean> WAVE_GATE_CRAFTABLE = SPEC.bool(
            "wave_gate.craftable", false);

    public static final Supplier<ViewFinderInteraction> VIEW_FINDER_INTERACTION = SPEC.enumValue(
            "view_finder.interaction", ViewFinderInteraction.class, ViewFinderInteraction.GUI);
    public static final Supplier<Integer> SEND_CHUNKS_VIEWED_BY_VIEW_FINDER = SPEC.integer(
            "view_finder.send_viewed_chunks", 4, 0, 16);
    public static final Supplier<Boolean> LOAD_CHUNKS_VIEWED_BY_VIEW_FINDER = SPEC.bool(
            "view_finder.load_viewed_chunks", false);

    public static final Supplier<Boolean> CREEPER_DROP = SPEC.bool(
            "drops.creeper_drop", true);
    public static final Supplier<Boolean> CHEST_DROP = SPEC.bool(
            "drops.chest_drop", true);

    /**
     * Loads the file. Called once from the mod initializer, after every setting
     * above has been declared.
     */
    public static void init() {
        VistaConfig.forceLoadAll();
    }

    public static boolean isTvElectricityEnabled() {
        return CompatHandler.REFURBISHED_FURNITURE && TV_USE_FURNITURE_ELECTRICITY.get();
    }

    public static boolean doesTvConsumeForgeEnergy() {
        return TV_CONSUME_ENERGY.get() && !isTvElectricityEnabled();
    }

    public static boolean doesTvNeedExternalPower() {
        return isTvElectricityEnabled() || TV_CONSUME_ENERGY.get();
    }

    public static boolean isMirrorEnabled() {
        return MIRROR_ENABLED.get();
    }

    public static boolean isViewFinderGuiEnabled() {
        return VIEW_FINDER_INTERACTION.get() == ViewFinderInteraction.GUI;
    }

    public static boolean isPictureTapeEnabled() {
        return PICTURE_TAPE_ENABLED.get();
    }

    public static boolean isWaveGateOn() {
        return WAVE_GATE_ENABLED.get();
    }

    public static boolean isWaveGateCraftable() {
        if (!WAVE_GATE_ENABLED.get()) return false;
        if (CompatHandler.COMPUTER_CRAFT) return true;
        return WAVE_GATE_CRAFTABLE.get();
    }

    public static int distanceFromTvForServerToLoadViewFinders(ServerLevel level) {
        return level.getServer().getPlayerList().getViewDistance();
    }

    public enum MirrorPlacement {
        NEAR,
        FAR,
        BOTH
    }

    public enum ViewFinderInteraction {
        GUI,
        // old behavior: no screen, direct look-through and item-based lens insertion
        LEGACY
    }
}
