package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.function.UnaryOperator;

/**
 * One frame to draw on a screen. 26.1 geometry is submitted with a {@link RenderType} instead of a
 * buffer source, so a video source hands back the type and, when it animates a strip, a wrapper that
 * rewrites the UVs of the vertices the renderer emits.
 */
public final class VideoFrame {

    private final RenderType renderType;
    private final UnaryOperator<VertexConsumer> decorate;

    private VideoFrame(RenderType renderType, UnaryOperator<VertexConsumer> decorate) {
        this.renderType = renderType;
        this.decorate = decorate;
    }

    public static VideoFrame of(RenderType renderType) {
        return new VideoFrame(renderType, UnaryOperator.identity());
    }

    public static VideoFrame of(RenderType renderType, UnaryOperator<VertexConsumer> decorate) {
        return new VideoFrame(renderType, decorate);
    }

    public RenderType renderType() {
        return this.renderType;
    }

    public VertexConsumer decorate(VertexConsumer buffer) {
        return this.decorate.apply(buffer);
    }
}
