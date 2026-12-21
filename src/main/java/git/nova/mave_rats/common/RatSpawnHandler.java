package git.nova.mave_rats.common;

import git.nova.mave_rats.entity.RatEntity;
import git.nova.mave_rats.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

public class RatSpawnHandler {

    private static final int TICK_INTERVAL = 320;
    private static final int MAX_RATS_NEAR_PLAYER = 2;
    private static final double RAT_RADIUS = 24.0;

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        if (++tickCounter % TICK_INTERVAL != 0) return;

        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension() != Level.OVERWORLD) continue;
            if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) continue;
            if (level.getDifficulty() == Difficulty.PEACEFUL) continue;
            for (ServerPlayer player : level.players()) {
                spawnRatsNear(player);
            }
        }
    }

    private static void spawnRatsNear(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;

        Vec3 pos = player.position();
        if (level.getBrightness(LightLayer.SKY, BlockPos.containing(pos)) != 0) return;

        List<RatEntity> nearby = level.getEntitiesOfClass(RatEntity.class,
                AABB.ofSize(pos, RAT_RADIUS * 2, RAT_RADIUS * 2, RAT_RADIUS * 2));
        int toSpawn = MAX_RATS_NEAR_PLAYER - nearby.size();
        for (int i = 0; i < toSpawn; i++) {
            BlockPos spot = findSpawnSpot(level, pos);
            if (spot == null) continue;
            if (!SpawnPlacements.checkSpawnRules(ModEntities.RAT.get(), level, MobSpawnType.NATURAL,
                    spot, level.random)) continue;
            RatEntity rat = ModEntities.RAT.get().create(level);
            if (rat == null) continue;
            rat.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5,
                    level.random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(rat) || !rat.checkSpawnObstruction(level)) continue;
            rat.setVariant(RatEntity.Variant.byId(level.random.nextInt(RatEntity.Variant.values().length)));
            level.addFreshEntity(rat);
        }
    }

    private static BlockPos findSpawnSpot(ServerLevel level, Vec3 center) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double dist = 4.0 + level.random.nextDouble() * 16.0;
            int x = (int) Math.floor(center.x + Math.cos(angle) * dist);
            int z = (int) Math.floor(center.z + Math.sin(angle) * dist);
            int y = (int) Math.floor(center.y);
            for (int dy = 6; dy >= -6; dy--) {
                BlockPos candidate = new BlockPos(x, y + dy, z);
                if (level.getBrightness(LightLayer.SKY, candidate) != 0) continue;
                if (!level.getBlockState(candidate).isAir()) continue;
                if (!level.getBlockState(candidate.above()).isAir()) continue;
                if (level.getBlockState(candidate.below()).isAir()) continue;
                return candidate;
            }
        }
        return null;
    }
}
