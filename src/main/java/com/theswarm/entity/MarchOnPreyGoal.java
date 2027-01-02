package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;

/** Closes long distances in short hops, which is far cheaper than one huge path search. */
public class MarchOnPreyGoal extends Goal {
    private static final double START = 28;
    private static final double HOP = 20;
    private final SwarmMob mob;
    private int cooldown;

    public MarchOnPreyGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (mob.order() != null) return false;
        return target != null && target.isAlive() && mob.distanceToSqr(target) > START * START;
    }

    @Override
    public void start() {
        cooldown = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null || (--cooldown > 0 && !mob.getNavigation().isDone())) return;
        cooldown = 30;
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1) return;
        double x = mob.getX() + dx / length * HOP;
        double z = mob.getZ() + dz / length * HOP;
        double y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        // flyers stay above the ground, walkers underground aim for the prey's height
        if (mob instanceof Gloomwing) y += 4;
        else if (mob.getY() < y - 6) y = target.getY();
        mob.getNavigation().moveTo(x, y, z, 1.15);
    }
}
