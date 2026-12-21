package git.nova.mave_rats.init;

import git.nova.mave_rats.MaveRats;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSoundEvents {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, MaveRats.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> RAT_SQUEAK =
            register("entity.rat.squeak");

    public static final DeferredHolder<SoundEvent, SoundEvent> RAT_HURT =
            register("entity.rat.hurt");

    public static final DeferredHolder<SoundEvent, SoundEvent> RAT_DEATH =
            register("entity.rat.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> RAT_FALL =
            register("entity.rat.fall");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        return SOUND_EVENTS.register(path,
                () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(MaveRats.MODID, path)));
    }

    private ModSoundEvents() {
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
