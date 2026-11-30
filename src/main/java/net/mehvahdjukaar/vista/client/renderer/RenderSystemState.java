package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * The slice of global render state a feed render pushes aside.
 * <p>
 * 1.21.11 keeps the projection, the fog and the light directions in GPU buffers, so this hands
 * back the same immutable {@link GpuBufferSlice} handles instead of the matrices and floats the
 * old {@code RenderSystem} stored in fields. Nothing is copied out of the buffers: the handles are
 * replaced with new ones by whoever draws next, which is exactly what makes capturing them cheap.
 */
public record RenderSystemState(
        GpuBufferSlice projectionMatrixBuffer,
        ProjectionType projectionType,
        GpuBufferSlice savedProjectionMatrixBuffer,
        ProjectionType savedProjectionType,
        Matrix4f modelViewMatrix,
        Matrix4fStack modelViewStack,
        @Nullable GpuBufferSlice shaderFog,
        @Nullable GpuBufferSlice shaderLights) {

    public static RenderSystemState capture() {
        return new RenderSystemState(
                RenderSystem.getProjectionMatrixBuffer(),
                RenderSystem.getProjectionType(),
                RenderSystem.savedProjectionMatrixBuffer,
                RenderSystem.savedProjectionType,
                new Matrix4f(RenderSystem.getModelViewMatrix()),
                // clone() is declared on Object, so the stack has to be cast back by hand
                (Matrix4fStack) RenderSystem.getModelViewStack().clone(),
                RenderSystem.getShaderFog(),
                RenderSystem.getShaderLights());
    }

    public void apply() {
        RenderSystem.getModelViewStack().set(modelViewStack);
        RenderSystem.setProjectionMatrix(projectionMatrixBuffer, projectionType);
        if (shaderFog != null) RenderSystem.setShaderFog(shaderFog);
        if (shaderLights != null) RenderSystem.setShaderLights(shaderLights);
        // The backup pair is what the level renderer restores from at the end of the frame,
        // so it has to travel with the rest of the state.
        RenderSystem.savedProjectionMatrixBuffer = savedProjectionMatrixBuffer;
        RenderSystem.savedProjectionType = savedProjectionType;
    }
}
