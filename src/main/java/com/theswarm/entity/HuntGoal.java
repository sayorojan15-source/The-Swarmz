package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * Picks prey once a second. Anything alive nearby is fair game; otherwise the creature
 * homes in on the nearest survival player, however far away and even through walls.
 */
public class HuntGoal extends Goal {
    private static final double NEARBY = 16;
    private final SwarmMob mob;
    private int cooldown;

    public HuntGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.noneOf(Flag.class));
        // spread the searches over different ticks
        this.cooldown = mob.getId() % 20;
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity current = mob.getTarget();
        if (current != null && (!current.isAlive() || !mob.canAttack(current))) {
            mob.setTarget(null);
        }
        if (--cooldown > 0) return;
        cooldown = 20;

        // fight back first
        LivingEntity attacker = mob.getLastHurtByMob();
        if (attacker != null && attacker.isAlive() && mob.canAttack(attacker) && mob.distanceToSqr(attacker) < 48 * 48) {
            mob.setTarget(attacker);
            return;
        }

        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(NEARBY, 8, NEARBY),
                e -> e != mob && e.isAlive() && mob.canAttack(e))) {
            double d = mob.distanceToSqr(other);
            if (d < bestDistance && mob.getSensing().hasLineOfSight(other)) {
                best = other;
                bestDistance = d;
            }
        }
        for (Player player : mob.level().players()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive() || !mob.canAttack(player)) continue;
            // players count as much closer than they are, so the swarm prefers them
            double d = mob.distanceToSqr(player) * 0.35;
            if (d < bestDistance) {
                best = player;
                bestDistance = d;
            }
        }
        mob.setTarget(best);
    }
}
