package net.mehvahdjukaar.vista.client.video_source;

import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.client.CrtOverlay;
import net.mehvahdjukaar.vista.client.renderer.VideoFrame;
import net.mehvahdjukaar.vista.client.textures.ScreenFit;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.mehvahdjukaar.vista.client.ui.picture_tape.PictureTapeRenderers;
import net.mehvahdjukaar.vista.common.picture_tape.PictureTapeContent;
import net.mehvahdjukaar.vista.common.picture_tape.PictureTapeItem;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PictureTapeVideoSource implements IVideoSource {

    private final List<ItemStack> pictures;
    private final int playSpeed;
    private ItemStack shownPicture = ItemStack.EMPTY;

    public PictureTapeVideoSource(ItemStack tape) {
        PictureTapeContent content = PictureTapeItem.getContent(tape);
        this.pictures = content.pictures().toList();
        this.playSpeed = Math.max(1, content.playbackSpeed());
    }

    @Override
    public @Nullable VideoFrame getVideoFrame(
            TVBlockEntity tv, float partialTick, boolean shouldUpdate, Vec2i screenSize, Vec2i pixelEffectRes,
            int videoAnimationTick, boolean paused,
            IntAnimationState switchAnim, IntAnimationState staticAnim, boolean showsTime) {

        if (pictures.isEmpty()) {
            this.shownPicture = ItemStack.EMPTY;
            return TvScreenVertexConsumers.getNoiseFrame(pixelEffectRes, switchAnim);
        }
        int index = (videoAnimationTick / playSpeed) % pictures.size();
        this.shownPicture = pictures.get(index);
        Identifier texture = PictureTapeRenderers.getFrameTexture(shownPicture);
        if (texture == null) {
            return TvScreenVertexConsumers.getNoiseFrame(pixelEffectRes, switchAnim);
        }
        CrtOverlay overlay = paused ? CrtOverlay.PAUSE : CrtOverlay.NONE;
        return TvScreenVertexConsumers.getSingleTextureFrame(texture, overlay, pixelEffectRes, switchAnim, staticAnim);
    }

    @Override
    public ScreenFit getScreenFit() {
        if (shownPicture.isEmpty()) return ScreenFit.FILL;
        return new ScreenFit(ClientConfigs.PICTURE_TAPE_SCALING_MODE.get(),
                PictureTapeRenderers.getFrameAspectRatio(shownPicture));
    }
}
