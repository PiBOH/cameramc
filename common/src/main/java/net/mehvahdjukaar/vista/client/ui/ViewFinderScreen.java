package net.mehvahdjukaar.vista.client.ui;

import net.minecraft.client.renderer.RenderPipelines;
import net.mehvahdjukaar.moonlight.api.util.math.EntityAngles;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.joml.Quaternionf;

public class ViewFinderScreen extends VistaContainerScreen<ViewFinderMenu> {

    private static final Identifier BACKGROUND = VistaMod.res("textures/gui/viewfinder.png");
    //the panel is 176x166 inside a 256x256 canvas: the blit needs the canvas size or the whole
    //texture is squeezed into the panel and every slot and widget lands outside it
    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 256;
    private static final Identifier VIEW_SPRITE = VistaMod.res("viewfinder/view");
    private static final Identifier VIEW_HOVERED_SPRITE = VistaMod.res("viewfinder/view_highlighted");
    private static final Identifier VIEW_DISABLED_SPRITE = VistaMod.res("viewfinder/view_disabled");
    private static final Identifier ZOOM_HANDLE_SPRITE = VistaMod.res("viewfinder/zoom_scroller");

    private NumberEditBox pitchSelector;
    private NumberEditBox yawSelector;
    private ScrollBarWidget zoomBar;
    private int lastZoomForSound;

    public ViewFinderScreen(ViewFinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        int i = this.leftPos;
        int j = this.topPos;
        ViewFinderBlockEntity tile = this.menu.viewFinder;

        this.addRenderableWidget(new ViewButton(i + 154, j + 16, true));

        Quaternionf rot = tile.getLocalOrientation(1);
        EntityAngles eulerAngles = EntityAngles.fromQuaternion(rot);
        this.pitchSelector = this.addRenderableWidget(new NumberEditBox(this.font, i + 144, j + 35, 18, 10));
        this.pitchSelector.setNumber(eulerAngles.pitch());
        this.yawSelector = this.addRenderableWidget(new NumberEditBox(this.font, i + 144, j + 55, 18, 10));
        this.yawSelector.setNumber(eulerAngles.yaw());

        //horizontal zoom slider along the gauge printed on the background
        this.lastZoomForSound = Mth.clamp(tile.getZoomLevel(), 1, ViewFinderBlockEntity.MAX_ZOOM);
        this.zoomBar = this.addRenderableWidget(new ScrollBarWidget(
                ScrollBarWidget.Orientation.HORIZONTAL, i + 37, j + 55, 67, 14,
                ZOOM_HANDLE_SPRITE, 14, 14)
                .showValue(1, ViewFinderBlockEntity.MAX_ZOOM)
                .value(zoomToFraction(tile.getZoomLevel()))
                .onChanged(f -> onZoomChanged()));
    }

    private void onZoomChanged() {
        int zoom = this.zoomBar.getMappedValue();
        if (zoom != lastZoomForSound) {
            lastZoomForSound = zoom;
            if (zoom % 4 == 0) ViewFinderController.playZoomClick();
        }
    }

    private static double zoomToFraction(int zoom) {
        int clamped = Mth.clamp(zoom, 1, ViewFinderBlockEntity.MAX_ZOOM);
        return (clamped - 1) / (double) (ViewFinderBlockEntity.MAX_ZOOM - 1);
    }

    private void onViewPressed(Button button) {
        if (!button.active) return;
        ViewFinderController.startControlling(this.menu.viewFinder);
        //dont clear owner: we are taking control right now
        this.onClose();
    }

    @Override
    public void onClose() {
        super.onClose();
        ViewFinderBlockEntity tile = this.menu.viewFinder;
        float yaw = this.yawSelector.getNumber();
        float pitch = this.pitchSelector.getNumber();
        //update client immediately too
        Quaternionf wantedQuat = EntityAngles.of(pitch, yaw).toQuaternion();
        tile.setTrustedInternalAttributes(wantedQuat, this.zoomBar.getMappedValue(), tile.isLocked());
        //release ownership unless we just entered view mode
        tile.syncToServer(!ViewFinderController.isActive(), minecraft.player);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, this.leftPos, this.topPos,
                0f, 0f, this.imageWidth, this.imageHeight, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    private final class ViewButton extends Button {

        public ViewButton(int x, int y, boolean active) {
            super(x, y, 10, 10, Component.empty(), ViewFinderScreen.this::onViewPressed, Button.DEFAULT_NARRATION);
            if (active) this.setTooltip(Tooltip.create(Component.translatable("gui.vista.viewfinder.view")));
            this.active = active;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float f) {
            Identifier texture = this.active
                    ? (this.isHovered() ? VIEW_HOVERED_SPRITE : VIEW_SPRITE)
                    : VIEW_DISABLED_SPRITE;
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, texture, this.getX(), this.getY(), this.width, this.height);
        }
    }

    private static class NumberEditBox extends EditBox {
        public NumberEditBox(Font font, int x, int y, int width, int height) {
            super(font, x, y, width, height, Component.empty());
            this.setMaxLength(4);
            this.setBordered(false);
        }

        public float getNumber() {
            try {
                return Float.parseFloat(this.getValue());
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        public void setNumber(float value) {
            if (Math.abs(value - Math.round(value)) < 1e-3) {
                this.setValue(String.valueOf(Math.round(value)));
            } else {
                this.setValue(String.valueOf(value));
            }
        }
    }
}
