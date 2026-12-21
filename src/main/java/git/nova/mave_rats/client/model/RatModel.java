package git.nova.mave_rats.client.model;

import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class RatModel extends HierarchicalModel<RatEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "rat"), "main");

    private static final float RAD = (float) (Math.PI / 180.0);

    private final ModelPart root;
    public final ModelPart body;
    private final ModelPart belly;
    public final ModelPart tail;
    public final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightFrontPaw;
    private final ModelPart leftFrontPaw;
    private final ModelPart rightBackPaw;
    private final ModelPart leftBackPaw;

    public RatModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root.getChild("root");
        this.body = this.root.getChild("body");
        this.belly = this.body.getChild("belly");
        this.tail = this.body.getChild("tail");
        this.head = this.body.getChild("head");
        this.rightEar = this.head.getChild("right_ear");
        this.leftEar = this.head.getChild("left_ear");
        this.rightFrontPaw = this.body.getChild("right_front_paw");
        this.leftFrontPaw = this.body.getChild("left_front_paw");
        this.rightBackPaw = this.body.getChild("right_back_paw");
        this.leftBackPaw = this.body.getChild("left_back_paw");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(-1.0F, 24.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(1.1667F, -1.6667F, -4.0333F));

        PartDefinition belly = body.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -4.0F, -4.0F, 7.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.1667F, 1.6667F, 4.0333F));

        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.3333F, 1.1667F, 8.0333F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(1, 12).addBox(-2.5F, -1.5F, -4.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.3333F, -0.1333F, 0.0333F));

        PartDefinition right_ear = head.addOrReplaceChild("right_ear", CubeListBuilder.create(), PartPose.offset(-2.5305F, -0.5F, -0.9824F));

        right_ear.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(15, 12).addBox(-2.0F, -2.0F, 1.0F, 3.0F, 2.0F, 0.0625F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.2695F, 0.0F, -0.5176F, 0.0F, 0.4363F, 0.0F));

        PartDefinition left_ear = head.addOrReplaceChild("left_ear", CubeListBuilder.create(), PartPose.offset(2.5F, -0.5F, -1.0F));

        left_ear.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(15, 14).addBox(-1.0F, -2.0F, 1.0F, 3.0F, 2.0F, 0.0625F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.3F, 0.0F, -0.6F, 0.0F, -0.3491F, 0.0F));

        PartDefinition right_front_paw = body.addOrReplaceChild("right_front_paw", CubeListBuilder.create().texOffs(19, 0).addBox(-2.0F, 0.0F, -2.0F, 2.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.1667F, 1.6667F, 1.0333F));

        PartDefinition left_front_paw = body.addOrReplaceChild("left_front_paw", CubeListBuilder.create().texOffs(19, 5).addBox(0.0F, 0.0F, -2.0F, 2.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(3.8333F, 1.6667F, 1.0333F));

        PartDefinition right_back_paw = body.addOrReplaceChild("right_back_paw", CubeListBuilder.create().texOffs(1, 0).addBox(-1.0F, 0.0F, -2.0F, 1.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.1667F, 1.6667F, 7.0333F));

        PartDefinition left_back_paw = body.addOrReplaceChild("left_back_paw", CubeListBuilder.create().texOffs(-2, 0).addBox(0.0F, 0.0F, -2.0F, 1.0F, 0.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(3.8333F, 1.6667F, 7.0333F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(RatEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        resetToDefault();

        if (entity.isInSittingPose()) {
            animate(entity.sittingAnimationState, RatModelAnimation.sitting, ageInTicks);
        } else if (entity.walkAnimation.isMoving()) {
            animateWalk(RatModelAnimation.running, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        } else {
            animate(entity.standingAnimationState, RatModelAnimation.standing, ageInTicks);
        }

        head.xRot += headPitch * RAD;
        head.yRot += netHeadYaw * RAD;
    }

    public void resetToDefault() {
        root.x = -1.0F; root.y = 24.0F; root.z = 0.0F;
        root.xRot = 0.0F; root.yRot = 0.0F; root.zRot = 0.0F;
        root.xScale = 1.0F; root.yScale = 1.0F; root.zScale = 1.0F;

        body.x = 1.1667F; body.y = -1.6667F; body.z = -4.0333F;
        body.xRot = 0.0F; body.yRot = 0.0F; body.zRot = 0.0F;
        body.xScale = 1.0F; body.yScale = 1.0F; body.zScale = 1.0F;

        belly.x = -1.1667F; belly.y = 1.6667F; belly.z = 4.0333F;
        belly.xRot = 0.0F; belly.yRot = 0.0F; belly.zRot = 0.0F;
        belly.xScale = 1.0F; belly.yScale = 1.0F; belly.zScale = 1.0F;

        tail.x = 0.3333F; tail.y = 1.1667F; tail.z = 8.0333F;
        tail.xRot = 0.0F; tail.yRot = 0.0F; tail.zRot = 0.0F;
        tail.xScale = 1.0F; tail.yScale = 1.0F; tail.zScale = 1.0F;

        head.x = 0.3333F; head.y = -0.1333F; head.z = 0.0333F;
        head.xRot = 0.0F; head.yRot = 0.0F; head.zRot = 0.0F;
        head.xScale = 1.0F; head.yScale = 1.0F; head.zScale = 1.0F;

        rightEar.x = -2.5305F; rightEar.y = -0.5F; rightEar.z = -0.9824F;
        rightEar.xRot = 0.0F; rightEar.yRot = 0.0F; rightEar.zRot = 0.0F;
        rightEar.xScale = 1.0F; rightEar.yScale = 1.0F; rightEar.zScale = 1.0F;

        leftEar.x = 2.5F; leftEar.y = -0.5F; leftEar.z = -1.0F;
        leftEar.xRot = 0.0F; leftEar.yRot = 0.0F; leftEar.zRot = 0.0F;
        leftEar.xScale = 1.0F; leftEar.yScale = 1.0F; leftEar.zScale = 1.0F;

        rightFrontPaw.x = -3.1667F; rightFrontPaw.y = 1.6667F; rightFrontPaw.z = 1.0333F;
        rightFrontPaw.xRot = 0.0F; rightFrontPaw.yRot = 0.0F; rightFrontPaw.zRot = 0.0F;
        rightFrontPaw.xScale = 1.0F; rightFrontPaw.yScale = 1.0F; rightFrontPaw.zScale = 1.0F;

        leftFrontPaw.x = 3.8333F; leftFrontPaw.y = 1.6667F; leftFrontPaw.z = 1.0333F;
        leftFrontPaw.xRot = 0.0F; leftFrontPaw.yRot = 0.0F; leftFrontPaw.zRot = 0.0F;
        leftFrontPaw.xScale = 1.0F; leftFrontPaw.yScale = 1.0F; leftFrontPaw.zScale = 1.0F;

        rightBackPaw.x = -3.1667F; rightBackPaw.y = 1.6667F; rightBackPaw.z = 7.0333F;
        rightBackPaw.xRot = 0.0F; rightBackPaw.yRot = 0.0F; rightBackPaw.zRot = 0.0F;
        rightBackPaw.xScale = 1.0F; rightBackPaw.yScale = 1.0F; rightBackPaw.zScale = 1.0F;

        leftBackPaw.x = 3.8333F; leftBackPaw.y = 1.6667F; leftBackPaw.z = 7.0333F;
        leftBackPaw.xRot = 0.0F; leftBackPaw.yRot = 0.0F; leftBackPaw.zRot = 0.0F;
        leftBackPaw.xScale = 1.0F; leftBackPaw.yScale = 1.0F; leftBackPaw.zScale = 1.0F;
    }

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack poseStack,
                               com.mojang.blaze3d.vertex.VertexConsumer vertexConsumer,
                               int packedLight, int packedOverlay, int packedColor) {
        root.render(poseStack, vertexConsumer, packedLight, packedOverlay, packedColor);
    }
}
