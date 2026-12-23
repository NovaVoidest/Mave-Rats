package git.nova.mave_rats.block;

import com.mojang.serialization.MapCodec;
import git.nova.mave_rats.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

public class CheeseCauldronBlock extends AbstractCauldronBlock {
    public static final MapCodec<CheeseCauldronBlock> CODEC = simpleCodec(CheeseCauldronBlock::new);

    public CheeseCauldronBlock(BlockBehaviour.Properties properties) {
        super(properties, CauldronInteraction.EMPTY);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(ModBlocks.CHEESE_TYPE, CheeseType.SWISS));
    }

    @Override
    protected MapCodec<? extends AbstractCauldronBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ModBlocks.CHEESE_TYPE);
    }

    @Override
    public boolean isFull(BlockState state) {
        return true;
    }

    @Override
    protected double getContentHeight(BlockState state) {
        return 15.0 / 16.0;
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult
    ) {
        if (!level.isClientSide) {
            CheeseType type = state.getValue(ModBlocks.CHEESE_TYPE);
            Item item = type.getItem();
            if (item != null) {
                Block.popResource(level, pos, new ItemStack(item, 4));
            }
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            player.awardStat(Stats.USE_CAULDRON);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
