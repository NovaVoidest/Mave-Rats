package git.nova.mave_rats.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.client.model.RatItemInHandModel;
import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class RatItemRenderer extends BlockEntityWithoutLevelRenderer {

    private RatItemInHandModel ratModel;

    public RatItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (ratModel == null) {
            try {
                ratModel = RatItemInHandModel.load();
            } catch (Exception e) {
                MaveRats.LOGGER.error("Failed to load rat in-hand model", e);
                return;
            }
        }

        CompoundTag tag = stack.getOrDefault(DataComponents.ENTITY_DATA, CustomData.EMPTY).copyTag();
        RatEntity.Variant variant = RatEntity.Variant.byId(tag.getInt("Variant"));

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.cutout());
        ratModel.render(variant, displayContext, poseStack, vertexConsumer, packedLight, packedOverlay);
    }
}
