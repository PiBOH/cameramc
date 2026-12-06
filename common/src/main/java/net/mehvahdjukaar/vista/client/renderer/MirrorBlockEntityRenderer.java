package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mehvahdjukaar.candlelight.api.VirtualOverride;
import net.mehvahdjukaar.moonlight.api.client.util.LOD;
import net.mehvahdjukaar.moonlight.api.client.util.VertexUtil;
import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.client.MirrorReflection;
import net.mehvahdjukaar.vista.client.VistaRenderTypes;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorReflectionTexture;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorTextureManager;
import net.mehvahdjukaar.vista.common.mirror.MirrorBlock;
import net.mehvahdjukaar.vista.common.mirror.MirrorBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Brightness;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class MirrorBlockEntityRenderer
        implements BlockEntityRenderer<MirrorBlockEntity, MirrorBlockEntityRenderer.State> {

    private static final float SURFACE_OFFSET = 0.01f;

    public static class State extends BlockEntityRenderState {
        public BlockState blockState;
        public Direction facing = Direction.NORTH;
        public Vec3 cameraPos = Vec3.ZERO;
        public Vec3 debugPos = Vec3.ZERO;
        public float recession;
        public float width;
        public float height;
        public int light;
        public boolean debug;
        @Nullable
        public MirrorReflectionTexture texture;
        @Nullable
        public UUID debugId;
    }

    public MirrorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return ClientConfigs.MIRROR_RENDER_DISTANCE.get();
    }

    @VirtualOverride("neoforge")
    public AABB getRenderBoundingBox(MirrorBlockEntity tile) {
        AABB aabb = new AABB(tile.getBlockPos());
        Direction dir = tile.getBlockState().getValue(MirrorBlock.FACING);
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
    public void extractRenderState(MirrorBlockEntity blockEntity, State state, float partialTick,
                                   Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(blockEntity, state, overlay);
        state.blockState = blockEntity.getBlockState();
        state.facing = state.blockState.getValue(MirrorBlock.FACING);
        state.cameraPos = cameraPos;
        state.debugPos = Vec3.atCenterOf(blockEntity.getBlockPos()).add(0, 1.5, 0);
        state.debugId = blockEntity.getId();
        state.debug = ClientConfigs.rendersDebug();
        state.texture = null;

        double recession = MirrorBlock.surfaceRecession(state.blockState);
        state.recession = (float) recession;

        boolean onSubLevel = false;

        LOD lod = LOD.at(blockEntity);
        if (!onSubLevel && lod.isPlaneCulled(state.facing, (float) (0.5 - recession), 1.5f, 0f)) return;

        var normalStep = state.facing.step();
        Vec3 normal = new Vec3(normalStep.x, normalStep.y, normalStep.z);
        Vec3 planePoint = Vec3.atCenterOf(blockEntity.getBlockPos()).add(normal.scale(0.5 - recession));

        Minecraft mc = Minecraft.getInstance();
        Camera mainCamera = mc.gameRenderer.mainCamera;
        Vec3 eyeLocal = mainCamera.position();
        MirrorReflection reflection = MirrorReflection.compute(planePoint, normal, eyeLocal);

        if (!reflection.viewerInFront()) {
            return;
        }

        Vec2i connection = blockEntity.getConnectedCount();
        state.width = connection.x();
        state.height = connection.y();

        // depth > 0 means we're inside another mirror's reflection
        int depth = VistaLevelRenderer.getCurrentDepth();
        MirrorReflectionTexture text;

        if (depth == 0) {
            Vec2i screenSize = blockEntity.getScreenPixelSize();
            Vec3 eye = eyeLocal.add(VistaLevelRenderer.getMainBobEyeOffset());
            int texLod = onSubLevel
                    ? MirrorTextureManager.distanceLod(eyeLocal, blockEntity.getBlockPos())
                    : MirrorTextureManager.distanceLod(lod);
            text = MirrorTextureManager.getMirrorTexture(blockEntity, screenSize, eye, texLod);
        } else {
            text = resolveNestedTexture(blockEntity, eyeLocal, depth);
        }

        if (text == null) return;

        Level level = blockEntity.getLevel();
        int skyBrightness = level.getBrightness(LightLayer.SKY, blockEntity.getBlockPos().relative(state.facing));
        state.light = new Brightness(15, skyBrightness).pack();
        state.texture = text;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState cameraState) {
        MirrorReflectionTexture text = state.texture;
        if (text == null) return;

        float w = state.width;
        float h = state.height;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 - state.facing.toYRot()));

        float zFightOffset = VistaLevelRenderer.needsManualSurfaceOffset() ? SURFACE_OFFSET : 0f;
        poseStack.translate(0, 0, -0.5 + state.recession - zFightOffset);

        var renderType = VistaRenderTypes.mirrorMaterial(text.getTextureLocation(), (int) w, (int) h);
        int light = state.light;
        //the lambda runs at draw time with a snapshot of the pose, so it must not touch this stack
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            float inset = 1f / 16f;
            addQuad(buffer, pose,
                    0.5f - w + inset, -0.5f + inset, 0.5f - inset, h - 0.5f - inset,
                    1f, 1f, 0f, 0f,
                    VertexUtil.lightU(light), VertexUtil.lightV(light));
        });

        poseStack.popPose();

        if (state.debug && state.debugId != null) {
            ScreenDebugText.draw(state.debugId, MirrorTextureManager.SCHEDULER.get(), state.debugPos,
                    text.getWidth() + "x" + text.getHeight(),
                    "depth " + text.getRecursionDepth());
        }
    }

    private static void addQuad(VertexConsumer builder, PoseStack.Pose pose,
                                float x0, float y0, float x1, float y1,
                                float u0, float v0, float u1, float v1,
                                int lu, int lv) {
        Vector3f normal = pose.normal().transform(new Vector3f(0, 0, -1));
        vert(builder, pose, x0, y1, u1, v0, lu, lv, normal);
        vert(builder, pose, x1, y1, u0, v0, lu, lv, normal);
        vert(builder, pose, x1, y0, u0, v1, lu, lv, normal);
        vert(builder, pose, x0, y0, u1, v1, lu, lv, normal);
    }

    private static void vert(VertexConsumer builder, PoseStack.Pose pose,
                             float x, float y, float u, float v,
                             int lu, int lv, Vector3f normal) {
        builder.addVertex(pose, x, y, 0);
        builder.setColor(255, 255, 255, 255);
        //see TvBlockEntityRenderer#vert: the reflection is sampled as a whole texture, no flip
        builder.setUv(u, v);
        builder.setOverlay(OverlayTexture.NO_OVERLAY);
        builder.setUv2(lu, lv);
        builder.setNormal(normal.x, normal.y, normal.z);
    }

    @Nullable
    private MirrorReflectionTexture resolveNestedTexture(MirrorBlockEntity blockEntity,
                                                          Vec3 eye, int depth) {
        ClientConfigs.MirrorRecursionMode mode = ClientConfigs.MIRROR_RECURSION_MODE.get();
        Vec2i screenSize = blockEntity.getScreenPixelSize();
        switch (mode) {
            case OFF:
                return null;
            case SHARED: {
                int sharedLod = MirrorTextureManager.distanceLod(blockEntity);
                MirrorReflectionTexture shared =
                        MirrorTextureManager.getMirrorTexture(blockEntity.getId(), screenSize, sharedLod);
                if (shared != null && shared.hasRenderedOnce()) return shared;
                return MirrorTextureManager.getMirrorTexture(blockEntity, screenSize, eye, sharedLod);
            }
            case RECURSIVE: {
                int maxDepth = ClientConfigs.MIRROR_MAX_RECURSION_DEPTH.get();
                if (depth > maxDepth) return null;
                List<UUID> chain = VistaLevelRenderer.getCurrentMirrorChain();
                return MirrorTextureManager.getMirrorTextureForChain(
                        blockEntity, screenSize, eye, depth, chain);
            }
            default:
                return null;
        }
    }
}
