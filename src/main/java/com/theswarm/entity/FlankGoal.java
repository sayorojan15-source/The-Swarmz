package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Each swarmer approaches from its own side, so a pack closes in as a ring. */
public class FlankGoal extends Goal {
    private final SwarmMob mob;
    private int cooldown;

    public FlankGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (mob.order() != null || target == null || !target.isAlive()) return false;
        double d = mob.distanceToSqr(target);
        return d > 36 && d < 28 * 28;
    }

    @Override
    public void start() {
        cooldown = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || --cooldown > 0) return;
        cooldown = 10;
        double angle = mob.getId() * 2.4;
        mob.getNavigation().moveTo(target.getX() + Math.cos(angle) * 4, target.getY(),
                target.getZ() + Math.sin(angle) * 4, 1.2);
    }
}
