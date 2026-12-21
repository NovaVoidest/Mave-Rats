package git.nova.mave_rats.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.client.model.RatModel;
import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class RatRenderer extends MobRenderer<RatEntity, RatModel> {

    private static final ResourceLocation BROWN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "textures/entity/rat/rat_brown.png");
    private static final ResourceLocation GRAY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "textures/entity/rat/rat_gray.png");
    private static final ResourceLocation WHITE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "textures/entity/rat/rat_white.png");

    public RatRenderer(EntityRendererProvider.Context context) {
        super(context, new RatModel(context.bakeLayer(RatModel.LAYER_LOCATION)), 0.3F);
        addLayer(new RatBundleLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(RatEntity entity) {
        return switch (entity.getVariant()) {
            case GRAY -> GRAY_TEXTURE;
            case WHITE -> WHITE_TEXTURE;
            default -> BROWN_TEXTURE;
        };
    }

    private static class RatBundleLayer extends RenderLayer<RatEntity, RatModel> {

        public RatBundleLayer(RatRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           RatEntity entity, float limbSwing, float limbSwingAmount, float partialTick,
                           float ageInTicks, float netHeadYaw, float headPitch) {

            ItemStack stack = entity.getBundle();
            if (stack.isEmpty()) return;

            poseStack.pushPose();

            getParentModel().root().translateAndRotate(poseStack);
            getParentModel().body.translateAndRotate(poseStack);
            getParentModel().head.translateAndRotate(poseStack);
            poseStack.translate(0.0, 0.20, -0.20);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            poseStack.scale(0.45F, 0.45F, 0.45F);

            Minecraft.getInstance().getItemRenderer().renderStatic(
                    stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY,
                    poseStack, buffer, entity.level(), entity.getId()
            );

            poseStack.popPose();
        }
    }
}
