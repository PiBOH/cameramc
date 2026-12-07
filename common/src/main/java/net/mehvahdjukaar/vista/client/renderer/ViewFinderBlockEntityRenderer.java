package net.mehvahdjukaar.vista.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mehvahdjukaar.moonlight.api.util.math.EntityAngles;
import net.mehvahdjukaar.vista.VistaModClient;
import net.mehvahdjukaar.vista.client.ViewFinderController;
import net.mehvahdjukaar.vista.common.mob_gaze.GazeRedirect;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlock;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.mehvahdjukaar.vista.configs.ClientConfigs;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;


public class ViewFinderBlockEntityRenderer
        implements BlockEntityRenderer<ViewFinderBlockEntity, ViewFinderBlockEntityRenderer.State> {

    public static class State extends BlockEntityRenderState {
        public BlockState blockState;
        // one baked model per block entity: 26.1 defers model part rendering, so a model shared by
        // the renderer would be posed by the last view finder submitted and every other one would
        // freeze at that angle
        public ModelPart model;
        public ModelPart legs;
        public ModelPart legsVisual;
        public ModelPart pivot;
        public ModelPart head;
        public ModelPart lens;
        public ModelPart base;
        // the lens overlay and the body cannot share one model: submitModelPart keeps the parts by
        // reference, so hiding the body for the overlay would hide the body of the actual submit
        public ModelPart lensModel;
        public ModelPart lensLegs;
        public ModelPart lensPivot;
        public ModelPart lensLens;
        public Quaternionf blockRotation = new Quaternionf();
        public Quaternionf headRotation = new Quaternionf();
        public float yaw;
        public float pitch;
        public boolean controlled;
        public ItemStack lensItem = ItemStack.EMPTY;
        public boolean liveFeed;
        public boolean debug;
    }

    private final Map<ViewFinderBlockEntity, ModelParts> modelCache = new WeakHashMap<>();

    private static final class ModelParts {
        final ModelPart model;
        final ModelPart legs;
        final ModelPart legsVisual;
        final ModelPart pivot;
        final ModelPart head;
        final ModelPart lens;
        final ModelPart base;
        final ModelPart lensModel;
        final ModelPart lensLegs;
        final ModelPart lensPivot;
        final ModelPart lensLens;

        ModelParts() {
            this.model = createMesh().bakeRoot();
            this.legs = model.getChild("legs");
            this.legsVisual = legs.getChild("legs_visual");
            this.pivot = legs.getChild("head_pivot");
            this.head = pivot.getChild("head");
            this.lens = pivot.getChild("lens");
            this.base = model.getChild("base");

            this.lensModel = createMesh().bakeRoot();
            this.lensLegs = lensModel.getChild("legs");
            this.lensPivot = lensLegs.getChild("head_pivot");
            this.lensLens = lensPivot.getChild("lens");
        }
    }

    public ViewFinderBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        VistaModClient.ensureTexture(VistaModClient.VIEW_FINDER_TEXTURE);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public boolean shouldRender(ViewFinderBlockEntity blockEntity, Vec3 cameraPos) {
        return BlockEntityRenderer.super.shouldRender(blockEntity, cameraPos) && !blockEntity.isInvisible();
    }

    @Override
    public void extractRenderState(ViewFinderBlockEntity tile, State state, float partialTick,
                                   Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(tile, state, overlay);
        ModelParts model = this.modelCache.computeIfAbsent(tile, t -> new ModelParts());
        state.model = model.model;
        state.legs = model.legs;
        state.legsVisual = model.legsVisual;
        state.pivot = model.pivot;
        state.head = model.head;
        state.lens = model.lens;
        state.base = model.base;
        state.lensModel = model.lensModel;
        state.lensLegs = model.lensLegs;
        state.lensPivot = model.lensPivot;
        state.lensLens = model.lensLens;

        state.blockState = tile.getBlockState();
        state.blockRotation = state.blockState.getValue(ViewFinderBlock.FACING)
                .getOpposite().getRotation();
        state.headRotation = tile.getLocalOrientation(partialTick);

        Quaternionf localRot = new Quaternionf(state.blockRotation)
                .invert()
                .mul(state.headRotation);
        EntityAngles angles = EntityAngles.fromQuaternion(localRot);
        state.yaw = angles.yawRad();
        state.pitch = angles.pitchRad();

        state.controlled = ViewFinderController.isActiveFor(tile);
        state.lensItem = tile.getDisplayedItem();
        state.liveFeed = VistaLevelRenderer.isViewFinderRenderingLiveFeed(tile);
        state.debug = ClientConfigs.rendersDebug();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState cameraState) {
        state.legs.yRot = -state.yaw;
        state.pivot.xRot = state.pitch;
        state.pivot.zRot = 0;

        state.legsVisual.visible = !state.controlled;
        state.head.visible = !state.controlled;
        state.base.visible = true;
        state.lens.visible = false;

        int light = state.lightCoords;
        int overlay = OverlayTexture.NO_OVERLAY;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(state.blockRotation);

        collector.submitModelPart(state.model, poseStack,
                RenderTypes.entitySolid(VistaModClient.VIEW_FINDER_TEXTURE), light, overlay, null);

        ItemStack lens = state.lensItem;
        if (!state.controlled && !lens.isEmpty() && !state.liveFeed) {

            state.lensLegs.yRot = -state.yaw;
            state.lensPivot.xRot = state.pitch;
            state.lensPivot.zRot = 0;
            state.lensModel.getChild("base").visible = false;
            state.lensLegs.getChild("legs_visual").visible = false;
            state.lensPivot.getChild("head").visible = false;
            state.lensLens.visible = true;

            Identifier lensTexture = getLensTexture(lens);
            collector.submitModelPart(state.lensModel, poseStack, RenderTypes.entityCutout(lensTexture),
                    light, overlay, null);

            Identifier emissiveTexture = VistaModClient.VIEW_FINDER_LENS_EMISSIVE_TEXTURES.apply(lens.getItem());
            if (emissiveTexture != null) {
                collector.submitModelPart(state.lensModel, poseStack, RenderTypes.breezeEyes(emissiveTexture),
                        light, overlay, null);
            }
        }
        poseStack.popPose();

        if (state.debug) {
            renderDebug(state, poseStack, collector);
        }
    }

    private static Identifier getLensTexture(ItemStack lens) {
        //the same resolver as the filter, so a dye without the component still gets its pane texture
        DyeColor dye = ViewFinderBlockEntity.getFilterColor(lens);
        if (dye != null) {
            return VistaModClient.VIEW_FINDER_FILTER_LENS_TEXTURES.apply(dye);
        }
        return VistaModClient.VIEW_FINDER_LENS_TEXTURES.apply(lens.getItem());
    }

    public static LayerDefinition createMesh() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition legs = partdefinition.addOrReplaceChild("legs", CubeListBuilder.create(),
                PartPose.ZERO);

        legs.addOrReplaceChild("legs_visual", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(5.0F, -4.0F, -2.0F, 2.0F, 10.0F, 4.0F)
                        .texOffs(12, 36).addBox(-7.0F, -4.0F, -2.0F, 2.0F, 10.0F, 4.0F),
                PartPose.ZERO);

        PartDefinition pivot = legs.addOrReplaceChild("head_pivot", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.1745F, 0.0F, 0.0F));

        pivot.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-5.0F, -6.0F, -4F, 10.0F, 12.0F, 8.0F),
                PartPose.ZERO);

        partdefinition.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-7.0F, 6.0F, -7.0F, 14.0F, 2.0F, 14.0F),
                PartPose.ZERO);

        //camera lens
        pivot.addOrReplaceChild("lens", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-3.0F, -4.0F, -5.0F, 6.0F, 6.0F, 1.0F),
                PartPose.rotation(0, Mth.PI, 0));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @VisibleForDebug
    @Nullable
    public static GazeRedirect.Ray debugLastCameraRay = null;

    private static void renderDebug(State state, PoseStack poseStack, SubmitNodeCollector collector) {

        GazeRedirect.Ray ray = debugLastCameraRay;
        if (ray == null) return;

        Vec3 pos = ray.origin().subtract(Vec3.atLowerCornerOf(state.blockPos));
        List<Vec3[]> lines = new ArrayList<>();

        lines.add(new Vec3[]{Vec3.ZERO, new Vec3(0, 1, 0)});
        EntityAngles angles = EntityAngles.fromQuaternion(state.headRotation);
        Vec3 tileView = Vec3.directionFromRotation(angles.pitch(), angles.yaw()).normalize();
        lines.add(new Vec3[]{Vec3.ZERO, tileView});
        lines.add(new Vec3[]{Vec3.ZERO, ray.dir()});

        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
            addLine(buffer, pose, lines.get(0), 255, 0, 255, 255);
            addLine(buffer, pose, lines.get(1), 30, 30, 255, 255);
            addLine(buffer, pose, lines.get(2), 30, 255, 30, 255);
        });
        poseStack.popPose();
    }

    private static void addLine(VertexConsumer vc, PoseStack.Pose pose, Vec3[] line,
                                int r, int g, int b, int a) {
        vc.addVertex(pose, (float) line[0].x, (float) line[0].y, (float) line[0].z)
                .setColor(r, g, b, a)
                .setNormal(pose, 0, 1, 0);
        vc.addVertex(pose, (float) line[1].x, (float) line[1].y, (float) line[1].z)
                .setColor(r, g, b, a)
                .setNormal(pose, 0, 1, 0);
    }
}
