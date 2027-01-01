package com.theswarm;

import com.theswarm.entity.Broodheart;
import com.theswarm.entity.SwarmMob;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * While a wave is under way, the monsters of the overworld stand with everyone else against the swarm.
 * Allies carry the entity tag "theswarm_ally" so that other mods can recognise them and hold fire.
 */
public final class OverworldAgreement {
    private OverworldAgreement() {}

    public static final String TAG = "theswarm_ally";
    /** Units from this mod are defenders, whatever class they are built on. */
    private static final String DEFENDERS = "turretmod";
    private static final double SEEK = 32;

    private static boolean inForce(Level level) {
        return level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD
                && InvasionData.get(server).phase == InvasionData.INVASION;
    }

    private static boolean isSwarm(Entity entity) {
        return entity instanceof SwarmMob || entity instanceof Broodheart;
    }

    /** An ordinary monster that would normally be an enemy. Disguised brood members are not. */
    private static boolean isMonster(Entity entity) {
        return entity instanceof Mob && entity instanceof Enemy && !isSwarm(entity) && !(entity instanceof WitherBoss)
                && !ScoutManager.isHybrid(entity)
                && !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(DEFENDERS);
    }

    private static boolean isAlly(Entity entity) {
        return entity != null && isMonster(entity) && inForce(entity.level());
    }

    /** Nobody on the same side picks a fight with each other. */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || isSwarm(target)) return;
        LivingEntity mob = event.getEntity();
        if (isSwarm(mob)) return;
        // monsters leave everyone else alone, and defenders leave the monsters alone
        if (isAlly(mob) || isAlly(target)) event.setCanceled(true);
    }

    /** Catches stray arrows, blasts, and units that shoot without ever choosing a target. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity() != null
                ? event.getSource().getEntity() : event.getSource().getDirectEntity();
        if (attacker == null || attacker == victim || isSwarm(attacker) || isSwarm(victim)) return;
        if (isAlly(attacker)) {
            event.setCanceled(true);
        } else if (isAlly(victim) && !(attacker instanceof net.minecraft.world.entity.player.Player)) {
            // players may still strike an ally if they choose to
            event.setCanceled(true);
        }
    }

    /** An allied creeper may blow itself up against the swarm, but it spares your buildings. */
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (isAlly(event.getExplosion().getDirectSourceEntity()) || isAlly(event.getExplosion().getIndirectSourceEntity())) {
            event.getAffectedBlocks().clear();
        }
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level) || !mob.isAlive()) return;
        boolean tagged = mob.getTags().contains(TAG);
        // the sun does not take an ally away in the middle of the war
        if (tagged && mob.isOnFire() && !mob.isInLava() && level.isDay() && level.canSeeSky(mob.blockPosition())) mob.clearFire();
        if (mob.tickCount % 20 != 1) return;
        boolean ally = isAlly(mob);
        if (!ally) {
            if (tagged) {
                // the agreement is over
                mob.removeTag(TAG);
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
            }
            return;
        }
        if (!tagged) mob.addTag(TAG);
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive() && isSwarm(target)) return;
        LivingEntity closest = null;
        for (Mob other : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(SEEK, 12, SEEK),
                e -> isSwarm(e) && e.isAlive() && e.canBeSeenAsEnemy())) {
            if (closest == null || mob.distanceToSqr(other) < mob.distanceToSqr(closest)) closest = other;
        }
        mob.setTarget(closest);
    }
}
