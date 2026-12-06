package net.mehvahdjukaar.vista.common.mob_gaze;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.VistaMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class AngeredFromTvCondition implements LootItemCondition {

    public static final MapCodec<AngeredFromTvCondition> CODEC = MapCodec.unit(AngeredFromTvCondition::new);

    @Override
    public MapCodec<AngeredFromTvCondition> codec() {
        return CODEC;
    }

    @Override
    public boolean test(LootContext lootContext) {
        Entity entity = lootContext.getParameter(LootContextParams.THIS_ENTITY);
        if (entity instanceof EnderMan em) {
            Boolean wasAngry = VistaMod.ENDERMAN_CAP.getOrNull(em);
            return wasAngry != null && wasAngry;
        }
        return false;
    }
}
