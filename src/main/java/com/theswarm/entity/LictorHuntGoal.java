package com.theswarm.entity;

import com.theswarm.InvasionData;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;

/**
 * The revealed Veilstalker fights as an ambusher: it circles to its prey's back, pounces when they are
 * distracted or weak, lands a couple of cuts and is gone before they can answer. It jinks away from bows.
 */
public class LictorHuntGoal extends Goal {
    private static final int CIRCLE = 0, STRIKE = 1, RETREAT = 2;
    private final Veilstalker mob;
    private int state;
    private int time;
    private int hits;
    private int swing;
    private int dodge;
    private int leap;
    private int side = 1;

    public LictorHuntGoal(Veilstalker mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return !mob.isCloaked() && target != null && target.isAlive()
                && (mob.distanceToSqr(target) < 24 * 24 || mob.getSensing().hasLineOfSight(target));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        enter(STRIKE);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    private void enter(int next) {
        state = next;
        time = 0;
        hits = 0;
        if (mob.getRandom().nextBoolean()) side = -side;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 60, 60);
        time++;
        if (swing > 0) swing--;
        if (dodge > 0) dodge--;
        if (leap > 0) leap--;

        double d = mob.distanceTo(target);
        Vec3 toMe = mob.getEyePosition().subtract(target.getEyePosition()).normalize();
        double facing = target.getViewVector(1).dot(toMe);
        boolean distracted = facing < 0.2 || target instanceof Player p && p.isUsingItem()
                && !(p.getUseItem().getItem() instanceof ProjectileWeaponItem) && !p.isBlocking();
        boolean weak = target.getHealth() < target.getMaxHealth() * 0.4F;
        boolean hurtBadly = mob.getHealth() < mob.getMaxHealth() * 0.35F && !invasion();

        // throws itself sideways out of the line of a drawn bow
        if (dodge == 0 && mob.onGround() && d > 4 && facing > 0.95 && target instanceof Player p && p.isUsingItem()
                && p.getUseItem().getItem() instanceof ProjectileWeaponItem) {
            Vec3 away = new Vec3(-toMe.z, 0, toMe.x).normalize().scale(0.85 * side);
            mob.setDeltaMovement(away.x, 0.35, away.z);
            side = -side;
            dodge = 16;
        }

        if (hurtBadly) {
            // run for it; once clear of them it fades out and recovers
            if (mob.getNavigation().isDone() || time % 20 == 0) fallBack(target, 24, 1.5);
            if (d < 3) cut(target);
            return;
        }

        if (state == STRIKE) {
            if (time % 5 == 1) mob.getNavigation().moveTo(target, 1.35);
            if (leap == 0 && mob.onGround() && d > 4 && d < 10 && (distracted || weak || time > 30)
                    && mob.getSensing().hasLineOfSight(target)) {
                Vec3 way = target.position().subtract(mob.position());
                mob.setDeltaMovement(way.x * 0.17, 0.42 + Math.max(0, way.y) * 0.06, way.z * 0.17);
                mob.playSound(SoundEvents.RAVAGER_ATTACK, 1.5F, 1.6F);
                leap = 60;
            }
            if (cut(target)) hits++;
            // two cuts, or it is not getting there: break off
            if (hits >= 2 && !weak || time > 100) enter(RETREAT);
        } else if (state == CIRCLE) {
            if (time % 8 == 1) {
                // work round to their back
                Vec3 back = target.getViewVector(1).multiply(-1, 0, -1).normalize();
                Vec3 spot = back.yRot(side * Math.max(0, 1.2F - time * 0.03F)).scale(6.5).add(target.position());
                if (!mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.25)) side = -side;
            }
            cut(target);
            if (distracted && time > 10 || weak || time > 70 || d < 3) enter(STRIKE);
        } else {
            if (time == 1) fallBack(target, 14, 1.4);
            if (d < 3) cut(target);
            // no breathing room for anyone badly hurt
            if (weak || time > 45 || time > 15 && mob.getNavigation().isDone()) enter(CIRCLE);
        }
    }

    private boolean invasion() {
        return mob.level() instanceof ServerLevel level && InvasionData.get(level).phase == InvasionData.INVASION;
    }

    private boolean cut(LivingEntity target) {
        if (swing > 0 || !mob.isWithinMeleeAttackRange(target) || !mob.getSensing().hasLineOfSight(target)) return false;
        swing = 14;
        return mob.doHurtTarget(target);
    }

    private void fallBack(LivingEntity target, int range, double speed) {
        Vec3 away = DefaultRandomPos.getPosAway(mob, range, 7, target.position());
        if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, speed);
    }
}
