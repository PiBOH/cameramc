package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mehvahdjukaar.candlelight.api.VirtualOverride;
import net.mehvahdjukaar.moonlight.api.client.util.LOD;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.client.textures.ScreenFit;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager;
import net.mehvahdjukaar.vista.client.video_source.BroadcastVideoSource;
import net.mehvahdjukaar.vista.client.video_source.IVideoSource;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TvBlockEntityRenderer
        implements BlockEntityRenderer<TVBlockEntity, TvBlockEntityRenderer.State> {

    private static final Map<BlockState, List<BlockStateModelPart>> BOX_MODEL_CACHE = new HashMap<>();

    public static class State extends BlockEntityRenderState {
        public BlockState blockState;
        public Vec3 cameraPos = Vec3.ZERO;
        public Vec3 debugPos = Vec3.ZERO;
        public Vec2 screenCenter = Vec2.ZERO;
        public Vec2i screenSize = TVBlockEntity.MIN_SCREEN_PIXEL_SIZE_VEC;
        public Vec2i pixelEffectRes = TVBlockEntity.MIN_SCREEN_PIXEL_SIZE_VEC;
        public double screenZ = -0.505;
        public float quadW;
        public float quadH;
        public float uInset;
        public float vInset;
        public int light;
        // a TV screen is drawn even when its section is not visible (shouldRenderOffScreen). In a
        // feed that left the screen floating without its wooden box, so the block model is submitted
        // again only when the section itself is missing from the current pass.
        @Nullable
        public BlockModelRenderState boxModel;
        @Nullable
        public VideoFrame frame;
        @Nullable
        public UUID debugId;
        @Nullable
        public String debugExtra;
    }

    public TvBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 128; //very high, we then throttle based off the tv size
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return PlatHelper.getPlatform().isFabric();
    }

    @VirtualOverride("neoforge")
    public AABB getRenderBoundingBox(TVBlockEntity tile) {
        AABB aabb = new AABB(tile.getBlockPos());
        Direction dir = tile.getBlockState().getValue(TVBlock.FACING);
        Vec2i connection = tile.getConnectedCount();
        float width = connection.x();
        float height = connection.y();
        if (dir == Direction.EAST) {
            return aabb.expandTowards(0, height - 1, -width + 1);
        } else if (dir == Direction.WEST) {
            return aabb.expandTowards(0, height - 1, width - 1);
        } else if (dir == Direction.NORTH) {
            return aabb.expandTowards(-width + 1, height - 1, 0);
        } else if (dir == Direction.SOUTH) {
            return aabb.expandTowards(width - 1, height - 1, 0);
        }
        return aabb;
    }

    @Override
    public void extractRenderState(TVBlockEntity tile, State state, float partialTick,
                                   Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(tile, state, overlay);
        state.cameraPos = cameraPos;
        state.blockState = tile.getBlockState();
        state.debugPos = Vec3.atCenterOf(tile.getBlockPos()).add(0, 1.5, 0);
        state.debugId = null;
        state.debugExtra = null;
        state.frame = null;
        state.boxModel = null;

        Direction dir = state.blockState.getValue(TVBlock.FACING);
        Level level = tile.getLevel();
        int skyBrightness = level.getBrightness(LightLayer.SKY, tile.getBlockPos().relative(dir));
        state.light = new Brightness(15, skyBrightness).pack();

        //always during a feed: isSectionCompiledAndVisible answers true for the pinned sections the
        //feed renders, so it cannot tell whether that pass actually draws this block model
        if (VistaLevelRenderer.isRenderingLiveFeed()) {
            state.boxModel = createBoxModel(state.blockState);
        }

        // node and wires show regardless of the screen being on
        if (!tile.isScreenOn(partialTick)) return;

        LOD lod = LOD.at(tile);
        Vec2i screenSize = tile.getScreenPixelSize();
        Vec2 screenCenter = tile.getScreenBlockCenter();
        int max = Math.max(screenSize.x(), screenSize.y());

        if (lod.isPlaneCulled(dir, 0.5f, max / 16f * 1.5f, 0f)) return;
        float length = tile.getConnectedCount().lengthSquared();

        if (length <= 1 && !lod.isMedium()) {
            return;
        }
        if (length <= 4 && !lod.isFar()) {
            return;
        }

        state.screenSize = screenSize;
        state.screenCenter = screenCenter;
        //the block model's front face sits on this exact plane: without a nudge to the front the
        //screen is coplanar with it and the two flicker against each other. 26.1 lets block entity
        //geometry and the block model be submitted separately, so the layering transform alone is
        //not enough to settle the depth
        state.screenZ = -0.505;

        boolean paused = tile.isPaused();
        boolean shouldUpdate = !paused && lod.within(ClientConfigs.UPDATE_DISTANCE.get());
        IntAnimationState switchAnim = tile.fadeAnimation;
        IntAnimationState staticAnim = tile.endermanLook.animation;
        int videoTicks = tile.getPlaybackTicks();
        boolean showsTime = tile.showsTime();

        IVideoSource videoSource = tile.getVideoSource();
        Vec2i effectRes = ClientConfigs.SCALE_PIXELS.get()
                ? screenSize : TVBlockEntity.MIN_SCREEN_PIXEL_SIZE_VEC;
        //a live feed is a render of the world, so a small screen has very few texels; cassette art is
        //authored at the shared size and stays untouched
        state.pixelEffectRes = videoSource instanceof BroadcastVideoSource
                ? boosted(effectRes, LiveFeedTexturesManager.screenBoost(screenSize))
                : effectRes;

        float quadW = screenSize.x() / 32f;
        float quadH = screenSize.y() / 32f;

        ScreenFit.Bounds fit = videoSource.getScreenFit()
                .computeBounds(screenSize.x() / (float) screenSize.y());
        state.uInset = (1 - fit.uScale()) / 2f;
        state.vInset = (1 - fit.vScale()) / 2f;
        state.quadW = quadW * fit.quadScaleX();
        state.quadH = quadH * fit.quadScaleY();

        state.frame = videoSource.getVideoFrame(tile, partialTick, shouldUpdate,
                screenSize, state.pixelEffectRes, videoTicks, paused,
                switchAnim, staticAnim, showsTime);

        if (ClientConfigs.rendersDebug() && videoSource instanceof BroadcastVideoSource broadcast) {
            float endermanAnim = tile.endermanLook.animation.getValue(partialTick);
            state.debugId = broadcast.uuid();
            state.debugExtra = endermanAnim != 0 ? "p " + endermanAnim : null;
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState cameraState) {
        BlockModelRenderState box = state.boxModel;
        if (box != null) {
            box.submit(poseStack, collector, state.light, OverlayTexture.NO_OVERLAY, 0);
        }

        VideoFrame frame = state.frame;
        if (frame != null) {
            Direction dir = state.blockState.getValue(TVBlock.FACING);

            poseStack.pushPose();
            poseStack.translate(0.5, 0.5, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - dir.toYRot()));
            poseStack.translate(-state.screenCenter.x, state.screenCenter.y, state.screenZ);

            float quadW = state.quadW;
            float quadH = state.quadH;
            float uInset = state.uInset;
            float vInset = state.vInset;
            int light = state.light;

            //26.1 snapshots the pose when the geometry is submitted, so the lambda has to draw with
            //the pose it is handed and not with this stack, which is empty by the time it runs
            collector.submitCustomGeometry(poseStack, frame.renderType(), (pose, buffer) -> {
                VertexConsumer vc = frame.decorate(buffer);
                addQuad(vc, pose, -quadW, -quadH, quadW, quadH,
                        uInset, vInset, 1 - uInset, 1 - vInset, light);
            });

            poseStack.popPose();
        }

        if (state.debugId != null) {
            ScreenDebugText.draw(state.debugId, LiveFeedTexturesManager.SCHEDULER.get(),
                    state.debugPos, state.debugExtra);
        }
    }

    private static Vec2i boosted(Vec2i size, float boost) {
        if (boost == 1f) return size;
        return new Vec2i(Math.round(size.x() * boost), Math.round(size.y() * boost));
    }

    private static BlockModelRenderState createBoxModel(BlockState state) {
        //one baked variant per state: a television box has no random model parts
        List<BlockStateModelPart> parts = BOX_MODEL_CACHE.computeIfAbsent(state, s -> {
            Minecraft mc = Minecraft.getInstance();
            BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(s);
            List<BlockStateModelPart> collected = new ArrayList<>();
            model.collectParts(RandomSource.create(0L), collected);
            return List.copyOf(collected);
        });
        BlockModelRenderState renderState = new BlockModelRenderState();
        renderState.setupModel(new Matrix4f(), false).addAll(parts);
        return renderState;
    }

    public static void addQuad(VertexConsumer builder, PoseStack.Pose pose,
                               float x0, float y0,
                               float x1, float y1,
                               int light) {
        addQuad(builder, pose, x0, y0, x1, y1, 0, 0, 1, 1, light);
    }

    public static void addQuad(VertexConsumer builder, PoseStack.Pose pose,
                               float x0, float y0,
                               float x1, float y1,
                               float u0, float v0,
                               float u1, float v1,
                               int light) {
        int lu = light & 0xFFFF;
        int lv = (light >> 16) & 0xFFFF;
        Vector3f normal = pose.normal().transform(new Vector3f(0, 0, -1));
        vert(builder, pose, x0, y1, u1, v0, lu, lv, normal);
        vert(builder, pose, x1, y1, u0, v0, lu, lv, normal);
        vert(builder, pose, x1, y0, u0, v1, lu, lv, normal);
        vert(builder, pose, x0, y0, u1, v1, lu, lv, normal);
    }

    private static void vert(VertexConsumer builder, PoseStack.Pose pose,
                             float x, float y,
                             float u, float v,
                             int lu, int lv, Vector3f normal) {
        //not chained because of MC263524
        builder.addVertex(pose, x, y, 0);
        builder.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        //26.1 keeps the v convention the 1.21 implementation used: the quad winds v=0 on its top
        //edge and the texture is sampled top down, so the uv goes through untouched. the crt shader
        //derives the frame row from this uv, so a flip here would mirror and misplace the frame
        builder.setUv(u, v);
        builder.setOverlay(OverlayTexture.NO_OVERLAY);
        builder.setUv2(lu, lv);
        builder.setNormal(normal.x, normal.y, normal.z);
    }

}
