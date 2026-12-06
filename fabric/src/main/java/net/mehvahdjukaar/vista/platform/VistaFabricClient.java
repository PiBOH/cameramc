package net.mehvahdjukaar.vista.platform;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.mehvahdjukaar.vista.client.textures.GifPathSpriteSource;
import net.mehvahdjukaar.vista.client.ui.ViewFinderHud;
import net.mehvahdjukaar.vista.mixins.fabric.SpriteSourcesAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

public class VistaFabricClient {
    static boolean firstScreenShown;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(VistaModClient::onClientTick);
        HudElementRegistry.addLast(VistaMod.res("viewfinder_hud"),
                ViewFinderHud.INSTANCE::extractRenderState);

        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((minecraft, clientLevel) -> {
            VistaModClient.onLevelUnloaded(clientLevel);
            VistaModClient.onLevelLoaded(clientLevel);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((clientPacketListener, minecraft) -> {
            VistaModClient.onClientDisconnect();
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!firstScreenShown && screen instanceof TitleScreen) {
                VistaModClient.onFirstScreen(screen);
                firstScreenShown = true;
            }
        });

        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !ViewFinderController.isActive());

        //end of the frame the level was drawn in: the feed textures are swapped and the sound pause is synced
        LevelRenderEvents.END_MAIN.register(context -> VistaModClient.onRenderTickEnd(Minecraft.getInstance()));

        ClientPreAttackCallback.EVENT.register((minecraft, localPlayer, i) -> {
            if (ViewFinderController.onPlayerAttack()) {
                return true;
            }
            return false;
        });


        SpriteSourcesAccessor.getIdMapper().put(VistaMod.res("directory_gifs"), GifPathSpriteSource.CODEC);


    }

}
