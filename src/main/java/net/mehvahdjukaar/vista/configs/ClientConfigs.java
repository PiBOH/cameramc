package net.mehvahdjukaar.vista.configs;

import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.client.textures.ScalingMode;
import net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorTextureManager;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.mehvahdjukaar.vista.platform.config.VistaConfig;

import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public class ClientConfigs {

    /** The config file this class owns: {@code config/vista-client.json}. */
    public static final VistaConfig SPEC = VistaConfig.create(VistaMod.MOD_ID, "client");

    // ------------------------------------------------------------------ mirror

    public static final Supplier<Integer> MIRROR_RENDER_DISTANCE = SPEC.integer(
            "mirror.render_distance", 64, 1, 2048);
    public static final Supplier<Integer> MIRROR_RESOLUTION_SCALE = SPEC.integer(
            "mirror.resolution_scale", 8, 1, 32);
    public static final Supplier<MirrorUpdateMode> MIRROR_UPDATE_MODE = SPEC.enumValue(
            "mirror.update_mode", MirrorUpdateMode.class, MirrorUpdateMode.RENDER_TICK_END);
    public static final Supplier<Double> MIRROR_MAX_UPDATE_FPS = SPEC.number(
            "mirror.max_update_fps", 60.0, 1, 240);
    public static final Supplier<Double> MIRROR_MIN_UPDATE_FPS = SPEC.number(
            "mirror.min_update_fps", 10.0, 1, 240);
    public static final Supplier<Double> MIRROR_IDLE_UPDATE_FPS = SPEC.number(
            "mirror.idle_update_fps", 10.0, 1, 240);
    public static final Supplier<Double> MIRROR_THROTTLING_UPDATE_MS = SPEC.number(
            "mirror.throttling_update_ms", 6.0, 0, 1000000);
    public static final Supplier<Boolean> MIRROR_SMOOTH = SPEC.bool(
            "mirror.smooth_reflection", false);
    public static final Supplier<MirrorRecursionMode> MIRROR_RECURSION_MODE = SPEC.enumValue(
            "mirror.recursion.mode", MirrorRecursionMode.class, MirrorRecursionMode.RECURSIVE);
    public static final Supplier<Integer> MIRROR_MAX_RECURSION_DEPTH = SPEC.integer(
            "mirror.recursion.max_depth", 1, 0, 8);
    public static final Supplier<Double> MIRROR_RECURSION_RES_DIVIDER = SPEC.number(
            "mirror.recursion.resolution_divider", 2.0, 1.0, 16.0);
    public static final Supplier<Double> MIRROR_RECURSION_DIST_DIVIDER = SPEC.number(
            "mirror.recursion.distance_divider", 2.0, 1.0, 16.0);

    // -------------------------------------------------------------- television

    public static final Supplier<Integer> RENDER_DISTANCE = SPEC.integer(
            "television.render_distance", 64, 1, 2048);
    public static final Supplier<Boolean> SCREEN_EFFECTS = SPEC.bool(
            "television.screen_effects", true);
    public static final Supplier<Float> PIXEL_DENSITY = SPEC.decimal(
            "television.pixel_density", 1.37f, 0.1f, 10);
    public static final Supplier<Boolean> SCALE_PIXELS = SPEC.bool(
            "television.constant_pixel_density", true);
    public static final Supplier<Float> VIGNETTE = SPEC.decimal(
            "television.vignette", 1f, 0f, 1f);
    public static final Supplier<Boolean> TURN_OFF_EFFECTS = SPEC.bool(
            "television.turn_off_animation", true);

    // --------------------------------------------------------------- live feed

    public static final Supplier<Double> MAX_UPDATE_FPS = SPEC.number(
            "television.live_feed.max_update_fps", 10.0, 1, 60);
    public static final Supplier<Double> MIN_UPDATE_FPS = SPEC.number(
            "television.live_feed.min_update_fps", 4.0, 1, 60);
    public static final Supplier<Double> THROTTLING_UPDATE_MS = SPEC.number(
            "television.live_feed.throttling_update_ms", 16.66, 0, 1000000);
    public static final Supplier<Double> UPDATE_DISTANCE = SPEC.number(
            "television.live_feed.update_distance", 24, 1, 512);
    public static final Supplier<Integer> LIVE_FEED_RESOLUTION_SCALE = SPEC.integer(
            "television.live_feed.resolution_scale", 8, 1, 32);
    public static final Supplier<Boolean> RENDER_DEBUG = SPEC.bool(
            "television.live_feed.render_debug", false);
    public static final Supplier<LinkedFeedDisplayMode> LINKED_FEED_DISPLAY_MODE = SPEC.enumValue(
            "television.live_feed.linked_feed_display_mode", LinkedFeedDisplayMode.class,
            LinkedFeedDisplayMode.CIPHERED);

    // ------------------------------------------------------------ picture tape

    public static final Supplier<ScalingMode> PICTURE_TAPE_SCALING_MODE = SPEC.enumValue(
            "picture_tape.scaling_mode", ScalingMode.class, ScalingMode.COVER);

    // --------------------------------------------------------------- wave gate

    public static final Supplier<EngineMode> VIDEO_ENGINE = SPEC.enumValue(
            "wave_gate.media_engine", EngineMode.class, EngineMode.TRY_FFMPEG_FIRST_THEN_VLC);
    public static final Supplier<Boolean> ENABLE_FFMPEG = SPEC.bool(
            "wave_gate.ffmpeg_enabled", true);
    public static final Supplier<Integer> WEB_RESOLUTION_SCALE = SPEC.integer(
            "wave_gate.resolution_scale", 8, 1, 32);
    public static final Supplier<ScalingMode> SCALING_MODE = SPEC.enumValue(
            "wave_gate.scaling_mode", ScalingMode.class, ScalingMode.COVER);
    public static final Supplier<Boolean> BILINEAR = SPEC.bool(
            "wave_gate.bilinear_sampling", false);
    public static final Supplier<AudioMode> AUDIO_MODE = SPEC.enumValue(
            "wave_gate.audio_mode", AudioMode.class, AudioMode.REQUIRE_SPEAKER);
    public static final Supplier<Double> AUDIO_VOLUME = SPEC.number(
            "wave_gate.audio_volume", 1.0, 0.0, 1.0);
    public static final Supplier<List<String>> SAFE_URLS = SPEC.stringList(
            "wave_gate.safe_urls", List.of());

    // ----------------------------------------------------------------- general

    public static final Supplier<Boolean> NO_IRIS_WARN = SPEC.bool(
            "general.iris_warn_screen_off", false);
    public static final Supplier<Boolean> NO_VEIL_WARN = SPEC.bool(
            "general.veil_warn_screen_off", false);

    public static Pattern safeRegex = Pattern.compile(".*");

    /**
     * Loads the file and wires the side effects a change has. Called once from
     * the client initializer, after every setting above has been declared.
     */
    public static void init() {
        SPEC.onChange(ClientConfigs::rebuildSafeUrls);
        VistaConfig.forceLoadAll();
        rebuildSafeUrls();
    }

    private static void rebuildSafeUrls() {
        List<String> elements = SAFE_URLS.get();
        safeRegex = elements.isEmpty()
                ? Pattern.compile(".*")
                : Pattern.compile(String.join("|", elements));
        LiveFeedTexturesManager.resetScheduler();
        MirrorTextureManager.resetScheduler();
    }

    public static boolean rendersDebug() {
        return RENDER_DEBUG.get();
    }

    public static boolean canUseFFmpeg() {
        return ENABLE_FFMPEG.get();
    }

    /**
     * WaterMedia playback was removed together with the dependency, so the
     * WaterMedia engine is never available; the FFmpeg path is the only one.
     */
    public static boolean canUseWatermedia() {
        return false;
    }

    public static void turnOffFFmpeg() {
        ENABLE_FFMPEG.set(false);
    }

    public static void disableIrisWarn() {
        if (CompatHandler.IRIS) NO_IRIS_WARN.set(true);
    }

    public static void disableVeilWarn() {
        if (CompatHandler.VEIL) NO_VEIL_WARN.set(true);
    }

    public static boolean isSafeUrl(String input) {
        return safeRegex.matcher(input).find();
    }

    public enum EngineMode {
        TRY_FFMPEG_FIRST_THEN_VLC,
        USE_FFMPEG,
        USE_VLC
    }

    public enum AudioMode {
        OFF,
        REQUIRE_SPEAKER,
        ON;

        public boolean isOn(boolean hasSpeaker) {
            return this == ON || (this == REQUIRE_SPEAKER && hasSpeaker);
        }
    }

    public enum MirrorUpdateMode {
        TEXTURE_REFRESH,
        RENDER_TICK_END
    }

    public enum MirrorRecursionMode {
        OFF,
        SHARED,
        RECURSIVE
    }

    public enum LinkedFeedDisplayMode {
        HIDDEN,
        COORDINATES,
        CIPHERED
    }
}
