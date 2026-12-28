package git.nova.mave_rats.item;

import git.nova.mave_rats.entity.RatEntity;
import git.nova.mave_rats.init.ModEntities;
import git.nova.mave_rats.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import com.mojang.authlib.GameProfile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;

import java.util.List;
import java.util.UUID;

public class RatItem extends Item implements Equipable {

    private static final String[] KEYS_TO_STRIP = {
            "Pos", "Motion", "Rotation", "Dimension", "DimensionTag"
    };

    public RatItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.ENTITY_DATA, CustomData.EMPTY).copyTag();
        RatEntity.Variant variant = RatEntity.Variant.byId(tag.getInt("Variant"));
        tooltipComponents.add(Component.translatable(variant.getTooltipKey()).withStyle(ChatFormatting.GRAY));
        RatEntity.Role role = RatEntity.Role.byId(tag.getInt("Role"));
        if (role.hasTooltip()) {
            Style roleStyle = switch (role) {
                case SWISS -> Style.EMPTY.withColor(ChatFormatting.YELLOW);
                case CHEDDAR -> Style.EMPTY.withColor(ChatFormatting.RED);
                case GORGONZOLA -> Style.EMPTY.withColor(TextColor.fromRgb(0x00FF9D));
                default -> Style.EMPTY.withColor(ChatFormatting.GOLD);
            };
            tooltipComponents.add(Component.translatable(role.getTooltipKey()).withStyle(roleStyle));
        }
        if (tag.hasUUID("Owner")) {
            UUID ownerUuid = tag.getUUID("Owner");
            Component ownerName = lookupOwnerComponent(ownerUuid, tag.getString("OwnerName"));
            if (ownerName != null) {
                tooltipComponents.add(Component.translatable(
                        "item." + git.nova.mave_rats.MaveRats.MODID + ".rat_in_hand.tooltip.owner",
                        ownerName).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static Component lookupOwnerComponent(UUID uuid, String fallbackName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
            if (info != null && info.getTabListDisplayName() != null) {
                return info.getTabListDisplayName();
            }
        }
        if (mc.level != null) {
            Player player = mc.level.getPlayerByUUID(uuid);
            if (player != null) {
                return player.getDisplayName();
            }
        }
        if (fallbackName != null && !fallbackName.isEmpty()) {
            return Component.literal(fallbackName);
        }
        if (mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
            if (info != null) {
                return Component.literal(info.getProfile().getName());
            }
        }
        return null;
    }

    public static ItemStack capture(RatEntity rat) {
        ItemStack stack = new ItemStack(ModItems.RAT_IN_HAND.get());
        CompoundTag tag = new CompoundTag();
        rat.saveWithoutId(tag);
        for (String key : KEYS_TO_STRIP) {
            tag.remove(key);
        }
        tag.putString("id", EntityType.getKey(rat.getType()).toString());
        UUID ownerUuid = rat.getOwnerUUID();
        if (ownerUuid != null) {
            String ownerName = null;
            if (rat.getOwner() instanceof net.minecraft.server.level.ServerPlayer serverOwner) {
                ownerName = RatEntity.getRpNickname(serverOwner);
                if (ownerName == null || ownerName.isEmpty()) {
                    ownerName = serverOwner.getName().getString();
                }
            } else if (rat.getOwner() instanceof Player ownerPlayer) {
                ownerName = ownerPlayer.getName().getString();
            } else if (rat.level() instanceof ServerLevel serverLevel) {
                GameProfile profile = serverLevel.getServer().getProfileCache().get(ownerUuid).orElse(null);
                if (profile != null) ownerName = profile.getName();
            }
            if (ownerName != null && !ownerName.isEmpty()) {
                tag.putString("OwnerName", ownerName);
            }
        }
        CustomData.set(DataComponents.ENTITY_DATA, stack, tag);
        if (rat.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, rat.getCustomName());
        }
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }

        RatEntity rat = ModEntities.RAT.get().spawn(serverLevel, stack, player,
                player.blockPosition(), MobSpawnType.SPAWN_EGG, false, false);
        if (rat == null) {
            return InteractionResultHolder.pass(stack);
        }

        Vec3 look = player.getLookAngle();
        rat.moveTo(player.getX(), player.getEyeY() - 0.25, player.getZ(), player.getYRot(), player.getXRot());
        rat.setDeltaMovement(look.x * 1.5, look.y * 1.5 + 0.3, look.z * 1.5);
        rat.hasImpulse = true;
        serverLevel.gameEvent(player, GameEvent.ENTITY_PLACE, player.blockPosition());

        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        Player player = event.getPlayer();
        if (!(stack.getItem() instanceof RatItem) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        event.setCanceled(true);
        RatEntity rat = ModEntities.RAT.get().spawn(serverLevel, stack, player,
                player.blockPosition(), MobSpawnType.SPAWN_EGG, false, false);
        if (rat != null) {
            Vec3 look = player.getLookAngle();
            rat.moveTo(player.getX() + look.x * 0.5, player.getY(), player.getZ() + look.z * 0.5,
                    player.getYRot(), 0.0F);
            serverLevel.gameEvent(player, GameEvent.ENTITY_PLACE, rat.blockPosition());
        }
    }

    @SubscribeEvent
    public static void onItemEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk()
                || !(event.getEntity() instanceof ItemEntity itemEntity)
                || !(itemEntity.getItem().getItem() instanceof RatItem)
                || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack stack = itemEntity.getItem();
        event.setCanceled(true);
        RatEntity rat = ModEntities.RAT.get().spawn(serverLevel, stack, null,
                itemEntity.blockPosition(), MobSpawnType.SPAWN_EGG, false, false);
        if (rat != null) {
            rat.moveTo(itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), itemEntity.getYRot(), 0.0F);
            rat.setDeltaMovement(itemEntity.getDeltaMovement());
            rat.hasImpulse = true;
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState clickedState = level.getBlockState(clicked);

        BlockPos spawnPos = clickedState.getCollisionShape(level, clicked).isEmpty()
                ? clicked
                : clicked.relative(face);

        Player player = context.getPlayer();
        if (ModEntities.RAT.get().spawn(serverLevel, stack, player, spawnPos,
                MobSpawnType.SPAWN_EGG, spawnPos.equals(clicked) && face == Direction.UP, false) != null) {
            if (player != null) {
                // Creative's useItemOn restores the original stack count after this method returns,
                // so replace the inventory slot with a different stack to make the consumption stick.
                ItemStack remainder = stack.getCount() <= 1
                        ? ItemStack.EMPTY
                        : stack.copyWithCount(stack.getCount() - 1);
                player.setItemInHand(context.getHand(), remainder);
            }
            level.gameEvent(player, GameEvent.ENTITY_PLACE, clicked);
        }
        return InteractionResult.CONSUME;
    }
}
