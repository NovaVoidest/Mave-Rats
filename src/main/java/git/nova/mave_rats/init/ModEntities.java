package git.nova.mave_rats.init;

import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MaveRats.MODID);

    public static final Supplier<EntityType<RatEntity>> RAT = ENTITY_TYPES.register("rat",
            () -> EntityType.Builder.<RatEntity>of(RatEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.4F)
                    .clientTrackingRange(10)
                    .build("rat"));

    private ModEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }
}
