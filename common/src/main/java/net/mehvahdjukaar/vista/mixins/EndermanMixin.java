package net.mehvahdjukaar.vista.mixins;

import net.mehvahdjukaar.vista.VistaMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderMan.class)
public class EndermanMixin {

    @Inject(method = "setPersistentAngerTarget", at = @At("HEAD"))
    public void vista$clearTvAnger(@Nullable EntityReference<LivingEntity> persistentAngerTarget, CallbackInfo ci) {
        if (persistentAngerTarget == null) {
            VistaMod.ENDERMAN_CAP.set((EnderMan) (Object) this, null);
        }
    }

    //26.1 no longer calls registerGoals from Mob's constructor, so the goal goes in per mob
    @Inject(method = "registerGoals", at = @At("TAIL"))
    public void vista$addTvGoal(CallbackInfo ci) {
        EnderMan self = (EnderMan) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            VistaMod.addEntityGoal(self, serverLevel);
        }
    }
}
