package com.theswarm.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A burrowing titan. It does not walk: it dives underground, tunnels to its prey and bursts up
 * beneath it, then slams with its whole body or sprays acid.
 */
public class Sunderwyrm extends SwarmMob {
    public static final int IDLE = 0, SLAM = 1, SPRAY = 2, DIVE = 3, UNDER = 4, ERUPT = 5;
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Sunderwyrm.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.theswarm.sunderwyrm"),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    /** Ticks spent in the current action; counted on both sides to drive the animation. */
    private int actionTicks;
    private int rest = 40;
    private boolean sprayedLast;

    public Sunderwyrm(EntityType<? extends Sunderwyrm> type, Level level) {
        super(type, level);
        xpReward = 700;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.ATTACK_DAMAGE, 24.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HuntGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, IDLE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) actionTicks = 0;
    }

    public int action() {
        return entityData.get(ACTION);
    }

    public float actionTime(float partialTick) {
        return actionTicks + partialTick;
    }

    private void begin(int action) {
        entityData.set(ACTION, action);
        actionTicks = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        actionTicks++;
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        if (target != null && (action() == IDLE || action() == SPRAY)) face(target);
        boolean enraged = getHealth() < getMaxHealth() / 2;

        switch (action()) {
            case IDLE -> {
                if (target == null || --rest > 0) return;
                double d = distanceTo(target);
                if (d < 11) {
                    begin(SLAM);
                    playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.4F);
                } else if (d < 40 && !sprayedLast && getSensing().hasLineOfSight(target)) {
                    sprayedLast = true;
                    begin(SPRAY);
                    playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.6F);
                } else {
                    sprayedLast = false;
                    begin(DIVE);
                    playSound(SoundEvents.WARDEN_DIG, 4.0F, 0.7F);
                }
            }
            case SLAM -> {
                if (actionTicks == 18) slam(level);
                if (actionTicks >= 34) finish(enraged);
            }
            case SPRAY -> {
                if (target != null && actionTicks >= 14 && actionTicks <= 34 && actionTicks % (enraged ? 2 : 3) == 0) {
                    spit(target);
                }
                if (actionTicks >= 44) finish(enraged);
            }
            case DIVE -> {
                dirt(level, 12);
                if (actionTicks >= 24) begin(UNDER);
            }
            case UNDER -> tunnel(level, target);
            case ERUPT -> {
                if (actionTicks == 5) erupt(level);
                if (actionTicks >= 24) finish(enraged);
            }
            default -> begin(IDLE);
        }
    }

    private void finish(boolean enraged) {
        rest = enraged ? 15 : 35;
        begin(IDLE);
    }

    private void face(LivingEntity target) {
        float yaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX()) * 180 / Math.PI) - 90;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private void tunnel(ServerLevel level, LivingEntity target) {
        if (target != null) {
            Vec3 to = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
            double step = Math.min(0.8, to.length());
            Vec3 move = to.normalize().scale(step);
            double x = getX() + move.x;
            double z = getZ() + move.z;
            if (level.isPositionEntityTicking(BlockPos.containing(x, getY(), z))) {
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (int) Math.floor(x), (int) Math.floor(z));
                setPos(x, ground, z);
            }
        }
        dirt(level, 8);
        if (actionTicks % 6 == 0) playSound(SoundEvents.WARDEN_DIG, 2.0F, 0.5F);
        boolean arrived = target != null && horizontalDistanceSqr(target) < 9;
        // the prey gets a short warning of rumbling ground before the eruption
        if (actionTicks >= 70 || arrived && actionTicks >= 24) {
            begin(ERUPT);
            playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.6F);
        }
    }

    private double horizontalDistanceSqr(LivingEntity other) {
        double dx = other.getX() - getX();
        double dz = other.getZ() - getZ();
        return dx * dx + dz * dz;
    }

    private void dirt(ServerLevel level, int count) {
        BlockState below = level.getBlockState(blockPosition().below());
        if (!below.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), getX(), getY() + 0.2, getZ(),
                    count, 1.6, 0.2, 1.6, 0.15);
        }
    }

    private void slam(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 center = position().add(ahead.scale(6));
        strike(level, new AABB(center, center).inflate(5, 3, 5), 24.0F, 1.6, 0.4);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.3, center.z, 30, 3, 0.2, 3, 0);
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 0.5F);
    }

    private void erupt(ServerLevel level) {
        strike(level, getBoundingBox().inflate(3.5, 1, 3.5), 18.0F, 1.0, 1.1);
        dirt(level, 120);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 3.0F, 0.5F);
    }

    private void strike(ServerLevel level, AABB area, float damage, double push, double lift) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, e -> e != this && canAttack(e))) {
            if (victim.hurt(damageSources().mobAttack(this), damage)) {
                victim.knockback(push, getX() - victim.getX(), getZ() - victim.getZ());
                victim.setDeltaMovement(victim.getDeltaMovement().add(0, lift, 0));
                victim.hurtMarked = true;
            }
        }
    }

    private void spit(LivingEntity target) {
        AcidGlob glob = new AcidGlob(level(), this);
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        glob.setPos(getX() + ahead.x * 2.5, getY() + 5.5, getZ() + ahead.z * 2.5);
        double dx = target.getX() - glob.getX();
        double dz = target.getZ() - glob.getZ();
        double dy = target.getY(0.3) - glob.getY();
        glob.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.09, dz, 1.5F, 9.0F);
        level().addFreshEntity(glob);
        playSound(SoundEvents.LLAMA_SPIT, 2.0F, 0.4F);
    }

    /** Nothing can reach it while it is underground, apart from commands and the void. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return action() == UNDER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPickable() {
        return action() != UNDER && super.isPickable();
    }

    @Override public boolean isPushable() { return false; }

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

    /** Arrives by bursting out of the ground near a player. */
    public void arrive() {
        begin(UNDER);
    }

    @Override public boolean removeWhenFarAway(double distanceSqr) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.35F; }
}
