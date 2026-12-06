package net.mehvahdjukaar.vista.common.cassette;

import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.common.broadcast.BroadcastManager;
import net.mehvahdjukaar.vista.common.broadcast.IBroadcastLocation;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.UUID;


public class HollowCassetteItem extends Item implements  ITvCassette {

    private static final Identifier ALT_FONT = Identifier.withDefaultNamespace("alt");

    public HollowCassetteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockEntity be = level.getBlockEntity(context.getClickedPos());
        if (be instanceof IBroadcastSource feed) {
            if (!level.isClientSide()) {

                ItemStack stack = context.getItemInHand();
                stack.set(VistaMod.LINKED_FEED_COMPONENT.get(), feed.getBroadcastUUID());
                level.playSound(null, context.getClickedPos(), VistaMod.CASSETTE_LINK_SOUND.get(), SoundSource.PLAYERS, 1, 1);
            }
            return level.isClientSide() ? InteractionResult.CONSUME : InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return super.isFoil(stack) ||
                stack.get(VistaMod.LINKED_FEED_COMPONENT.get()) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                java.util.function.Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, display, tooltipComponents, tooltipFlag);
        UUID feedId = stack.get(VistaMod.LINKED_FEED_COMPONENT.get());
        if (feedId != null) {
            if (PlatHelper.getPhysicalSide().isClient()) {
                var mode = ClientConfigs.LINKED_FEED_DISPLAY_MODE.get();
                if (mode == ClientConfigs.LinkedFeedDisplayMode.HIDDEN) return;

                if (mode == ClientConfigs.LinkedFeedDisplayMode.CIPHERED) {
                    tooltipComponents.accept(Component.translatable("tooltip.vista.hollow_cassette.linked_ciphered",
                                    cipheredName(feedId))
                            .withStyle(ChatFormatting.GRAY));
                    return;
                }

                Level level = VistaModClient.getLocalLevel();
                BroadcastManager connection = BroadcastManager.getInstance(level);
                if (connection == null) return;
                IBroadcastLocation gp = connection.getFeedLocationById(feedId);
                if (gp == null) {
                    tooltipComponents.accept(Component.translatable("tooltip.vista.hollow_cassette.linked_unknown")
                            .withStyle(ChatFormatting.GRAY));
                } else {
                    var tooltip = gp.getTooltipComponent(level);
                    tooltipComponents.accept(tooltip.withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }

    private static Component cipheredName(UUID feedId) {
        RandomSource random = RandomSource.create(feedId.getMostSignificantBits() ^ feedId.getLeastSignificantBits());
        StringBuilder word = new StringBuilder(5);
        for (int i = 0; i < 5; i++) {
            word.append((char) ('a' + random.nextInt(26)));
        }
        return Component.literal(word.toString()).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(ALT_FONT)));
    }

    @Override
    public int getAnalogSignalStrengthInTv(ItemStack stack) {
        return 15;
    }
}
