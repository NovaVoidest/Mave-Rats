package git.nova.mave_rats.entity;

import com.mojang.logging.LogUtils;
import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.init.ModEntities;
import git.nova.mave_rats.init.ModSoundEvents;
import git.nova.mave_rats.item.RatItem;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class RatEntity extends TamableAnimal {

    public enum Variant {
        BROWN(0, "brown"),
        GRAY(1, "gray"),
        WHITE(2, "white");

        private static final Variant[] BY_ID = values();
        final int id;
        final String name;

        Variant(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public static Variant byId(int id) {
            if (id < 0 || id >= BY_ID.length) return BROWN;
            return BY_ID[id];
        }

        public String getTooltipKey() {
            return "item." + MaveRats.MODID + ".rat_in_hand.tooltip." + name;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(RatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_BUNDLE =
            SynchedEntityData.defineId(RatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final Logger LOGGER = LogUtils.getLogger();
    private static int spawnAttemptCounter = 0;

    public final AnimationState sittingAnimationState = new AnimationState();
    public final AnimationState standingAnimationState = new AnimationState();

    private UUID deliveryTarget;
    private boolean hasTeleported;
    private boolean hasStoredVariant;

    public RatEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new PanicGoal(this, 1.5));
        goalSelector.addGoal(4, new DeliveryAwareFollowOwnerGoal(this, 1.0, 10.0F, 5.0F));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_BUNDLE, ItemStack.EMPTY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant().id);
        if (!getBundle().isEmpty()) {
            tag.put("Bundle", getBundle().save(registryAccess(), new CompoundTag()));
        }
        if (deliveryTarget != null) {
            tag.putUUID("DeliveryTarget", deliveryTarget);
            tag.putBoolean("HasTeleported", hasTeleported);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byId(tag.getInt("Variant")));
            hasStoredVariant = true;
        }
        if (tag.contains("Bundle")) {
            setBundle(ItemStack.parseOptional(registryAccess(), tag.getCompound("Bundle")));
        }
        if (tag.hasUUID("DeliveryTarget")) {
            deliveryTarget = tag.getUUID("DeliveryTarget");
            hasTeleported = tag.getBoolean("HasTeleported");
        }
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant v) {
        entityData.set(DATA_VARIANT, v.id);
    }

    public ItemStack getBundle() {
        return entityData.get(DATA_BUNDLE);
    }

    public void setBundle(ItemStack stack) {
        entityData.set(DATA_BUNDLE, stack.isEmpty() ? ItemStack.EMPTY : stack);
    }

    public boolean hasBundle() {
        return !getBundle().isEmpty();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        if (!hasStoredVariant) {
            setVariant(Variant.byId(random.nextInt(Variant.values().length)));
        }
        hasStoredVariant = false;
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.STEP_HEIGHT, 2.0)
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level().isClientSide) {
            if (player.isShiftKeyDown()) {
                return InteractionResult.SUCCESS;
            }
            boolean isTaming = !isTame() && isFood(stack);
            boolean isTargetRetrieval = hasBundle() && deliveryTarget != null && player.getUUID().equals(deliveryTarget);
            boolean isOwnerAction = isTame() && isOwnedBy(player);
            return isTaming || isTargetRetrieval || isOwnerAction ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        ServerPlayer serverPlayer = (ServerPlayer) player;

        if (player.isShiftKeyDown()) {
            captureRat(player, hand);
            return InteractionResult.SUCCESS;
        }

        if (hasBundle() && deliveryTarget != null && player.getUUID().equals(deliveryTarget)) {
            giveBundleToPlayer(player);
            return InteractionResult.SUCCESS;
        }

        if (!isTame() && isFood(stack)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (random.nextInt(3) == 0) {
                tame(player);
                level().broadcastEntityEvent(this, (byte) 7);
                setPersistenceRequired();
            } else {
                level().broadcastEntityEvent(this, (byte) 6);
            }
            return InteractionResult.SUCCESS;
        }

        if (isTame() && isOwnedBy(player)) {
            if (hasBundle()) {
                giveBundleToPlayer(player);
                return InteractionResult.SUCCESS;
            }

            if (stack.isEmpty()) {
                setOrderedToSit(!isOrderedToSit());
                return InteractionResult.SUCCESS;
            }

            if (stack.has(DataComponents.CUSTOM_NAME)) {
                String targetName = stack.getHoverName().getString().trim();

                if (matchesPlayerName(serverPlayer, targetName)) {
                    return InteractionResult.FAIL;
                }

                ServerPlayer target = findPlayerByName(targetName);
                if (target != null && !target.getUUID().equals(serverPlayer.getUUID())) {
                    setBundle(stack.split(1));
                    deliveryTarget = target.getUUID();
                    hasTeleported = false;
                    setOrderedToSit(false);
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.FAIL;
            }
        }

        return super.mobInteract(player, hand);
    }

    private static boolean matchesPlayerName(ServerPlayer player, String name) {
        return player.getScoreboardName().equalsIgnoreCase(name)
                || player.getDisplayName().getString().equalsIgnoreCase(name);
    }

    private void captureRat(Player player, InteractionHand hand) {
        ItemStack captured = RatItem.capture(this);
        if (player.getItemInHand(hand).isEmpty()) {
            player.setItemInHand(hand, captured);
        } else if (!player.getInventory().add(captured)) {
            player.drop(captured, false);
        }
        discard();
    }

    private void giveBundleToPlayer(Player player) {
        ItemStack stack = getBundle();
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            spawnAtLocation(stack);
        }
        setBundle(ItemStack.EMPTY);
        hasTeleported = false;
        deliveryTarget = null;
    }

    @Nullable
    private ServerPlayer findPlayerByName(String name) {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        for (ServerPlayer p : serverLevel.getServer().getPlayerList().getPlayers()) {
            if (matchesPlayerName(p, name)) {
                return p;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            this.sittingAnimationState.animateWhen(this.isInSittingPose(), this.tickCount);
            this.standingAnimationState.animateWhen(!this.isInSittingPose() && !this.walkAnimation.isMoving(), this.tickCount);
            return;
        }
        if (deliveryTarget == null || !onGround()) return;

        ServerLevel serverLevel = (ServerLevel) level();
        ServerPlayer target = (ServerPlayer) serverLevel.getPlayerByUUID(deliveryTarget);

        if (target == null || !target.isAlive()) {
            abortDelivery();
            return;
        }

        double dist = distanceToSqr(target);

        if (dist > 50.0 * 50.0 && !hasTeleported) {
            hasTeleported = true;
            teleportToTarget(target);
        } else if (dist > 4.0 * 4.0) {
            getNavigation().moveTo(target, 1.2);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        } else {
            getNavigation().stop();
            getLookControl().setLookAt(target, 90.0F, 90.0F);
        }
    }

    private void teleportToTarget(ServerPlayer target) {
        RandomSource rng = random;
        for (int i = 0; i < 16; i++) {
            double x = target.getX() + (rng.nextDouble() - 0.5) * 6.0;
            double z = target.getZ() + (rng.nextDouble() - 0.5) * 6.0;
            BlockPos candidate = BlockPos.containing(x, target.getY(), z);
            if (level().getBlockState(candidate).isAir()
                    && level().getBlockState(candidate.below()).isSolid()) {
                teleportTo(x, candidate.getY(), z);
                fallDistance = 0.0F;
                return;
            }
        }
        BlockPos targetBlock = target.blockPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = targetBlock.offset(dx, 0, dz);
                if (level().getBlockState(pos).isAir() && level().getBlockState(pos.below()).isSolid()) {
                    teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    fallDistance = 0.0F;
                    return;
                }
            }
        }
        teleportTo(target.getX() + 2.0, target.getY(), target.getZ());
        fallDistance = 0.0F;
    }

    private void abortDelivery() {
        if (!getBundle().isEmpty()) {
            spawnAtLocation(getBundle());
        }
        setBundle(ItemStack.EMPTY);
        deliveryTarget = null;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        if (fallDistance > 2.0F) {
            this.playSound(ModSoundEvents.RAT_FALL.get(), 1.0F, 1.0F);
        }
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.RAT_SQUEAK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSoundEvents.RAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.RAT_DEATH.get();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    public static boolean checkRatSpawnRules(EntityType<? extends RatEntity> type, LevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level instanceof ServerLevel serverLevel
                && !serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return false;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        boolean floorOk = level.getBlockState(pos.below()).isSolid();
        boolean underground = level.getBrightness(LightLayer.SKY, pos) == 0;
        boolean result = floorOk && underground;
        if (spawnType == MobSpawnType.NATURAL && ++spawnAttemptCounter % 20 == 1) {
            LOGGER.info("[RatSpawn] attempt #{} at {} floorOk={} underground={} result={}", spawnAttemptCounter, pos, floorOk, underground, result);
        }
        return result;
    }

    @Override
    public RatEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        RatEntity rat = ModEntities.RAT.get().create(level);
        if (rat != null) {
            UUID uuid = getOwnerUUID();
            if (uuid != null) {
                rat.setOwnerUUID(uuid);
                rat.setTame(true, true);
                rat.setPersistenceRequired();
            }
            rat.setVariant(Variant.byId(random.nextInt(Variant.values().length)));
        }
        return rat;
    }

    @Override
    public boolean canMate(Animal otherAnimal) {
        if (otherAnimal == this) return false;
        if (!(otherAnimal instanceof RatEntity rat)) return false;
        if (!isTame() || !rat.isTame()) return false;
        return isInLove() && rat.isInLove();
    }

    private class DeliveryAwareFollowOwnerGoal extends FollowOwnerGoal {
        public DeliveryAwareFollowOwnerGoal(RatEntity rat, double speed, float startDist, float stopDist) {
            super(rat, speed, startDist, stopDist);
        }

        @Override
        public boolean canUse() {
            return onGround() && deliveryTarget == null && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return onGround() && deliveryTarget == null && super.canContinueToUse();
        }
    }
}
