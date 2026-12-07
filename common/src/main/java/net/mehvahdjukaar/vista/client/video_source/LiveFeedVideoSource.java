package net.mehvahdjukaar.vista.client.video_source;


import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.client.CrtOverlay;
import net.mehvahdjukaar.vista.client.VistaRenderTypes;
import net.mehvahdjukaar.vista.client.renderer.VideoFrame;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexture;
import net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class LiveFeedVideoSource implements IVideoSource {

    private final ViewFinderBlockEntity viewFinder;
    private LiveFeedTexturesManager.Handle textureHandle;
    private Vec2i lastScreenSize = Vec2i.ZERO;
    private int tint = 0;
    //only for the fullscreen view through the finder, which goes through the screen post chain
    private Identifier postShader = null;

    public LiveFeedVideoSource(ViewFinderBlockEntity viewFinder) {
        this.viewFinder = viewFinder;
    }

    public void onItemChanged() {
        updateFilterShader();
    }

    /**
     * Resolved on every drawn frame. The client only learns about the lens through the block entity
     * update, and that used to leave the tint null for good when it arrived before the video source
     * existed, so a dye could sit in the slot and never colour the picture.
     */
    private void updateFilterShader() {
        ItemStack filterItem = viewFinder.getDisplayedItem();
        DyeColor color = filterItem.isEmpty() ? null : ViewFinderBlockEntity.getFilterColor(filterItem);
        //0 means no filter; the alpha bit keeps black distinct from none
        this.tint = color == null ? 0 : 0xFF000000 | (color.getTextColor() & 0xFFFFFF);
        this.postShader = color == null ? null : VistaRenderTypes.getColoredShader(color);
    }

    @Nullable
    public Identifier getPostShader() {
        return postShader;
    }

    /**
     * Packed ARGB of the lens filter, 0 when there is none. The screen shader applies it while it
     * samples the frame: a post chain on the feed target ran and loaded fine, but never changed a
     * single pixel, so this is where the colour is actually applied.
     */
    public int getFilterTint() {
        return tint;
    }

    @Override
    public @Nullable VideoFrame getVideoFrame(
            TVBlockEntity tv, float partialTick, boolean shouldUpdate,
            Vec2i screenSize, Vec2i pixelEffectRes,
            int videoAnimationTick, boolean paused,
            IntAnimationState switchAnim, IntAnimationState staticAnim,
            boolean showsTime) {

        updateFilterShader();

        if (textureHandle == null || !lastScreenSize.equals(screenSize)) {
            this.textureHandle = LiveFeedTexturesManager.createHandle(
                    viewFinder.getBroadcastUUID(), screenSize);
            this.lastScreenSize = screenSize;
        }
        LiveFeedTexture tex = textureHandle.getTexture(null, shouldUpdate, showsTime);

        VideoFrame frame = null;
        if (tex != null && tex.hasRendered()) {
            CrtOverlay overlay = tex.getOverlay(paused);
            Identifier textureLocation = tex.getTextureLocation();
            frame = TvScreenVertexConsumers.getRenderTargetFrame(textureLocation,
                    overlay, pixelEffectRes, switchAnim, staticAnim, tint);
        }
        if (frame == null) {
            frame = TvScreenVertexConsumers.getNoiseFrame(pixelEffectRes, switchAnim);
        }
        return frame;
    }

}
