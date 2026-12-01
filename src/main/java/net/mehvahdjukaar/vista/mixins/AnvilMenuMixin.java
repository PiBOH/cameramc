package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.common.cassette.CassetteItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Shadow
    @Final
    protected ResultContainer resultSlots;

    @Shadow
    @Final
    protected Player player;

    @Inject(method = "createResult", at = @At("TAIL"))
    private void vista$whatAreEventsEven(CallbackInfo ci) {
        //nothing here yet
        ItemStack itemStack = this.resultSlots.getItem(0);
        if (itemStack.is(VistaMod.CASSETTE.get())) {
            CassetteItem.assignCustomCassette(itemStack, this.player.level());
        }
    }

}
