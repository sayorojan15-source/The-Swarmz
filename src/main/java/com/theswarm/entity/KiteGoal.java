package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Holds a firing distance: backs off when rushed, strafes while shooting, leads moving prey. */
public class KiteGoal extends Goal {
    private final Spitter mob;
    private int cooldown = 20;
    private int repath;
    private float strafe = 0.5F;
    private Vec3 lastSeen;
    private Vec3 motion = Vec3.ZERO;

    public KiteGoal(Spitter mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.distanceToSqr(target) <= 28 * 28;
    }

    @Override
    public void start() {
        lastSeen = null;
        motion = Vec3.ZERO;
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
        if (target == null) return;
        Vec3 now = target.position();
        if (lastSeen != null) motion = now.subtract(lastSeen);
        lastSeen = now;
        mob.getLookControl().setLookAt(target, 30, 30);
        double d = mob.distanceTo(target);
        boolean sees = mob.getSensing().hasLineOfSight(target);
        if (--repath <= 0) {
            repath = 15;
            if (d < 8) {
                Vec3 away = mob.position().subtract(now).normalize().scale(8).add(mob.position());
                mob.getNavigation().moveTo(away.x, away.y, away.z, 1.25);
            } else if (d > 16 || !sees) {
                mob.getNavigation().moveTo(target, 1.0);
            } else {
                mob.getNavigation().stop();
                if (mob.getRandom().nextInt(3) == 0) strafe = -strafe;
            }
        }
        if (d >= 8 && d <= 16 && sees) mob.getMoveControl().strafe(0, strafe);
        if (--cooldown <= 0 && sees && d < 22) {
            cooldown = 35;
            // acid flies about 1.2 blocks a tick
            Vec3 lead = motion.lengthSqr() < 1 ? motion.scale(d / 1.2) : Vec3.ZERO;
            mob.spitAt(now.add(lead.x, target.getBbHeight() * 0.4, lead.z));
        }
    }
}
