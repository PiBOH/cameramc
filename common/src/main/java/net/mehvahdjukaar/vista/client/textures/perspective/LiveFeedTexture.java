package net.mehvahdjukaar.vista.client.textures.perspective;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mehvahdjukaar.moonlight.api.client.PostShadersHelper;
import net.mehvahdjukaar.moonlight.api.client.texture_renderer.DynamicTextureRenderer;
import net.mehvahdjukaar.vista.VistaMod;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.CrtOverlay;
import net.mehvahdjukaar.vista.client.SlidingWindowCounter;
import net.mehvahdjukaar.vista.client.renderer.ScreenDebugText;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import net.mehvahdjukaar.vista.common.broadcast.BroadcastManager;
import net.mehvahdjukaar.vista.common.cassette.IBroadcastSource;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;

public class LiveFeedTexture extends PerspectiveTexture {

    private static final PostShadersHelper.Group POSTERIZE_GROUP = new PostShadersHelper.Group(
            VistaMod.res("1"), 0
    );

    private static final PostShadersHelper.Group LENS_EFFECTS_GROUP = new PostShadersHelper.Group(
            VistaMod.res("0"), 1
    );

    // ids of files in assets/vista/post_effect/
    private static final Identifier CAMERA_POST_PIPELINE = VistaMod.res("posterize_camera");

    @Nullable
    private Identifier extraPostChainID;
    private boolean disconnected = false;
    private boolean showsTime = false;
    private boolean hasRendered = false;

    private enum RefType {
        LIVE, PAUSED
    }

    private final SlidingWindowCounter<RefType> references =
            new SlidingWindowCounter<>(Duration.ofSeconds(3), Duration.ofSeconds(1));

    public LiveFeedTexture(Identifier resourceLocation, int width, int height, UUID id) {
        super(resourceLocation, width, height, id);
        this.extraPostChainID = null;
    }

    /**
     * A dynamic texture empties its target before it calls the drawing function, and the drawing
     * function is the one that decides whether to draw. While the scheduler lived inside the draw,
     * a skipped update left the target cleared until the next one: the screen showed the feed for a
     * frame and then black, at the update rate, which is the flicker a viewer sees. The scheduler
     * gates the tick itself now, so a skipped update simply keeps the last picture on screen.
     */
    @Override
    protected void drawNow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || !mc.isGameLoadFinished() || mc.level == null) return;
        LiveFeedTexturesManager.SCHEDULER.get().runIfShouldUpdate(getTextureLocation(), super::drawNow);
    }

    @Override
    protected void refresh() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!mc.isGameLoadFinished() || level == null) return;

        ScreenDebugText.recordUpdate(getAssociatedUUID());
        BroadcastManager manager = BroadcastManager.getInstance(level);
        IBroadcastSource provider = manager.getBroadcast(getAssociatedUUID(), true); //touch the feed to make sure it's still valid and linked
        if (!(provider instanceof ViewFinderBlockEntity vf)) {
            setDisconnected(true);
            return;
        }
        //the client holds a single level, so a finder from another dimension would be drawn as this
        //world at those coordinates, which looks like a mirror of what the viewer already sees
        if (vf.getLevel() == null || vf.getLevel().dimension() != level.dimension()) {
            setDisconnected(true);
            return;
        }
        setDisconnected(false);

        VistaLevelRenderer.render(this, vf);
        hasRendered = true;

        if (showsTime() || VistaMod.isFunny()) {
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd HH:mm:ss");
            String cctvTimestamp = now.format(formatter);
            drawText(this, cctvTimestamp, 2, 4, false, true);
        }

        if (VistaMod.isFunny()) {
            drawOverlay(this, VistaModClient.LL_OVERLAY);
        }
    }

    public void markReferenced(boolean requiresUpdate) {
        references.record(requiresUpdate ? RefType.LIVE : RefType.PAUSED);
    }

    public CrtOverlay getOverlay(boolean wantPaused) {
        if (isDisconnected()) return CrtOverlay.DISCONNECT;
        int paused = references.getCount(RefType.PAUSED);
        int live = references.getCount(RefType.LIVE);
        if (live == 0 && paused != 0) {
            return CrtOverlay.PAUSE;
        }
        if (paused == 0 || !wantPaused) {
            return CrtOverlay.NONE;
        }
        return CrtOverlay.PAUSE_PLAY;
    }

    public boolean showsTime() {
        return showsTime;
    }

    public void setShowsTime(boolean showsTime) {
        this.showsTime = showsTime;
    }

    public boolean isDisconnected() {
        return disconnected;
    }

    public boolean hasRendered() {
        return hasRendered;
    }

    public void setDisconnected(boolean inactive) {
        this.disconnected = inactive;
    }

    @Override
    public void applyPostChain() {
        if (isClosed()) {
            VistaMod.LOGGER.error("apply post on closed");
            return;
        }
        ShaderManager shaderManager = Minecraft.getInstance().getShaderManager();
        if (shaderManager == null) return;
        RenderTarget target = getRenderTarget();
        //26.1's shader manager owns the chains it hands out. Storing one here and closing it on a
        //reload left a closed chain (and its closed buffers) in its cache, and the next process
        //died with "Buffer already closed". Resolve the current chain on every use instead.
        processChain(shaderManager, CAMERA_POST_PIPELINE, target);
        if (extraPostChainID != null) {
            processChain(shaderManager, extraPostChainID, target);
        }
    }

    private static void processChain(ShaderManager shaderManager, Identifier chainId, RenderTarget target) {
        PostChain chain = loadChain(shaderManager, chainId);
        if (chain != null) {
            chain.process(target, GraphicsResourceAllocator.UNPOOLED);
        }
    }

    @Nullable
    private static PostChain loadChain(ShaderManager shaderManager, Identifier id) {
        try {
            return shaderManager.getPostChain(id, LevelTargetBundle.MAIN_TARGETS);
        } catch (RuntimeException e) {
            VistaMod.LOGGER.warn("Failed to load shader: {}", id, e);
            return null;
        }
    }

    public boolean setPostChain(@Nullable Identifier newPostChainId) {
        Identifier currentShader = this.extraPostChainID;
        if (Objects.equals(currentShader, newPostChainId)) {
            return false;
        }
        this.extraPostChainID = newPostChainId;
        return true;
    }

    @Override
    public void close() {
        super.close();
    }

    private static void drawText(LiveFeedTexture target, String text,
                                 int x, int y, boolean shadow, boolean background) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int backColor = !background ? 0 : (int) (0.25F * 255.0F) << 24;

        float scale = TVBlockEntityPixelScale(target);
        // text is laid out in feed pixels, the gui box of the dynamic texture renderer is 16 wide
        Matrix4f matrix = new Matrix4f().scale(scale, scale, 1.0F);

        DynamicTextureRenderer.drawAsInGUI(target, (pose, collector) -> {
            font.drawInBatch(text, x, y, -1, shadow, matrix,
                    mc.renderBuffers().bufferSource(), Font.DisplayMode.NORMAL, backColor,
                    LightCoordsUtil.FULL_BRIGHT);
        });
    }

    private static float TVBlockEntityPixelScale(LiveFeedTexture target) {
        return TVBlockEntity.MIN_SCREEN_PIXEL_SIZE * ClientConfigs.LIVE_FEED_RESOLUTION_SCALE.get()
                * 16.0F / target.getWidth();
    }

    private static void drawOverlay(LiveFeedTexture target, Identifier overlayTexture) {
        DynamicTextureRenderer.drawAsInGUI(target, (PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector) ->
                collector.submitCustomGeometry(pose, RenderTypes.text(overlayTexture), (p, buffer) -> {
                    buffer.addVertex(p, 0.0F, 16.0F, 0.0F).setColor(-1).setUv(0.0F, 1.0F).setLight(LightCoordsUtil.FULL_BRIGHT);
                    buffer.addVertex(p, 16.0F, 16.0F, 0.0F).setColor(-1).setUv(1.0F, 1.0F).setLight(LightCoordsUtil.FULL_BRIGHT);
                    buffer.addVertex(p, 16.0F, 0.0F, 0.0F).setColor(-1).setUv(1.0F, 0.0F).setLight(LightCoordsUtil.FULL_BRIGHT);
                    buffer.addVertex(p, 0.0F, 0.0F, 0.0F).setColor(-1).setUv(0.0F, 0.0F).setLight(LightCoordsUtil.FULL_BRIGHT);
                }));
    }
}
