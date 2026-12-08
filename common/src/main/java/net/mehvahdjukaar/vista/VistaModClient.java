package net.mehvahdjukaar.vista;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.audio.Channel;
import net.mehvahdjukaar.moonlight.api.client.gui.ConfigScreenExtensions;
import net.mehvahdjukaar.moonlight.api.misc.EventCalled;
import net.mehvahdjukaar.moonlight.api.platform.ClientHelper;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.platform.RegHelper;
import net.mehvahdjukaar.moonlight.api.util.Utils;
import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.mehvahdjukaar.vista.client.VistaDynamicResources;
import net.mehvahdjukaar.vista.client.chunk_tracking.ClientPinnedChunksManager;
import net.mehvahdjukaar.vista.client.model.WaveGateCreativeProperty;
import net.mehvahdjukaar.vista.client.renderer.*;
import net.mehvahdjukaar.vista.client.textures.CassetteTexturesManager;
import net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorTextureManager;
import net.mehvahdjukaar.vista.client.textures.web.WebTexturesManager;
import net.mehvahdjukaar.vista.client.ui.ModWarningScreen;
import net.mehvahdjukaar.vista.client.ui.TvShowcaseWidget;
import net.mehvahdjukaar.vista.client.ui.ViewFinderScreen;
import net.mehvahdjukaar.vista.client.ui.VistaWelcomeScreen;
import net.mehvahdjukaar.vista.client.ui.picture_tape.MapTapeEntryRenderer;
import net.mehvahdjukaar.vista.client.ui.picture_tape.PictureTapeScreen;
import net.mehvahdjukaar.vista.client.web.audio.TvSpeakerSoundInstance;
import net.mehvahdjukaar.vista.client.web.ffmpeg.FFmpeg;
import net.mehvahdjukaar.vista.client.web.ffmpeg.FFmpegManager;
import net.mehvahdjukaar.vista.common.chunk_tracking.ExtraChunkViewData;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.mehvahdjukaar.vista.configs.CommonConfigs;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.world.entity.player.Input;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

public class VistaModClient {

    public static final ModelLayerLocation VIEWFINDER_MODEL = loc("viewfinder");

    public static final Identifier MIRROR_UNDERLAY = VistaMod.res("textures/block/mirror/underlay.png");
    public static final Identifier MIRROR_OVERLAY = VistaMod.res("textures/block/mirror/overlay.png");
    public static final Identifier LL_OVERLAY = VistaMod.res("textures/cassette_tape/liveleak.png");
    public static final Identifier PAUSE_OVERLAY = VistaMod.res("textures/cassette_tape/pause.png");
    public static final Identifier PAUSE_PLAY_OVERLAY = VistaMod.res("textures/cassette_tape/pause_play.png");
    public static final Identifier DISCONNECT_OVERLAY = VistaMod.res("textures/cassette_tape/disconnect.png");
    public static final Identifier LOADING_OVERLAY = VistaMod.res("textures/cassette_tape/loading_dots.png");
    public static final Identifier BLACK_LOADING_SCREEN = VistaMod.res("loading_dots_black");
    public static final Identifier RETRYING_SCREEN = VistaMod.res("loading_dots_orange");

    public static final Identifier BARS_SCREEN = VistaMod.res("color_bars");
    public static final Identifier FORBIDDEN_SCREEN = VistaMod.res("forbidden");
    public static final Identifier NOT_FOUND_SCREEN = VistaMod.res("not_found");
    public static final Identifier BAD_LINK_SCREEN = VistaMod.res("bad_link");
    public static final Identifier NO_ENERGY_SCREEN = VistaMod.res("no_power");
    public static final Identifier AUDIO_ONLY_SCREEN = VistaMod.res("audio_only");
    public static final Identifier SMILE_SCREEN = VistaMod.res("smile");
    public static final Identifier NEUTRAL_SCREEN = VistaMod.res("neutral");
    public static final Identifier SAD_SCREEN = VistaMod.res("sad");
    public static final Identifier DOWNLOADING_SCREEN = VistaMod.res("download_bar");

    public static final Identifier REFRESH_ICON = VistaMod.res("icon/refresh");

    //26.1 keys textures by their file location, textures/... .png included: the bare "entity/..." id
    //is not a texture at all, which is why the view finder model could not resolve it
    public static final Identifier VIEW_FINDER_TEXTURE = VistaMod.res("textures/entity/view_finder/viewfinder.png");

    public static final Function<Item, Identifier> VIEW_FINDER_LENS_TEXTURES = Util.memoize(item -> {
        Identifier id = Utils.getID(item);
        return lensTexture(id.getPath());
    });

    /**
     * A dye is not a pane item, but it uses the pane texture with the same colour. The texture is
     * resolved by colour so a dye in the lens slot looks exactly like the matching pane.
     */
    public static final Function<DyeColor, Identifier> VIEW_FINDER_FILTER_LENS_TEXTURES = Util.memoize(
            color -> lensTexture(color.getName() + "_stained_glass_pane"));

    public static final Function<Item, @Nullable Identifier> VIEW_FINDER_LENS_EMISSIVE_TEXTURES = Util.memoize(item -> {
        Identifier id = Utils.getID(item);
        if (id.getPath().equals("spider_head") || id.getPath().equals("dragon_head") || id.getPath().equals("enderman_head")) {
            return lensTexture(id.getPath() + "_emissive");
        }
        return null;
    });

    private static final Set<Identifier> LOADED_TEXTURES = new HashSet<>();

    private static Identifier lensTexture(String name) {
        Identifier id = VistaMod.res("textures/entity/view_finder/lenses/" + name + ".png");
        ensureTexture(id);
        return id;
    }

    /**
     * 26.1 render types resolve the texture view when they draw, and an entity texture nothing else
     * loads would have none. Registering it up front gives it a real view instead of a crash.
     */
    public static void ensureTexture(Identifier id) {
        if (!LOADED_TEXTURES.add(id)) return;
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        if (manager == null) {
            //called before the texture manager exists, try again on the next use
            LOADED_TEXTURES.remove(id);
            return;
        }
        manager.registerAndLoad(id, new SimpleTexture(id));
    }

    public static final ExtraChunkViewData CLIENT_EXTRA_CHUNK_VIEW_DATA = new ExtraChunkViewData();

    //hack since the resource key to level mapping isn't guaranteed 1:1. Don't even know if this will be used by any mods because in vanilla it isn't
    private static final Map<ResourceKey<Level>, Level> KNOWN_LEVELS_BY_DIMENSION = new MapMaker()
            .weakValues()
            .makeMap();

    @Nullable
    private static volatile CompletableFuture<FFmpeg> ffmpegFuture;

    @Nullable
    public static FFmpeg awaitFFmpeg() {
        var future = ffmpegFuture;
        if (future == null) return null;
        try {
            return future.join();
        } catch (CompletionException e) {
            return null;
        }
    }

    public static synchronized boolean isFFmpegDownloading() {
        return ffmpegFuture != null && !ffmpegFuture.isDone();
    }

    public static int getFFmpegDownloadProgress() {
        if (!isFFmpegDownloading()) {
            return -1;
        }
        return FFmpegManager.getDownloadProgress();
    }

    private static void instantiateFFmpeg(@Nullable String url) {
        ffmpegFuture = logFailure(FFmpegManager.getOrDownload(url));
    }

    private static void useFFmpeg(FFmpeg ffmpeg) {
        ffmpegFuture = logFailure(CompletableFuture.supplyAsync(() -> FFmpegManager.verifyValid(ffmpeg)));
    }

    private static CompletableFuture<FFmpeg> logFailure(CompletableFuture<FFmpeg> future) {
        return future.whenComplete((ffmpeg, error) -> {
            if (error != null) {
                VistaMod.LOGGER.error("FFmpeg is unavailable, TVs will not play anything", error);
            }
        });
    }

    private static void tryReadyWithoutDownload() {
        if (FFmpegManager.hasManagedBinaries()) {
            instantiateFFmpeg(null);
            return;
        }
        FFmpeg system = FFmpegManager.detectSystemFFmpeg();
        if (system != null) {
            useFFmpeg(system);
        }
    }

    private static ModelLayerLocation loc(String name) {
        return new ModelLayerLocation(VistaMod.res(name), name);
    }

    public static void init() {
        ClientConfigs.init();
        //init instantly if it's already available without downloading (local binaries or system PATH)
        if (ClientConfigs.canUseFFmpeg()) tryReadyWithoutDownload();

        ClientHelper.addBlockEntityRenderersRegistration(VistaModClient::registerBlockEntityRenderers);
        ClientHelper.addModelLayerRegistration(VistaModClient::registerModelLayers);
        ClientHelper.addSpecialModelRegistration(VistaModClient::registerSpecialModels);
        ClientHelper.addItemModelPropertyRegistration(VistaModClient::registerItemModelProperties);
        ClientHelper.addMenuScreensRegistration(VistaModClient::registerMenuScreens);

        ClientHelper.addClientReloadListener(() -> CassetteTexturesManager.INSTANCE, VistaMod.res("gif_manager"));

        RegHelper.registerDynamicResourceProvider(new VistaDynamicResources());


        ClientHelper.addClientSetup(VistaModClient::onClientSetup);
    }

    private static void onClientSetup() {
        ConfigScreenExtensions.registerShowcase(VistaMod.MOD_ID, TvShowcaseWidget.INSTANCE);
    }

    @EventCalled
    public static void onFirstScreen(Screen screen) {
        Screen newScreen = screen;
        if (ClientConfigs.canUseFFmpeg() && ffmpegFuture == null) {
            newScreen = new VistaWelcomeScreen(newScreen,
                    VistaModClient::instantiateFFmpeg,
                    () -> instantiateFFmpeg(null),
                    ClientConfigs::turnOffFFmpeg
            );
        }
        if (!PlatHelper.isDev()) {
            if (CompatHandler.VEIL && !CompatHandler.VEIL_BONK && !PlatHelper.getPlatform().isFabric()
                    && !ClientConfigs.NO_VEIL_WARN.get()) {
                newScreen = ModWarningScreen.createVeil(newScreen);
            }
            if (CompatHandler.IRIS && !CompatHandler.IRIS_BONK && !ClientConfigs.NO_IRIS_WARN.get()) {
                newScreen = ModWarningScreen.createIris(newScreen);
            }
        }
        if (newScreen != screen) Minecraft.getInstance().setScreenAndShow(newScreen);
    }


    private static void registerSpecialModels(ClientHelper.SpecialModelEvent event) {
        event.register(VistaMod.res("television_screen"), TvItemRenderer.CODEC);
    }

    private static void registerItemModelProperties(ClientHelper.ItemModelPropertyEvent event) {
        event.registerRangeSelect(VistaMod.res("creative"), WaveGateCreativeProperty.CODEC);
    }

    private static void registerMenuScreens(ClientHelper.MenuScreenEvent event) {
        event.register(VistaMod.VIEWFINDER_MENU.get(), ViewFinderScreen::new);
        event.register(VistaMod.PICTURE_TAPE_MENU.get(), PictureTapeScreen::new);
    }

    private static void registerBlockEntityRenderers(ClientHelper.BlockEntityRendererEvent event) {
        event.register(VistaMod.TV_TILE.get(), TvBlockEntityRenderer::new);
        event.register(VistaMod.VIEWFINDER_TILE.get(), ViewFinderBlockEntityRenderer::new);
        event.register(VistaMod.WAVE_GATE_TILE.get(), WaveGateBlockEntityRenderer::new);
        event.register(VistaMod.MIRROR_TILE.get(), MirrorBlockEntityRenderer::new);
    }

    private static void registerModelLayers(ClientHelper.ModelLayerEvent event) {
        event.register(VIEWFINDER_MODEL, ViewFinderBlockEntityRenderer::createMesh);
    }

    public static void onClientDisconnect() {
        LiveFeedTexturesManager.clear();
        WebTexturesManager.clear();
        MirrorTextureManager.clear();
        VistaLevelRenderer.clear();
        MapTapeEntryRenderer.clear();
        CLIENT_EXTRA_CHUNK_VIEW_DATA.clearZones();
        ClientPinnedChunksManager.clear();
        ViewFinderController.stopControlling();
    }

    public static void onClientTick(Minecraft minecraft) {
        WebTexturesManager.tick();
        if (minecraft.isPaused() || minecraft.level == null) return;

        Player p = minecraft.player;
        if (p == null) return;

        ViewFinderController.onClientTick(minecraft);
    }

    private static boolean soundsPausedByUs = false;

    public static void onRenderTickEnd(Minecraft minecraft) {
        LiveFeedTexturesManager.onRenderTickEnd();
        MirrorTextureManager.onRenderTickEnd();
        syncSoundPause(minecraft);
    }

    //tv clock stops with game but speaker stream would keep going. only touch our own channels
    private static void syncSoundPause(Minecraft minecraft) {
        boolean isGamePaused = minecraft.isPaused() && minecraft.gui.screen() != null;
        if (!isGamePaused && !soundsPausedByUs) {
            return;
        }

        soundsPausedByUs = isGamePaused;

        var channels = minecraft.getSoundManager().soundEngine.instanceToChannel;
        for (var entry : channels.entrySet()) {
            if (entry.getKey() instanceof TvSpeakerSoundInstance) {
                entry.getValue().execute(isGamePaused ? Channel::pause : Channel::unpause);
            }
        }

    }


    private static boolean preventShiftTillNextKeyUp = false;

    public static void modifyInputUpdate(ClientInput input, LocalPlayer player) {
        Input instance = input.keyPresses;
        if (ViewFinderController.isActive()) {
            ViewFinderController.onInputUpdate();
            preventShiftTillNextKeyUp = true;
        } else if (preventShiftTillNextKeyUp) {
            if (!instance.shift()) {
                preventShiftTillNextKeyUp = false;
            } else {
                //Input is an immutable record in 26.1, so the snapshot is replaced on the player
                player.input.keyPresses = new Input(instance.forward(), instance.backward(),
                        instance.left(), instance.right(), instance.jump(), false, instance.sprint());
            }
        }
    }

    public static void onLevelUnloaded(ClientLevel cl) {
        KNOWN_LEVELS_BY_DIMENSION.remove(cl.dimension());
        LiveFeedTexturesManager.clear();

        CLIENT_EXTRA_CHUNK_VIEW_DATA.clearZones();
        ClientPinnedChunksManager.clear();
    }

    public static void onLevelLoaded(ClientLevel cl) {
        KNOWN_LEVELS_BY_DIMENSION.put(cl.dimension(), cl);
    }

    public static Level getLocalLevel() {
        return Minecraft.getInstance().level;
    }

    @Nullable
    public static Level getLocalLevelByDimension(ResourceKey<Level> dimension) {
        Level local = getLocalLevel();
        if (local != null && local.dimension() == dimension) {
            return local;
        }
        return KNOWN_LEVELS_BY_DIMENSION.get(dimension);
    }
}
