package git.nova.mave_rats.client;

import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.client.RatArmPoseParams;
import git.nova.mave_rats.client.model.RatModel;
import git.nova.mave_rats.client.renderer.RatItemRenderer;
import git.nova.mave_rats.client.renderer.RatRenderer;
import git.nova.mave_rats.init.ModEntities;
import git.nova.mave_rats.init.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = MaveRats.MODID, dist = Dist.CLIENT)
public class MaveRatsClient {

    public MaveRatsClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::registerEntityRenderers);
        modEventBus.addListener(this::registerLayerDefinitions);
        modEventBus.addListener(this::onRegisterClientExtensions);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        ItemProperties.register(ModItems.RAT_IN_HAND.get(),
                ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, "variant"),
                (ItemPropertyFunction) (stack, level, entity, seed) -> {
                    CompoundTag tag = stack.getOrDefault(DataComponents.ENTITY_DATA, CustomData.EMPTY).copyTag();
                    return (float) tag.getInt("Variant");
                });
    }

    private void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.RAT.get(), RatRenderer::new);
    }

    private void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RatModel.LAYER_LOCATION, RatModel::createBodyLayer);
    }

    private void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft mc = Minecraft.getInstance();
                    renderer = new RatItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                }
                return renderer;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                if (itemStack.getItem() == ModItems.RAT_IN_HAND.get()) {
                    return RatArmPoseParams.RAT_HOLD.getValue();
                }
                return null;
            }
        }, ModItems.RAT_IN_HAND.get());
    }
}
