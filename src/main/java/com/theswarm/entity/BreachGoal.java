package com.theswarm.entity;

import com.theswarm.InvasionData;
import com.theswarm.ScoutManager;
import com.theswarm.SwarmConfig;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameRules;

/** Uses what the stalker learned: when the prey is hidden, go for the weak points in its walls. */
public class BreachGoal extends Goal {
    private final SwarmMob mob;
    private BlockPos point;
    private long nextLook;
    private int time;

    public BreachGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel level) || level.getGameTime() < nextLook) return false;
        nextLook = level.getGameTime() + 40;
        if (mob.mustering()) return false;
        LivingEntity target = mob.getTarget();
        if (target == null || mob.getSensing().hasLineOfSight(target)) return false;
        if (!SwarmConfig.BULWARK_BREAKS_BLOCKS.get() || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return false;
        InvasionData data = InvasionData.get(level);
        if (data.phase != InvasionData.INVASION) return false;
        point = null;
        for (BlockPos known : data.weakPoints) {
            if (known.distSqr(target.blockPosition()) > 24 * 24 || known.distSqr(mob.blockPosition()) > 40 * 40) continue;
            if (point == null || known.distSqr(mob.blockPosition()) < point.distSqr(mob.blockPosition())) point = known;
        }
        return point != null;
    }

    @Override
    public void start() {
        time = 0;
        mob.getNavigation().moveTo(point.getX() + 0.5, point.getY(), point.getZ() + 0.5, 1.15);
    }

    @Override
    public boolean canContinueToUse() {
        return point != null && time < 200 && mob.getTarget() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) mob.level();
        if (++time % 20 == 0) mob.getNavigation().moveTo(point.getX() + 0.5, point.getY(), point.getZ() + 0.5, 1.15);
        if (point.distToCenterSqr(mob.position()) > 3 * 3) return;
        if (time % 10 == 0) mob.animateAttack();
        if (time % 40 == 0) {
            if (ScoutManager.isWeak(level.getBlockState(point))) level.destroyBlock(point, true, mob);
            InvasionData data = InvasionData.get(level);
            data.weakPoints.remove(point);
            data.setDirty();
            point = null;
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
