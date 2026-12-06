package net.mehvahdjukaar.vista.client.video_source;


import net.mehvahdjukaar.moonlight.api.set.BlocksColorAPI;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class LiveFeedVideoSource implements IVideoSource {

    private final ViewFinderBlockEntity viewFinder;
    private LiveFeedTexturesManager.Handle textureHandle;
    private Vec2i lastScreenSize = Vec2i.ZERO;
    private Identifier postShader = null;

    public LiveFeedVideoSource(ViewFinderBlockEntity viewFinder) {
        this.viewFinder = viewFinder;
    }

    public void onItemChanged() {
        ItemStack filterItem = viewFinder.getDisplayedItem();
        this.postShader = null;
        if (filterItem.isEmpty()) {
            return;
        }
        Item item = filterItem.getItem();
        DyeColor color = BlocksColorAPI.getColor(item);
        if (color != null) {
            this.postShader = VistaRenderTypes.getColoredShader(color);
        }
    }

    @Nullable
    public Identifier getPostShader() {
        return postShader;
    }

    @Override
    public @Nullable VideoFrame getVideoFrame(
            TVBlockEntity tv, float partialTick, boolean shouldUpdate,
            Vec2i screenSize, Vec2i pixelEffectRes,
            int videoAnimationTick, boolean paused,
            IntAnimationState switchAnim, IntAnimationState staticAnim,
            boolean showsTime) {

        if (textureHandle == null || !lastScreenSize.equals(screenSize)) {
            this.textureHandle = LiveFeedTexturesManager.createHandle(
                    viewFinder.getBroadcastUUID(), screenSize);
            this.lastScreenSize = screenSize;
        }
        LiveFeedTexture tex = textureHandle.getTexture(postShader, shouldUpdate, showsTime);

        VideoFrame frame = null;
        if (tex != null && tex.hasRendered()) {
            CrtOverlay overlay = tex.getOverlay(paused);
            Identifier textureLocation = tex.getTextureLocation();
            frame = TvScreenVertexConsumers.getRenderTargetFrame(textureLocation,
                    overlay, pixelEffectRes, switchAnim, staticAnim);
        }
        if (frame == null) {
            frame = TvScreenVertexConsumers.getNoiseFrame(pixelEffectRes, switchAnim);
        }
        return frame;
    }

}
