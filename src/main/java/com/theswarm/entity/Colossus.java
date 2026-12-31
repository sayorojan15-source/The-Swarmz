package com.theswarm.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** The titan: a walking siege beast with scythes, a ground stomp and back-mounted acid cannons. */
public class Colossus extends SwarmMob {
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.theswarm.colossus"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int stompCooldown = 100;
    private int stompWindup;
    private int barrageCooldown = 80;
    private int barrageShots;

    public Colossus(EntityType<? extends Colossus> type, Level level) {
        super(type, level);
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 800.0)
                .add(Attributes.ARMOR, 16.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 22.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.STEP_HEIGHT, 2.1)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void addAttackGoal() {
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        // below half health everything recharges faster
        int haste = getHealth() < getMaxHealth() / 2 ? 2 : 1;
        stompCooldown -= haste;
        barrageCooldown -= haste;

        if (horizontalCollision && target != null && tickCount % 10 == 0) smashWalls(5.0F);

        if (stompWindup > 0) {
            if (--stompWindup == 0) stomp(level);
        } else if (target != null && stompCooldown <= 0 && distanceToSqr(target) < 81) {
            stompCooldown = 160;
            stompWindup = 8;
            animateAttack();
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
        }

        if (barrageShots > 0) {
            if (target != null && tickCount % 4 == 0) {
                barrageShots--;
                fire(target);
            }
        } else if (target != null && barrageCooldown <= 0 && distanceToSqr(target) > 100
                && distanceToSqr(target) < 48 * 48 && getSensing().hasLineOfSight(target)) {
            barrageCooldown = 140;
            barrageShots = 8;
        }
    }

    private void stomp(ServerLevel level) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8, 2, 8),
                e -> e != this && canAttack(e))) {
            if (victim.hurt(damageSources().mobAttack(this), 14.0F)) {
                victim.knockback(2.0, getX() - victim.getX(), getZ() - victim.getZ());
                victim.setDeltaMovement(victim.getDeltaMovement().add(0, 0.5, 0));
                victim.hurtMarked = true;
            }
        }
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            level.sendParticles(ParticleTypes.EXPLOSION, getX() + Math.cos(a) * 6, getY() + 0.2,
                    getZ() + Math.sin(a) * 6, 1, 0, 0, 0, 0);
        }
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 0.6F);
    }

    private void fire(LivingEntity target) {
        AcidGlob glob = new AcidGlob(level(), this);
        glob.setPos(getX(), getY() + getBbHeight() + 0.5, getZ());
        double dx = target.getX() - glob.getX();
        double dz = target.getZ() - glob.getZ();
        double dy = target.getY(0.3) - glob.getY();
        glob.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, 1.5F, 7.0F);
        level().addFreshEntity(glob);
        playSound(SoundEvents.LLAMA_SPIT, 2.0F, 0.4F);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override public boolean removeWhenFarAway(double distanceSqr) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.4F; }
}
