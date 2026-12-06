package net.mehvahdjukaar.vista.client.ui;

import net.minecraft.client.renderer.RenderPipelines;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class ViewFinderHud {

    private static final Identifier BAR_SPRITE = VistaMod.res("hud/bar");
    private static final Identifier INDICATOR_SPRITE = VistaMod.res("hud/indicator");
    private static final Identifier LOCKED_INDICATOR_SPRITE = VistaMod.res("hud/lock");
    private static final Identifier OVERLAY = VistaMod.res("textures/gui/viewfinder_scope.png");

    public static final ViewFinderHud INSTANCE = new ViewFinderHud();

    protected final Minecraft mc;

    private float scopeScale;

    protected ViewFinderHud() {
        this.mc = Minecraft.getInstance();
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (mc.options.hideGui) return;

        float deltaTicks = deltaTracker.getGameTimeDeltaTicks();
        this.scopeScale = Mth.lerp(0.5F * deltaTicks, this.scopeScale, 1.125F);

        if (ViewFinderController.isActive()) {

            ViewFinderBlockEntity tile = ViewFinderController.getViewFinder();

            int screenWidth = graphics.guiWidth();
            int screenHeight = graphics.guiHeight();

            renderSpyglassOverlay(graphics, this.scopeScale);
            renderBar(graphics, screenWidth, screenHeight, tile.getZoomLevel(), deltaTracker.getGameTimeDeltaPartialTick(false));
        }
    }


    private void renderBar(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight, int zoomLevel, float partialTicks) {
        int xpBarLeft = screenWidth / 2 - 91;

        int xpBarTop = screenHeight - 32 + 3;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR_SPRITE, xpBarLeft + 1, xpBarTop - 1 + 4, 180, 8);

        int zoomOffset = (zoomLevel - 1) * 4;

        if (ViewFinderController.isLocked()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOCKED_INDICATOR_SPRITE, xpBarLeft + zoomOffset, xpBarTop + 1, 9, 11);
        } else {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, INDICATOR_SPRITE, xpBarLeft + zoomOffset, xpBarTop + 5, 11, 7);
        }

        int color = 0xff8800;

        String s = String.valueOf(zoomLevel);
        int i1 = (screenWidth - mc.font.width(s)) / 2;
        int j1 = screenHeight - 31 - 4;
        graphics.text(mc.font, s, i1 + 1, j1, 0, false);
        graphics.text(mc.font, s, i1 - 1, j1, 0, false);
        graphics.text(mc.font, s, i1, j1 + 1, 0, false);
        graphics.text(mc.font, s, i1, j1 - 1, 0, false);
        graphics.text(mc.font, s, i1, j1, color, false);
    }


    private void renderSpyglassOverlay(GuiGraphicsExtractor guiGraphics, float scopeScale) {
        float f = (float) Math.min(guiGraphics.guiWidth(), guiGraphics.guiHeight());
        float scaleThing = Math.min((float) guiGraphics.guiWidth() / f, (float) guiGraphics.guiHeight() / f) * scopeScale;
        int i = Mth.floor(f * scaleThing);

        int j = Mth.floor(f * scaleThing);
        int k = (guiGraphics.guiWidth() - i) / 2;
        int l = (guiGraphics.guiHeight() - j) / 2;
        int i1 = k + i;
        int j1 = l + j;

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, OVERLAY, k, l, 0.0F, 0.0F, i, j, i, j);
        guiGraphics.fill(RenderPipelines.GUI, 0, j1, guiGraphics.guiWidth(), guiGraphics.guiHeight(), -16777216);
        guiGraphics.fill(RenderPipelines.GUI, 0, 0, guiGraphics.guiWidth(), l, -16777216);
        guiGraphics.fill(RenderPipelines.GUI, 0, l, k, j1, -16777216);
        guiGraphics.fill(RenderPipelines.GUI, i1, l, guiGraphics.guiWidth(), j1, -16777216);
    }

}