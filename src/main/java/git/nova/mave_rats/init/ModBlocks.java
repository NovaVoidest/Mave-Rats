package git.nova.mave_rats.init;

import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.block.CheeseCauldronBlock;
import git.nova.mave_rats.block.CheeseType;
import git.nova.mave_rats.block.MilkCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MaveRats.MODID);

    public static final EnumProperty<CheeseType> CHEESE_TYPE =
            EnumProperty.create("cheese_type", CheeseType.class);
    public static final IntegerProperty BOIL_STAGE = IntegerProperty.create("boil_stage", 0, 8);

    private static final BlockBehaviour.Properties CAULDRON_PROPERTIES = BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .requiresCorrectToolForDrops()
            .strength(2.0F)
            .sound(SoundType.METAL)
            .noOcclusion();

    public static final DeferredBlock<MilkCauldronBlock> MILK_CAULDRON = BLOCKS.register("milk_cauldron",
            () -> new MilkCauldronBlock(CAULDRON_PROPERTIES));

    public static final DeferredBlock<CheeseCauldronBlock> CHEESE_CAULDRON = BLOCKS.register("cheese_cauldron",
            () -> new CheeseCauldronBlock(CAULDRON_PROPERTIES));

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
