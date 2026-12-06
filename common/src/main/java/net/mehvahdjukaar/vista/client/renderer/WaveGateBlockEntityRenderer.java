package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mehvahdjukaar.moonlight.api.client.util.RotHlpr;
import net.mehvahdjukaar.vista.client.VistaRenderTypes;
import net.mehvahdjukaar.vista.common.wave_gate.WaveGateBlock;
import net.mehvahdjukaar.vista.common.wave_gate.WaveGateBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WaveGateBlockEntityRenderer
        implements BlockEntityRenderer<WaveGateBlockEntity, WaveGateBlockEntityRenderer.State> {

    public WaveGateBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        public BlockState blockState;
        public Vec3 center = Vec3.ZERO;
        public Vec3 cameraPos = Vec3.ZERO;
        public long gameTime;
        public float partialTick;
        public boolean powered;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WaveGateBlockEntity tile, State state, float partialTick,
                                   Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(tile, state, overlay);
        state.blockState = tile.getBlockState();
        state.powered = state.blockState.getValue(WaveGateBlock.POWERED);
        state.center = Vec3.atCenterOf(tile.getBlockPos()).add(0, 14 / 16f - 0.5, 0);
        state.cameraPos = cameraPos;
        state.gameTime = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
        state.partialTick = partialTick;
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.powered) return;

        Quaternionf facingRot = RotHlpr.rot(state.blockState.getValue(WaveGateBlock.FACING));

        Vector3f dir = state.cameraPos.subtract(state.center)
                .toVector3f()
                .normalize()
                .rotate(facingRot.get(new Quaternionf()).invert());

        float time = (state.gameTime + state.partialTick) * 0.08f;

        float baseWidth = 6 / 16f;
        float baseHeight = 3.5f / 16f;

        float width = baseWidth + (1 + Mth.sin(time * 1.97f + 1.3f)) * 0.01f;
        float height = baseHeight + (1 + Mth.cos(time * 2.171f + 4.7f)) * 0.02f;

        int light = Brightness.FULL_BRIGHT.pack();

        poseStack.pushPose();
        poseStack.translate(0.5, 14 / 16f, 0.5);
        poseStack.mulPose(facingRot);
        poseStack.mulPose(Axis.XP.rotation((float) (Mth.PI - Mth.atan2(dir.y(), dir.z()))));

        final float w = width;
        final float h = height;
        collector.submitCustomGeometry(poseStack, VistaRenderTypes.WAVE_PARTICLE, (pose, buffer) -> {
            float u0 = 2 / 16f, v0 = 8 / 16f, u1 = 14 / 16f, v1 = 15 / 16f;
            int lu = light & 0xFFFF;
            int lv = (light >> 16) & 0xFFFF;
            quad(buffer, pose, -w, -h, w, h, u0, v0, u1, v1, lu, lv);
        });

        poseStack.popPose();
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose,
                             float x0, float y0, float x1, float y1,
                             float u0, float v0, float u1, float v1,
                             int lu, int lv) {
        //these atlas uvs are written by hand and go through with the texture's own convention,
        //same as the hand built screen and mirror quads
        buffer.addVertex(pose, x0, y1, 0).setColor(255, 255, 255, 255).setUv(u1, v0).setUv2(lu, lv);
        buffer.addVertex(pose, x1, y1, 0).setColor(255, 255, 255, 255).setUv(u0, v0).setUv2(lu, lv);
        buffer.addVertex(pose, x1, y0, 0).setColor(255, 255, 255, 255).setUv(u0, v1).setUv2(lu, lv);
        buffer.addVertex(pose, x0, y0, 0).setColor(255, 255, 255, 255).setUv(u1, v1).setUv2(lu, lv);
    }
}
