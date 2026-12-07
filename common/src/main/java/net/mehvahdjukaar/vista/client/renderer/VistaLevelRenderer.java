package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mehvahdjukaar.moonlight.api.misc.WeakHashSet;
import net.mehvahdjukaar.moonlight.api.util.math.EntityAngles;
import net.mehvahdjukaar.moonlight.core.client.DummyCamera;
import net.mehvahdjukaar.vista.client.VistaClientPlatStuff;
import net.mehvahdjukaar.vista.client.chunk_tracking.IPinnableRenderSection;
import net.mehvahdjukaar.vista.client.textures.perspective.MirrorReflectionTexture;
import net.mehvahdjukaar.vista.client.textures.perspective.PerspectiveTexture;
import net.mehvahdjukaar.vista.common.mirror.MirrorBlockEntity;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.mehvahdjukaar.vista.integration.CompatHandler;
import net.mehvahdjukaar.vista.mixins.CameraAccessor;
import net.mehvahdjukaar.vista.mixins.LevelRendererAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoCollector;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Draws a second view of the level into a perspective texture.
 * <p>
 * 26.1 splits the level render into extract (camera, entities, chunk draw lists) and a frame graph
 * execution, both reachable with a caller supplied {@link Camera}. The frame graph always imports
 * {@code Minecraft.getMainRenderTarget()} as its main target, so {@link #getFeedTarget()} is what the
 * {@code Minecraft#getMainRenderTarget} mixin answers with while a feed is being drawn.
 */
public class VistaLevelRenderer {

    private static final Set<Object> MANAGED_STATES = new WeakHashSet<>();
    private static final Object STATES_LOCK = new Object();
    private static final Deque<RenderFrame> RENDER_STACK = new ArrayDeque<>();
    private static final List<FeedCamera> DUMMY_CAMERA_POOL = new ArrayList<>();
    private static final Map<Object, Vec3> LAST_OFF_AXIS_EYE = new WeakHashMap<>();

    private static ResourceKey<Level> lastLevel = null;
    private static Vec3 mainBobEyeOffset = Vec3.ZERO;

    @Nullable
    private static RenderTarget feedTarget = null;
    @Nullable
    private static ProjectionMatrixBuffer projectionBuffer = null;
    @Nullable
    private static FogRenderer fogRenderer = null;

    /**
     * Target the current feed is being drawn into, or null when the main view is rendering.
     * Read by the {@code Minecraft#getMainRenderTarget} mixin.
     */
    @Nullable
    public static RenderTarget getFeedTarget() {
        return feedTarget;
    }

    public static boolean isRenderingLiveFeed() {
        return !RENDER_STACK.isEmpty();
    }

    public static boolean isRenderingMirrorReflection() {
        RenderFrame top = RENDER_STACK.peek();
        return top != null && top.isMirror();
    }

    public static boolean isRenderingCameraFeed() {
        RenderFrame top = RENDER_STACK.peek();
        return top != null && !top.isMirror();
    }

    public static boolean needsManualSurfaceOffset() {
        if (isRenderingLiveFeed()) return true;
        return false;
    }

    public static void captureMainBobEyeOffset(Camera camera, Matrix4f bobPose) {
        Vector3f off = new Matrix4f(bobPose).invert().getTranslation(new Vector3f());
        camera.rotation().transform(off);
        mainBobEyeOffset = new Vec3(off.x, off.y, off.z);
    }

    public static Vec3 getMainBobEyeOffset() {
        return mainBobEyeOffset;
    }

    public static boolean isViewFinderRenderingLiveFeed(ViewFinderBlockEntity vf) {
        for (RenderFrame f : RENDER_STACK) {
            if (f.owner == vf) return true;
        }
        return false;
    }

    public static boolean isFeedOnRenderStack(UUID broadcastUuid) {
        for (RenderFrame f : RENDER_STACK) {
            if (f.owner instanceof ViewFinderBlockEntity vf && broadcastUuid.equals(vf.getBroadcastUUID())) {
                return true;
            }
        }
        return false;
    }

    public static int getCurrentDepth() {
        RenderFrame top = RENDER_STACK.peek();
        if (top == null) return 0;
        if (!top.isMirror()) return 1;
        return top.textureRecursionDepth + 1;
    }

    public static List<UUID> getCurrentMirrorChain() {
        RenderFrame top = RENDER_STACK.peek();
        if (top == null || !(top.owner instanceof MirrorBlockEntity mirror)) return List.of();
        List<UUID> chain = new ArrayList<>(top.textureParentChain.size() + 1);
        chain.addAll(top.textureParentChain);
        chain.add(mirror.getId());
        return chain;
    }

    public static void clear() {
        DUMMY_CAMERA_POOL.clear();
        LAST_OFF_AXIS_EYE.clear();
        synchronized (STATES_LOCK) {
            MANAGED_STATES.clear();
        }
        RENDER_STACK.clear();
        feedTarget = null;
        if (projectionBuffer != null) {
            projectionBuffer.close();
            projectionBuffer = null;
        }
        if (fogRenderer != null) {
            fogRenderer.close();
            fogRenderer = null;
        }
    }

    public static void invalidateManagedGraphs() {
        LevelRenderer lr = Minecraft.getInstance().levelRenderer;
        if (lr != null) {
            lr.getSectionOcclusionGraph().invalidate();
        }
    }

    public static void removePinnedFromVisibleSections(LevelRenderer lr) {
        lr.getVisibleSections().removeIf(s -> ((IPinnableRenderSection) s).vista$isPinned());
    }

    public static void registerManagedState(Object state) {
        synchronized (STATES_LOCK) {
            MANAGED_STATES.add(state);
        }
    }

    public static void onLevelRendererAllChanged() {
        synchronized (STATES_LOCK) {
            MANAGED_STATES.clear();
        }
        invalidateManagedGraphs();
        //the old renderer's GL buffers are gone here: keeping this one made the first feed in a new
        //world die in writeToBuffer with "Buffer already closed"
        projectionBuffer = null;
    }

    public static DummyCamera getDummyCamera() {
        return acquireDummyCamera(0);
    }

    private static FeedCamera acquireDummyCamera(int depth) {
        while (DUMMY_CAMERA_POOL.size() <= depth) {
            DUMMY_CAMERA_POOL.add(new FeedCamera());
        }
        return DUMMY_CAMERA_POOL.get(depth);
    }

    /**
     * 26.1 has no camera entity getter, so the dummy camera keeps its own probe entity.
     */
    private static class FeedCamera extends DummyCamera {
        @Nullable
        private Entity feedEntity;
    }

    public static void render(PerspectiveTexture text, ViewFinderBlockEntity tile) {
        render(text, tile, (camera, partialTicks) -> setupSceneCamera(tile, camera, partialTicks),
                tile.getFOV(), true, null, null, null);
    }

    /**
     * @param fov                    ignored when customProjection is given
     * @param customProjection       used as-is instead of a symmetric perspective. Mirrors pass an
     *                               off-axis frustum shaped to their frame, so the near plane is the
     *                               mirror itself
     * @param cameraBfsPosOverride   world position the camera is moved to for the occlusion BFS
     * @param renderDistanceOverride per-pass render distance, used to attenuate mirror nesting
     */
    public static void render(PerspectiveTexture text, BlockEntity owner,
                              SceneCameraSetup cameraSetup, float fov,
                              boolean applyPostChain,
                              @Nullable Matrix4f customProjection,
                              @Nullable Vec3 cameraBfsPosOverride,
                              @Nullable Integer renderDistanceOverride) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return;
        //debounce dimension changing for some reason idk yet
        if (mc.level.dimension() != lastLevel) {
            lastLevel = mc.level.dimension();
            return;
        }

        CompatHandler.decorateRenderer(() -> doRender(mc, text, owner, cameraSetup, fov,
                applyPostChain, customProjection, cameraBfsPosOverride, renderDistanceOverride)).run();
    }

    private static void doRender(Minecraft mc, PerspectiveTexture text, BlockEntity owner,
                                 SceneCameraSetup cameraSetup, float fov,
                                 boolean applyPostChain,
                                 @Nullable Matrix4f customProjection,
                                 @Nullable Vec3 cameraBfsPosOverride,
                                 @Nullable Integer renderDistanceOverride) {
        int depth = RENDER_STACK.size();
        boolean isOutermost = depth == 0;

        RenderTarget canvas = text.getRenderTarget();
        ClientLevel level = mc.level;
        LevelRenderer lr = mc.levelRenderer;
        DeltaTracker deltaTracker = mc.getDeltaTracker();

        FeedCamera camera = acquireDummyCamera(depth);

        int textureRecursionDepth = 0;
        List<UUID> textureParentChain = List.of();
        if (text instanceof MirrorReflectionTexture mrt) {
            textureRecursionDepth = mrt.getRecursionDepth();
            textureParentChain = mrt.getParentChain();
        }
        RENDER_STACK.push(new RenderFrame(
                owner, customProjection != null, cameraBfsPosOverride,
                textureRecursionDepth, textureParentChain));

        RenderTarget outerTarget = feedTarget;
        feedTarget = canvas;

        RenderSystem.backupProjectionMatrix();
        try {
            float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(true);
            cameraSetup.setup(camera, partialTicks);

            int renderDistance = renderDistanceOverride != null
                    ? renderDistanceOverride
                    : calculateRenderDistance();
            if (isOutermost) {
                renderDistance = Math.min(mc.options.getEffectiveRenderDistance(), renderDistance);
            }

            setupCamera(mc, camera, canvas, level, fov, customProjection, renderDistance, partialTicks);

            // culling and section compilation for this camera, then the extract pass that builds
            // entity/block entity/weather/chunk draw lists for this camera
            lr.update(camera);
            //26.1 emits debug gizmos from extractLevel and throws when no collector is installed.
            //A feed render happens outside the normal frame, so a debug overlay such as the support
            //block renderer killed the game here. Discard the gizmos for this pass instead.
            try (Gizmos.TemporaryCollection ignored = Gizmos.withCollector(GizmoCollector.NOOP)) {
                lr.extractLevel(deltaTracker, camera, partialTicks);
            }

            LevelRenderState levelState = ((LevelRendererAccessor) lr).vista$getLevelRenderState();
            CameraRenderState cameraState = levelState.cameraRenderState;
            camera.extractRenderState(cameraState, partialTicks);
            cameraState.fogType = camera.getFluidInCamera();
            cameraState.fogData = setupFog(mc, camera, level, deltaTracker, renderDistance, partialTicks);

            Matrix4f projection = new Matrix4f(cameraState.projectionMatrix);
            //onLevelRendererAllChanged drops the wrapper, but a device reset can close the GPU buffer
            //without that hook running: writing into a closed one killed the game in writeToBuffer
            if (projectionBuffer == null || projectionBuffer.buffer.isClosed()) {
                projectionBuffer = new ProjectionMatrixBuffer("vista feed projection");
            }
            RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(projection),
                    com.mojang.blaze3d.ProjectionType.PERSPECTIVE);

            GpuBufferSlice terrainFog = fogRenderer().getBuffer(FogRenderer.FogMode.WORLD);
            Matrix4f modelViewMatrix = new Matrix4f(cameraState.viewRotationMatrix);

            lr.renderLevel(com.mojang.blaze3d.resource.GraphicsResourceAllocator.UNPOOLED,
                    deltaTracker, false, cameraState, modelViewMatrix, terrainFog,
                    cameraState.fogData.color, true, levelState.chunkSectionsToRender);

            if (applyPostChain) {
                text.applyPostChain();
            }

            PoseStack poseStack = new PoseStack();
            VistaClientPlatStuff.dispatchRenderStageAfterLevel(mc, poseStack, camera,
                    modelViewMatrix, projection);
        } finally {
            feedTarget = outerTarget;
            RENDER_STACK.pop();
            RenderSystem.restoreProjectionMatrix();
        }
    }

    private static FogData setupFog(Minecraft mc, Camera camera, ClientLevel level,
                                    DeltaTracker deltaTracker, int renderDistance, float partialTicks) {
        FogRenderer renderer = fogRenderer();
        FogData data = renderer.setupFog(camera, renderDistance, deltaTracker, 0.0F, level);
        renderer.updateBuffer(data);
        return data;
    }

    private static FogRenderer fogRenderer() {
        if (fogRenderer == null) {
            fogRenderer = new FogRenderer();
        }
        return fogRenderer;
    }

    private static int calculateRenderDistance() {
        return ClientConfigs.RENDER_DISTANCE.get();
    }

    @SuppressWarnings("ConstantConditions")
    private static void setupCamera(Minecraft mc, FeedCamera camera, RenderTarget target,
                                    ClientLevel level, float fov,
                                    @Nullable Matrix4f customProjection,
                                    int renderDistance, float partialTicks) {
        camera.setEntity(cameraEntity(camera, level));
        camera.setLevel(level);
        // the dummy camera never ticks, so its environment probe stays empty: fog and sky would
        // use the default (black) fog colour no matter the time of day
        camera.attributeProbe().tick(level, camera.position());
        CameraAccessor accessor = (CameraAccessor) camera;
        accessor.vista$setInitialized(true);

        float depthFar = Math.max(renderDistance * 16.0F * 4.0F,
                (float) (mc.options.cloudRange().get() * 16));
        accessor.vista$setDepthFar(depthFar);
        accessor.vista$setFov(fov);
        accessor.vista$setHudFov(fov);

        Matrix4f projection = customProjection != null
                ? new Matrix4f(customProjection)
                : new Matrix4f().perspective(fov * Mth.DEG_TO_RAD,
                (float) target.width / (float) target.height,
                ViewFinderBlockEntity.NEAR_PLANE, depthFar,
                RenderSystem.getDevice().isZZeroToOne());
        accessor.vista$getProjection().setupPerspective(ViewFinderBlockEntity.NEAR_PLANE, depthFar,
                fov, target.width, target.height);

        Matrix4f viewRotation = camera.getViewRotationMatrix(new Matrix4f());
        accessor.vista$prepareCullFrustum(viewRotation, projection, camera.position());
    }

    @SuppressWarnings("ConstantConditions")
    public static void setupSceneCamera(ViewFinderBlockEntity tile, Camera camera, float partialTicks) {
        Level level = tile.getLevel();
        Quaternionf viewFinderRot = tile.getWorldOrientation(partialTicks);
        EntityAngles entityAngles = EntityAngles.fromQuaternion(viewFinderRot);
        float yaw = entityAngles.yaw();
        float pitch = entityAngles.pitch();

        Entity dummyCameraEntity;
        if (camera instanceof FeedCamera feedCamera) {
            dummyCameraEntity = cameraEntity(feedCamera, level);
        } else {
            dummyCameraEntity = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
            camera.setEntity(dummyCameraEntity);
        }
        Vec3 pos = tile.getCameraEyePos(partialTicks);
        dummyCameraEntity.setPos(pos);
        dummyCameraEntity.setXRot(pitch);
        dummyCameraEntity.setYRot(yaw + 180);

        if (camera instanceof DummyCamera dummy) {
            dummy.setPosition(pos);
            dummy.setRotation(yaw, pitch);
        }
        // yaw/pitch lose roll (sublevels), the view rotation keeps it
        camera.rotation().set(viewFinderRot).rotateY(Mth.PI);
    }

    private static Entity cameraEntity(FeedCamera camera, Level level) {
        if (camera.feedEntity == null || camera.feedEntity.level() != level) {
            camera.feedEntity = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        }
        return camera.feedEntity;
    }

    private static boolean offAxisEyeMoved(Object graph, Vec3 eye) {
        Vec3 lastEye = LAST_OFF_AXIS_EYE.get(graph);
        if (lastEye != null && lastEye.distanceToSqr(eye) < 1.0E-8) {
            return false;
        }
        LAST_OFF_AXIS_EYE.put(graph, eye);
        return true;
    }

    public static void onChunkLoaded(BlockPos pos) {
        invalidateManagedGraphs();
    }

    public static void onRecentlyCompiledSection() {
    }

    private record RenderFrame(
            BlockEntity owner,
            boolean hasOffAxisFrustum,
            @Nullable Vec3 cameraBfsPosOverride,
            int textureRecursionDepth,
            List<UUID> textureParentChain
    ) {
        boolean isMirror() {
            return owner instanceof MirrorBlockEntity;
        }
    }
}
