package net.mehvahdjukaar.vista.mixins;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccessor {

    @Accessor("initialized")
    void vista$setInitialized(boolean initialized);

    @Accessor("depthFar")
    void vista$setDepthFar(float depthFar);

    @Accessor("fov")
    void vista$setFov(float fov);

    @Accessor("hudFov")
    void vista$setHudFov(float hudFov);

    @Accessor("projection")
    Projection vista$getProjection();

    @Accessor("cullFrustum")
    Frustum vista$getCullFrustum();

    @Invoker("prepareCullFrustum")
    void vista$prepareCullFrustum(Matrix4fc modelViewMatrix, Matrix4f projectionMatrix, Vec3 cameraPos);
}
