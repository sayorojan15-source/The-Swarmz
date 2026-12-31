package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** A long leap aimed at where the prey is going, not where it is. */
public class PounceGoal extends Goal {
    private final SwarmMob mob;
    private long readyAt;
    private Vec3 lastSeen;

    public PounceGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (target == null) return false;
        Vec3 now = target.position();
        Vec3 motion = lastSeen == null ? Vec3.ZERO : now.subtract(lastSeen);
        lastSeen = now;
        double d = mob.distanceToSqr(target);
        if (!mob.onGround() || d < 16 || d > 81 || mob.level().getGameTime() < readyAt
                || !mob.getSensing().hasLineOfSight(target)) return false;
        // motion is sampled every other tick, so this leads by about ten ticks
        if (motion.lengthSqr() > 4) motion = Vec3.ZERO;
        Vec3 jump = now.add(motion.scale(5)).subtract(mob.position());
        Vec3 flat = new Vec3(jump.x, 0, jump.z).normalize().scale(Math.min(1.2, Math.sqrt(d) * 0.16));
        mob.setDeltaMovement(flat.x, 0.5 + Math.max(0, jump.y) * 0.06, flat.z);
        return true;
    }

    @Override
    public void start() {
        readyAt = mob.level().getGameTime() + 80;
        mob.playSound(SoundEvents.RAVAGER_ROAR, 0.8F, 1.6F);
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.onGround();
    }
}
