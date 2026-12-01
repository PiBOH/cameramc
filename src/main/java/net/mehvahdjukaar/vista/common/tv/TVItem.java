package net.mehvahdjukaar.vista.common.tv;

import net.mehvahdjukaar.vista.platform.VistaPlatform;
import net.mehvahdjukaar.vista.configs.CommonConfigs;
import net.mehvahdjukaar.vista.integration.refurbished_furniture.RefurbishedFurnitureCompatClient;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.item.component.TooltipDisplay;

public class TVItem extends BlockItem {

    public TVItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        List<Component> extra = new java.util.ArrayList<>();
        if (CommonConfigs.isTvElectricityEnabled() && VistaPlatform.side().isClient()) {
            RefurbishedFurnitureCompatClient.addRequiresPowerTooltip(extra);
        }
        extra.forEach(lines);
        super.appendHoverText(stack, context, display, lines, flag);
    }

    public boolean isEnderMask(ItemStack stack, Player player, EnderMan enderMan) {
        return true;
    }
}
