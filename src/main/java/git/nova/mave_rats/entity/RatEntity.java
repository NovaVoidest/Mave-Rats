package git.nova.mave_rats.entity;

import com.mojang.logging.LogUtils;
import git.nova.mave_rats.MaveRats;
import git.nova.mave_rats.init.ModEntities;
import git.nova.mave_rats.init.ModItems;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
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

    public enum Role {
        NONE(0, ""),
        SWISS(1, "swiss"),
        CHEDDAR(2, "cheddar"),
        GORGONZOLA(3, "gorgonzola");

        private static final Role[] BY_ID = values();
        final int id;
        final String name;

        Role(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public static Role byId(int id) {
            if (id < 0 || id >= BY_ID.length) return NONE;
            return BY_ID[id];
        }

        public boolean hasTooltip() {
            return this != NONE;
        }

        public String getTooltipKey() {
            return "item." + MaveRats.MODID + ".rat_in_hand.role." + name;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(RatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(RatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_BUNDLE =
            SynchedEntityData.defineId(RatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final Logger LOGGER = LogUtils.getLogger();
    private static int spawnAttemptCounter = 0;

    public final AnimationState sittingAnimationState = new AnimationState();
    public final AnimationState standingAnimationState = new AnimationState();

    private UUID deliveryTarget;
    private UUID attackOrderTarget;
    private UUID stealTarget;
    private boolean hasTeleported;
    private boolean hasStoredVariant;

    public RatEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new CheddarMeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new RoleAwarePanicGoal(this, 1.5));
        goalSelector.addGoal(4, new DeliveryAwareFollowOwnerGoal(this, 1.0, 10.0F, 5.0F));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new RoleOwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new RoleOwnerHurtTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_ROLE, 0);
        builder.define(DATA_BUNDLE, ItemStack.EMPTY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant().id);
        tag.putInt("Role", getRole().id);
        if (!getBundle().isEmpty()) {
            tag.put("Bundle", getBundle().save(registryAccess(), new CompoundTag()));
        }
        if (deliveryTarget != null) {
            tag.putUUID("DeliveryTarget", deliveryTarget);
            tag.putBoolean("HasTeleported", hasTeleported);
        }
        if (attackOrderTarget != null) {
            tag.putUUID("AttackOrderTarget", attackOrderTarget);
        }
        if (stealTarget != null) {
            tag.putUUID("StealTarget", stealTarget);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byId(tag.getInt("Variant")));
            hasStoredVariant = true;
        }
        if (tag.contains("Role")) {
            setRole(Role.byId(tag.getInt("Role")));
        }
        if (tag.contains("Bundle")) {
            setBundle(ItemStack.parseOptional(registryAccess(), tag.getCompound("Bundle")));
        }
        if (tag.hasUUID("DeliveryTarget")) {
            deliveryTarget = tag.getUUID("DeliveryTarget");
            hasTeleported = tag.getBoolean("HasTeleported");
        }
        if (tag.hasUUID("AttackOrderTarget")) {
            attackOrderTarget = tag.getUUID("AttackOrderTarget");
        }
        if (tag.hasUUID("StealTarget")) {
            stealTarget = tag.getUUID("StealTarget");
        }
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant v) {
        entityData.set(DATA_VARIANT, v.id);
    }

    public Role getRole() {
        return Role.byId(entityData.get(DATA_ROLE));
    }

    public void setRole(Role role) {
        entityData.set(DATA_ROLE, role.id);
    }

    public boolean isAvailableForOrder() {
        return getRole() != Role.NONE
                && !isOrderedToSit()
                && deliveryTarget == null
                && stealTarget == null
                && !hasBundle();
    }

    public void orderAttack(LivingEntity target) {
        if (getRole() != Role.CHEDDAR) return;
        if (target == null || !target.isAlive() || target == this) return;
        if (isTame() && isOwnedBy(target)) return;
        attackOrderTarget = target.getUUID();
        setOrderedToSit(false);
        setTarget(target);
    }

    public void orderSteal(ServerPlayer target, Player owner) {
        if (getRole() != Role.GORGONZOLA) return;
        if (target == null || !target.isAlive() || target == owner) return;
        if (deliveryTarget != null || hasBundle()) return;
        stealTarget = target.getUUID();
        attackOrderTarget = null;
        setTarget(null);
        setOrderedToSit(false);
        getNavigation().stop();
    }

    private static Role roleForCheese(ItemStack stack) {
        Item item = stack.getItem();
        if (item == ModItems.SWISS_CHEESE.get()) return Role.SWISS;
        if (item == ModItems.CHEDDAR_CHEESE.get()) return Role.CHEDDAR;
        if (item == ModItems.GORGONZOLA_CHEESE.get()) return Role.GORGONZOLA;
        return Role.NONE;
    }

    private static net.minecraft.core.particles.SimpleParticleType particlesForRole(Role role) {
        return switch (role) {
            case SWISS -> net.minecraft.core.particles.ParticleTypes.END_ROD;
            case CHEDDAR -> net.minecraft.core.particles.ParticleTypes.RAID_OMEN;
            case GORGONZOLA -> net.minecraft.core.particles.ParticleTypes.TRIAL_OMEN;
            default -> net.minecraft.core.particles.ParticleTypes.END_ROD;
        };
    }

    private void applyCheeseRole(Role role) {
        Role previous = getRole();
        if (previous == role) return;
        if (previous == Role.GORGONZOLA && stealTarget != null) {
            abortSteal();
        }
        if (previous == Role.SWISS && deliveryTarget != null) {
            abortDelivery();
        }
        if (previous == Role.CHEDDAR) {
            attackOrderTarget = null;
            setTarget(null);
        }
        setRole(role);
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
                .add(Attributes.ATTACK_DAMAGE, 2.0)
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
            boolean isCheese = roleForCheese(stack) != Role.NONE;
            boolean isTargetRetrieval = hasBundle() && deliveryTarget != null && player.getUUID().equals(deliveryTarget);
            boolean isOwnerAction = isTame() && isOwnedBy(player);
            return isTaming || isCheese || isTargetRetrieval || isOwnerAction ? InteractionResult.SUCCESS : InteractionResult.PASS;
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

        Role cheeseRole = roleForCheese(stack);
        if (cheeseRole != Role.NONE) {
            applyCheeseRole(cheeseRole);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT, 0.6F, 1.2F);
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(particlesForRole(cheeseRole),
                        getX(), getY() + getBbHeight() * 0.7, getZ(),
                        8, 0.3, 0.2, 0.3, 0.04);
            }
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

            if (stack.has(DataComponents.CUSTOM_NAME) && getRole() == Role.SWISS) {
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

    private static volatile boolean rpNameLookupInitialized = false;
    private static java.lang.reflect.Method rpGetNicknameMethod = null;

    private static String getRpNickname(ServerPlayer player) {
        if (!rpNameLookupInitialized) {
            rpNameLookupInitialized = true;
            if (net.neoforged.fml.ModList.get().isLoaded("nova_rp_engine")) {
                try {
                    Class<?> helper = Class.forName("git.nova.nova_rp_engine.util.RpNameHelper");
                    rpGetNicknameMethod = helper.getMethod("getNickname", ServerPlayer.class);
                } catch (Throwable ignored) {
                    rpGetNicknameMethod = null;
                }
            }
        }
        if (rpGetNicknameMethod != null) {
            try {
                Object result = rpGetNicknameMethod.invoke(null, player);
                if (result instanceof String s && !s.isBlank()) {
                    return s;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean matchesPlayerName(ServerPlayer player, String name) {
        if (player.getScoreboardName().equalsIgnoreCase(name)
                || player.getDisplayName().getString().equalsIgnoreCase(name)) {
            return true;
        }
        String rpNick = getRpNickname(player);
        return rpNick != null && rpNick.equalsIgnoreCase(name);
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
        ServerLevel serverLevel = (ServerLevel) level();

        if (stealTarget != null) {
            if (getRole() == Role.GORGONZOLA) {
                tickSteal(serverLevel);
            } else {
                abortSteal();
            }
            return;
        }

        if (attackOrderTarget != null) {
            if (getRole() != Role.CHEDDAR) {
                attackOrderTarget = null;
            } else {
                LivingEntity target = resolveLiving(serverLevel, attackOrderTarget);
                if (target == null || !target.isAlive() || target == this
                        || (isTame() && isOwnedBy(target))
                        || target.distanceToSqr(this) > 48.0 * 48.0) {
                    attackOrderTarget = null;
                } else if (getTarget() != target) {
                    setTarget(target);
                }
            }
        }

        if (deliveryTarget == null) return;
        if (getRole() != Role.SWISS) {
            abortDelivery();
            return;
        }
        if (!onGround()) return;

        ServerPlayer target = serverLevel.getServer().getPlayerList().getPlayer(deliveryTarget);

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

    private static LivingEntity resolveLiving(ServerLevel level, UUID uuid) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
        if (player != null) return player;
        Entity entity = level.getEntity(uuid);
        return entity instanceof LivingEntity living ? living : null;
    }

    private void tickSteal(ServerLevel serverLevel) {
        if (hasBundle()) {
            UUID ownerUuid = getOwnerUUID();
            ServerPlayer owner = ownerUuid == null ? null : serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
            if (owner == null || !owner.isAlive()) {
                spawnAtLocation(getBundle());
                setBundle(ItemStack.EMPTY);
                stealTarget = null;
                return;
            }
            double dist = distanceToSqr(owner);
            if (dist > 2.5 * 2.5) {
                getNavigation().moveTo(owner, 1.2);
                getLookControl().setLookAt(owner, 30.0F, 30.0F);
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(owner, 90.0F, 90.0F);
                giveBundleToPlayer(owner);
                stealTarget = null;
            }
            return;
        }

        ServerPlayer target = serverLevel.getServer().getPlayerList().getPlayer(stealTarget);
        if (target == null || !target.isAlive()) {
            stealTarget = null;
            return;
        }

        double dist = distanceToSqr(target);
        if (dist > 1.8 * 1.8) {
            getNavigation().moveTo(target, 1.2);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        } else {
            getNavigation().stop();
            getLookControl().setLookAt(target, 90.0F, 90.0F);
            ItemStack held = target.getMainHandItem();
            if (!held.isEmpty()) {
                ItemStack stolen = held.copy();
                target.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                target.containerMenu.broadcastChanges();
                setBundle(stolen);
                playSound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.8F, 1.0F);
            } else {
                stealTarget = null;
            }
        }
    }

    private void abortSteal() {
        if (!getBundle().isEmpty()) {
            spawnAtLocation(getBundle());
        }
        setBundle(ItemStack.EMPTY);
        stealTarget = null;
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
    public void die(DamageSource source) {
        if (!level().isClientSide && hasBundle()) {
            spawnAtLocation(getBundle());
            setBundle(ItemStack.EMPTY);
        }
        super.die(source);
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

        private boolean isBusy() {
            return deliveryTarget != null || stealTarget != null || getTarget() != null;
        }

        @Override
        public boolean canUse() {
            return onGround() && !isBusy() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return onGround() && !isBusy() && super.canContinueToUse();
        }
    }

    private class RoleOwnerHurtByTargetGoal extends OwnerHurtByTargetGoal {
        public RoleOwnerHurtByTargetGoal(RatEntity rat) {
            super(rat);
        }

        @Override
        public boolean canUse() {
            return getRole() == Role.CHEDDAR && super.canUse();
        }
    }

    private class RoleOwnerHurtTargetGoal extends OwnerHurtTargetGoal {
        public RoleOwnerHurtTargetGoal(RatEntity rat) {
            super(rat);
        }

        @Override
        public boolean canUse() {
            return getRole() == Role.CHEDDAR && super.canUse();
        }
    }

    private class CheddarMeleeAttackGoal extends MeleeAttackGoal {
        public CheddarMeleeAttackGoal(PathfinderMob mob, double speedModifier, boolean followingTargetEvenIfNotSeen) {
            super(mob, speedModifier, followingTargetEvenIfNotSeen);
        }

        @Override
        public boolean canUse() {
            return getRole() == Role.CHEDDAR && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return getRole() == Role.CHEDDAR && super.canContinueToUse();
        }
    }

    private class RoleAwarePanicGoal extends PanicGoal {
        public RoleAwarePanicGoal(PathfinderMob mob, double speedModifier) {
            super(mob, speedModifier);
        }

        @Override
        public boolean canUse() {
            return getRole() != Role.CHEDDAR && super.canUse();
        }
    }
}
