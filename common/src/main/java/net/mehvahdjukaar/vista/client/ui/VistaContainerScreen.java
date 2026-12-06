package net.mehvahdjukaar.vista.client.ui;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

// helper for draggable widget
public abstract class VistaContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    protected VistaContainerScreen(T menu, Inventory playerInventory, Component title,
                                   int imageWidth, int imageHeight) {
        super(menu, playerInventory, title, imageWidth, imageHeight);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof ScrollBarWidget bar && bar.isDragging()) {
                return bar.mouseDragged(event, dragX, dragY);
            }
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof ScrollBarWidget bar) bar.stopDragging();
        }
        return super.mouseReleased(event);
    }
}
