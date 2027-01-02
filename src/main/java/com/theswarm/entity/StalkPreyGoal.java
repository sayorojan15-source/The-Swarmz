package com.theswarm.entity;

import com.theswarm.InvasionData;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * While cloaked: picks vantage points behind and above its prey, freezes when glanced at, slips behind
 * cover when stared at or aimed at, creeps close to sleepers, and cases the base while the owner is out.
 */
public class StalkPreyGoal extends Goal {
    private final Veilstalker mob;
    private int think;
    private int stare;
    private int settle;
    private int casing;

    public StalkPreyGoal(Veilstalker mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.isCloaked();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        mob.setTarget(null);
        Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 160, true);
        if (player == null) return;
        mob.getLookControl().setLookAt(player, 20, 40);
        if (--think > 0) return;
        think = 5;
        if (settle > 0) settle -= 5;

        double d = Math.sqrt(mob.distanceToSqr(player));
        Vec3 toMe = mob.getEyePosition().subtract(player.getEyePosition()).normalize();
        double facing = player.getViewVector(1).dot(toMe);
        boolean seen = facing > 0.88 && d < 64 && player.hasLineOfSight(mob);
        boolean aimedAt = seen && facing > 0.95 && player.isUsingItem()
                && player.getUseItem().getItem() instanceof ProjectileWeaponItem;
        stare = seen ? stare + 5 : Math.max(0, stare - 5);

        if (aimedAt || stare >= 30) {
            if (hide(player)) stare = 0;
            return;
        }
        if (player.isSleeping()) {
            // as close as it dares, to look them over
            if (d > 9) mob.getNavigation().moveTo(player, 0.7);
            else mob.getNavigation().stop();
            return;
        }
        if (d < 18) {
            if (settle <= 0 && watchFrom(player, 30, 1.35)) settle = 30;
            return;
        }
        if (seen) {
            // not a twitch
            mob.getNavigation().stop();
            return;
        }
        if (caseTheBase(player)) return;
        if (d > 48) {
            double x = mob.getX() + (player.getX() - mob.getX()) / d * 16;
            double z = mob.getZ() + (player.getZ() - mob.getZ()) / d * 16;
            int y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            mob.getNavigation().moveTo(x, y, z, d > 72 ? 1.35 : 0.9);
        } else if (settle <= 0 && mob.getNavigation().isDone()) {
            if (watchFrom(player, 28, 0.75)) settle = 60 + mob.getRandom().nextInt(80);
        }
    }

    /** When the owner is far from home, go round the weak points one by one. */
    private boolean caseTheBase(Player player) {
        if (!(mob.level() instanceof ServerLevel level)) return false;
        InvasionData data = InvasionData.get(level);
        BlockPos base = data.base;
        if (base == null || data.weakPoints.isEmpty() || base.distSqr(player.blockPosition()) < 48 * 48
                || base.distSqr(mob.blockPosition()) > 96 * 96) return false;
        BlockPos point = data.weakPoints.get(Math.floorMod(casing, data.weakPoints.size()));
        if (point.distSqr(mob.blockPosition()) < 4 * 4) casing++;
        else if (mob.getNavigation().isDone() && !mob.getNavigation().moveTo(point.getX() + 0.5, point.getY(), point.getZ() + 0.5, 0.8)) casing++;
        return true;
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return mob.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob))
                .getType() == HitResult.Type.MISS;
    }

    private Vec3 ground(double x, double z) {
        int y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        if (!mob.level().getFluidState(BlockPos.containing(x, y - 1, z)).isEmpty()) return null;
        return new Vec3(x, y, z);
    }

    /** Somewhere nearby that the prey cannot see at all. */
    private boolean hide(Player player) {
        Vec3 best = null;
        double bestScore = -Double.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            Vec3 spot = ground(mob.getX() + (mob.getRandom().nextDouble() - 0.5) * 24,
                    mob.getZ() + (mob.getRandom().nextDouble() - 0.5) * 24);
            if (spot == null || Math.abs(spot.y - mob.getY()) > 8) continue;
            double score = spot.distanceTo(player.position()) - spot.distanceTo(mob.position()) * 0.5;
            if (!clear(player.getEyePosition(), spot.add(0, 1.6, 0))) score += 40;
            // and well out to the side of where they are looking
            score -= player.getViewVector(1).dot(spot.subtract(player.position()).normalize()) * 10;
            if (score > bestScore) {
                bestScore = score;
                best = spot;
            }
        }
        return best != null && mob.getNavigation().moveTo(best.x, best.y, best.z, 1.5);
    }

    /** The best place to watch from: behind them, higher up, with a clear line of sight. */
    private boolean watchFrom(Player player, double radius, double speed) {
        Vec3 best = null;
        double bestScore = -Double.MAX_VALUE;
        Vec3 look = player.getViewVector(1);
        for (int i = 0; i < 16; i++) {
            double angle = mob.getRandom().nextDouble() * Math.PI * 2;
            double out = radius + (mob.getRandom().nextDouble() - 0.5) * 12;
            Vec3 spot = ground(player.getX() + Math.cos(angle) * out, player.getZ() + Math.sin(angle) * out);
            if (spot == null || Math.abs(spot.y - player.getY()) > 16) continue;
            double ahead = look.dot(spot.subtract(player.position()).normalize());
            double score = -ahead * 6 + Math.max(-4, Math.min(8, spot.y - player.getY())) * 0.6
                    - spot.distanceTo(mob.position()) * 0.08;
            if (clear(player.getEyePosition(), spot.add(0, 2.2, 0))) score += ahead < 0.4 ? 5 : -6;
            if (score > bestScore) {
                bestScore = score;
                best = spot;
            }
        }
        return best != null && mob.getNavigation().moveTo(best.x, best.y, best.z, speed);
    }
}
