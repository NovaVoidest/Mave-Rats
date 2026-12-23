package git.nova.mave_rats;

import com.mojang.logging.LogUtils;
import git.nova.mave_rats.common.ModCauldronInteractions;
import git.nova.mave_rats.common.RatOrderHandler;
import git.nova.mave_rats.common.RatSpawnHandler;
import git.nova.mave_rats.entity.RatEntity;
import git.nova.mave_rats.init.ModBlocks;
import git.nova.mave_rats.init.ModEntities;
import git.nova.mave_rats.init.ModItems;
import git.nova.mave_rats.init.ModSoundEvents;
import git.nova.mave_rats.item.RatItem;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import org.slf4j.Logger;

@Mod(MaveRats.MODID)
public class MaveRats {
    public static final String MODID = "mave_rats";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MaveRats(IEventBus modEventBus, ModContainer modContainer) {
        ModSoundEvents.register(modEventBus);
        ModEntities.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCauldronInteractions.register();

        modEventBus.addListener(this::onRegisterSpawnPlacements);
        modEventBus.addListener(this::onAttributeCreate);
        modEventBus.addListener(this::onCreativeTabBuild);

        NeoForge.EVENT_BUS.register(RatItem.class);
        NeoForge.EVENT_BUS.register(RatSpawnHandler.class);
        NeoForge.EVENT_BUS.register(RatOrderHandler.class);
    }

    private void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.RAT.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RatEntity::checkRatSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    private void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(ModEntities.RAT.get(), RatEntity.createAttributes().build());
    }

    private void onCreativeTabBuild(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.RAT_SPAWN_EGG);
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(ModItems.SWISS_CHEESE);
            event.accept(ModItems.CHEDDAR_CHEESE);
            event.accept(ModItems.GORGONZOLA_CHEESE);
        }
    }
}
