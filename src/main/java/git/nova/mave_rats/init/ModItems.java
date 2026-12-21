package git.nova.mave_rats.init;

import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.item.RatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MaveRats.MODID);

    public static final DeferredItem<SpawnEggItem> RAT_SPAWN_EGG = ITEMS.register("rat_spawn_egg",
            () -> new SpawnEggItem(ModEntities.RAT.get(), 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public static final DeferredItem<RatItem> RAT_IN_HAND = ITEMS.register("rat_in_hand",
            () -> new RatItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
