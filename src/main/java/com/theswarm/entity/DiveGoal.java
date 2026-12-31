package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Circle overhead, swoop in to strike, climb away again. */
public class DiveGoal extends Goal {
    private final SwarmMob mob;
    private int timer;
    private boolean diving;

    public DiveGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        diving = false;
        timer = 20 + mob.getRandom().nextInt(30);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        timer--;
        if (diving) {
            mob.getMoveControl().setWantedPosition(target.getX(), target.getY(0.6), target.getZ(), 1.8);
            boolean hit = mob.getBoundingBox().inflate(0.4).intersects(target.getBoundingBox());
            if (hit) mob.doHurtTarget(target);
            if (hit || timer <= 0) {
                diving = false;
                timer = 40 + mob.getRandom().nextInt(30);
            }
        } else {
            double angle = mob.tickCount * 0.06 + mob.getId();
            mob.getMoveControl().setWantedPosition(target.getX() + Math.cos(angle) * 8, target.getY() + 6,
                    target.getZ() + Math.sin(angle) * 8, 1.2);
            if (timer <= 0 && mob.getSensing().hasLineOfSight(target)) {
                diving = true;
                timer = 40;
            }
        }
    }
}
