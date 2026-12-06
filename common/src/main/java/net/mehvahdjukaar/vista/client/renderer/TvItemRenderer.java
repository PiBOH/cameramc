package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.MapCodec;
import net.mehvahdjukaar.vista.client.textures.TvScreenVertexConsumers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.util.Brightness;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * The TV item used to be drawn by Moonlight's ItemStackRenderer, which 26.1 removed in favour of
 * special model renderers picked by the item model json. This draws the screen quad that sits on the
 * block model the composite leaves to the item itself.
 */
public class TvItemRenderer implements SpecialModelRenderer<Void> {

    public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

    private static final float SCREEN_HALF_SIZE = 6 / 16f;

    public TvItemRenderer(SpecialModelRenderer.BakingContext context) {
    }

    @Override
    @Nullable
    public Void extractArgument(ItemStack stack) {
        return null;
    }

    @Override
    public void submit(Void argument, PoseStack poseStack, SubmitNodeCollector collector,
                       int light, int overlay, boolean foil, int outlineColor) {
        VideoFrame frame = TvScreenVertexConsumers.getSmileTapeFrame(Minecraft.getInstance().player);
        if (frame == null) return;

        int packedLight = new Brightness(15, Brightness.unpack(light).sky()).pack();

        poseStack.pushPose();
        // the item transform centres the block model by -0.5, so this pose is still block space:
        // (0.5, 0.5) is the centre of the cube's north face, slightly in front of z = 0
        poseStack.translate(0.5, 0.5, -0.005f);
        collector.submitCustomGeometry(poseStack, frame.renderType(), (pose, buffer) -> {
            VertexConsumer vc = frame.decorate(buffer);
            TvBlockEntityRenderer.addQuad(vc, pose,
                    -SCREEN_HALF_SIZE, -SCREEN_HALF_SIZE, SCREEN_HALF_SIZE, SCREEN_HALF_SIZE, packedLight);
        });
        poseStack.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> consumer) {
        consumer.accept(new Vector3f(-0.5f, -0.5f, -0.5f));
        consumer.accept(new Vector3f(0.5f, 0.5f, 0.5f));
    }

    public static class Unbaked implements SpecialModelRenderer.Unbaked<Void> {

        @Override
        public SpecialModelRenderer<Void> bake(SpecialModelRenderer.BakingContext context) {
            return new TvItemRenderer(context);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Void>> type() {
            return CODEC;
        }
    }
}
