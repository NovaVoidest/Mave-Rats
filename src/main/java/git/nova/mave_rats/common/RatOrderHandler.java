package git.nova.mave_rats.common;

import git.nova.mave_rats.entity.RatEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Comparator;
import java.util.List;

public final class RatOrderHandler {

    private static final double ORDER_RADIUS = 24.0;

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (tryOrder(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (tryOrder(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean tryOrder(Player player, Level rawLevel, InteractionHand hand, Entity target) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        if (!(rawLevel instanceof ServerLevel level)) return false;
        if (!player.getItemInHand(hand).isEmpty()) return false;
        if (target == serverPlayer || target instanceof RatEntity) return false;
        if (!(target instanceof LivingEntity living)) return false;

        List<RatEntity> rats = level.getEntitiesOfClass(RatEntity.class,
                AABB.ofSize(serverPlayer.position(), ORDER_RADIUS * 2, ORDER_RADIUS * 2, ORDER_RADIUS * 2),
                rat -> rat.isTame() && rat.isOwnedBy(serverPlayer) && rat.isAvailableForOrder());
        if (rats.isEmpty()) return false;
        rats.sort(Comparator.comparingDouble(rat -> rat.distanceToSqr(serverPlayer)));

        if (living instanceof ServerPlayer targetPlayer && !targetPlayer.getMainHandItem().isEmpty()) {
            for (RatEntity rat : rats) {
                if (rat.getRole() == RatEntity.Role.GORGONZOLA) {
                    rat.orderSteal(targetPlayer, serverPlayer);
                    return true;
                }
            }
        }

        for (RatEntity rat : rats) {
            if (rat.getRole() == RatEntity.Role.CHEDDAR) {
                rat.orderAttack(living);
                return true;
            }
        }
        return false;
    }

    private RatOrderHandler() {
    }
}
