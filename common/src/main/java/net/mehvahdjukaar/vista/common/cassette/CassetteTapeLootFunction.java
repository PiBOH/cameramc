package net.mehvahdjukaar.vista.common.cassette;

import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.VistaMod;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

public class CassetteTapeLootFunction implements LootItemFunction {

    public static final MapCodec<CassetteTapeLootFunction> CODEC = MapCodec.unit((new CassetteTapeLootFunction()));

    @Override
    public MapCodec<? extends LootItemFunction> codec() {
        return CODEC;
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {

        Level level = context.getLevel();
        var holders = level.registryAccess().lookupOrThrow(VistaMod.CASSETTE_TAPE_REGISTRY_KEY)
                .listElements()
                .filter(h -> !h.is(VistaMod.SUPPORTER_TAPES_TAG))
                .toList();
        if (!holders.isEmpty()) {
            int index = level.getRandom().nextInt(holders.size());
            stack.set(VistaMod.CASSETTE_TAPE_COMPONENT.get(), holders.get(index));
        }

        return stack;
    }
}
