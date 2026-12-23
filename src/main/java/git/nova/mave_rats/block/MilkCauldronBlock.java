package git.nova.mave_rats.block;

import com.mojang.serialization.MapCodec;
import git.nova.mave_rats.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemUtils;

public class MilkCauldronBlock extends AbstractCauldronBlock {
    public static final MapCodec<MilkCauldronBlock> CODEC = simpleCodec(MilkCauldronBlock::new);
    public static final int MAX_BOIL_STAGE = 8;
    private static final int TICKS_PER_STAGE = 5;

    public MilkCauldronBlock(BlockBehaviour.Properties properties) {
        super(properties, CauldronInteraction.EMPTY);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(ModBlocks.CHEESE_TYPE, CheeseType.NONE)
                .setValue(ModBlocks.BOIL_STAGE, 0));
    }

    @Override
    protected MapCodec<? extends AbstractCauldronBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ModBlocks.CHEESE_TYPE, ModBlocks.BOIL_STAGE);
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
        CheeseType resultType = getCheeseForPotion(stack);
        if (resultType == CheeseType.NONE) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (state.getValue(ModBlocks.CHEESE_TYPE) != CheeseType.NONE
                || state.getValue(ModBlocks.BOIL_STAGE) != 0
                || !hasHeatSource(level, pos)) {
            return ItemInteractionResult.CONSUME;
        }

        if (level instanceof ServerLevel serverLevel) {
            level.setBlockAndUpdate(pos, state
                    .setValue(ModBlocks.CHEESE_TYPE, resultType)
                    .setValue(ModBlocks.BOIL_STAGE, 1));
            level.scheduleTick(pos, this, TICKS_PER_STAGE);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
            serverLevel.sendParticles(ParticleTypes.WHITE_SMOKE,
                    pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                    8, 0.25, 0.05, 0.25, 0.04);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        CheeseType type = state.getValue(ModBlocks.CHEESE_TYPE);
        int stage = state.getValue(ModBlocks.BOIL_STAGE);
        if (type == CheeseType.NONE || stage <= 0) {
            return;
        }

        if (stage < MAX_BOIL_STAGE) {
            level.setBlock(pos, state.setValue(ModBlocks.BOIL_STAGE, stage + 1), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, TICKS_PER_STAGE);
            return;
        }

        BlockState cheeseState = ModBlocks.CHEESE_CAULDRON.get().defaultBlockState()
                .setValue(ModBlocks.CHEESE_TYPE, type);
        level.setBlockAndUpdate(pos, cheeseState);
        level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);

        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.05;
        double z = pos.getZ() + 0.5;
        level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1.0F, 0.85F);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.1F);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, x, y, z, 40, 0.3, 0.15, 0.3, 0.1);
        level.sendParticles(ParticleTypes.POOF, x, y, z, 30, 0.3, 0.2, 0.3, 0.08);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 10, 0.25, 0.1, 0.25, 0.08);
        level.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.1, z, 1, 0.0, 0.0, 0.0, 0.0);

        SimpleParticleType roleParticle = switch (type) {
            case SWISS -> ParticleTypes.END_ROD;
            case CHEDDAR -> ParticleTypes.RAID_OMEN;
            case GORGONZOLA -> ParticleTypes.TRIAL_OMEN;
            default -> null;
        };
        if (roleParticle != null) {
            level.sendParticles(roleParticle, x, y + 0.1, z, 16, 0.35, 0.2, 0.35, 0.05);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(ModBlocks.BOIL_STAGE);
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.95;
        double z = pos.getZ() + 0.5;

        if (stage <= 0) {
            if (!hasHeatSource(level, pos)) {
                return;
            }
            if (random.nextFloat() < 0.35F) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        x + (random.nextDouble() - 0.5) * 0.55,
                        y,
                        z + (random.nextDouble() - 0.5) * 0.55,
                        0.0, 0.025, 0.0);
            }
            if (random.nextFloat() < 0.2F) {
                level.addParticle(ParticleTypes.WHITE_SMOKE,
                        x + (random.nextDouble() - 0.5) * 0.45,
                        y,
                        z + (random.nextDouble() - 0.5) * 0.45,
                        0.0, 0.04, 0.0);
            }
            return;
        }

        int steamCount = stage;
        for (int i = 0; i < steamCount; i++) {
            if (random.nextFloat() < 0.45F + stage * 0.07F) {
                level.addParticle(ParticleTypes.WHITE_SMOKE,
                        x + (random.nextDouble() - 0.5) * 0.55,
                        y,
                        z + (random.nextDouble() - 0.5) * 0.55,
                        0.0, 0.05 + stage * 0.015, 0.0);
            }
        }
        if (random.nextFloat() < 0.35F + stage * 0.08F) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    x + (random.nextDouble() - 0.5) * 0.55,
                    y + 0.05,
                    z + (random.nextDouble() - 0.5) * 0.55,
                    0.0, 0.05 + stage * 0.01, 0.0);
        }
    }

    public static boolean hasHeatSource(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());

        if (below.getFluidState().is(Fluids.LAVA)) {
            return true;
        }
        if (below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.LAVA_CAULDRON)) {
            return true;
        }
        if (below.is(BlockTags.FIRE)) {
            return true;
        }
        if (below.is(BlockTags.CAMPFIRES)) {
            return !below.hasProperty(CampfireBlock.LIT) || below.getValue(CampfireBlock.LIT);
        }
        return false;
    }

    private static CheeseType getCheeseForPotion(ItemStack stack) {
        if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION)) {
            return CheeseType.NONE;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return CheeseType.NONE;
        }

        if (contents.is(Potions.SWIFTNESS) || contents.is(Potions.LONG_SWIFTNESS)
                || contents.is(Potions.STRONG_SWIFTNESS)) {
            return CheeseType.SWISS;
        }
        if (contents.is(Potions.STRENGTH) || contents.is(Potions.LONG_STRENGTH)
                || contents.is(Potions.STRONG_STRENGTH)) {
            return CheeseType.CHEDDAR;
        }
        if (contents.is(Potions.INVISIBILITY) || contents.is(Potions.LONG_INVISIBILITY)) {
            return CheeseType.GORGONZOLA;
        }
        return CheeseType.NONE;
    }
}
