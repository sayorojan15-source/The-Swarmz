package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Once revealed, drags prey into scythe range with barbed tendrils. */
public class FleshHookGoal extends Goal {
    private final Veilstalker mob;
    private long readyAt;

    public FleshHookGoal(Veilstalker mob) {
        this.mob = mob;
        setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (mob.isCloaked() || target == null || mob.level().getGameTime() < readyAt) return false;
        double d = mob.distanceToSqr(target);
        return d > 36 && d < 16 * 16 && mob.getSensing().hasLineOfSight(target);
    }

    @Override
    public void start() {
        LivingEntity target = mob.getTarget();
        if (target == null || !(mob.level() instanceof ServerLevel level)) return;
        readyAt = level.getGameTime() + 120;
        Vec3 from = mob.getEyePosition();
        Vec3 line = target.getEyePosition().subtract(from);
        for (int i = 1; i < 12; i++) {
            Vec3 at = from.add(line.scale(i / 12.0));
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0);
        }
        mob.animateAttack();
        mob.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 2.0F, 0.5F);
        if (target.hurt(mob.damageSources().mobAttack(mob), 4.0F)) {
            Vec3 pull = mob.position().subtract(target.position());
            target.setDeltaMovement(pull.x * 0.16, 0.35 + Math.max(0, pull.y) * 0.08, pull.z * 0.16);
            target.hurtMarked = true;
        }
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
