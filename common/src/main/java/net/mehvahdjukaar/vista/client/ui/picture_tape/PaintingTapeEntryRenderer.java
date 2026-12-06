package net.mehvahdjukaar.vista.client.ui.picture_tape;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import org.jetbrains.annotations.Nullable;

public class PaintingTapeEntryRenderer implements TapeEntryRenderer {

    private static final Identifier FALLBACK_TEXTURE =
            Identifier.withDefaultNamespace("textures/item/painting.png");

    @Override
    public boolean matches(ItemStack stack) {
        return stack.is(Items.PAINTING);
    }

    @Override
    public Identifier getTexture(ItemStack stack) {
        PaintingVariant variant = resolveVariant(stack);
        return variant == null ? FALLBACK_TEXTURE : textureOf(variant);
    }

    @Override
    public float getAspectRatio(ItemStack stack) {
        PaintingVariant variant = resolveVariant(stack);
        return variant == null ? 1 : (float) variant.width() / variant.height();
    }

    private static Identifier textureOf(PaintingVariant variant) {
        return variant.assetId().withPrefix("textures/painting/").withSuffix(".png");
    }

    @Nullable
    private static PaintingVariant resolveVariant(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Registry<PaintingVariant> registry = mc.level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT);

        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data != null) {
            Identifier id = data.copyTagWithoutId().getString("variant")
                    .map(Identifier::tryParse)
                    .orElse(null);
            if (id != null) {
                PaintingVariant stored = registry.get(id).map(Holder.Reference::value).orElse(null);
                if (stored != null) return stored;
            }
        }
        return registry.getRandom(RandomSource.create(ItemStack.hashItemAndComponents(stack)))
                .map(Holder::value).orElse(null);
    }
}
