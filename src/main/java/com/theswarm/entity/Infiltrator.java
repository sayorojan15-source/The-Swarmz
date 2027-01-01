package com.theswarm.entity;

import com.theswarm.InvasionData;
import com.theswarm.ScoutManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Creeps to the nearest village and quietly turns its people. Fights only if cornered, until the brood wakes. */
public class Infiltrator extends SwarmMob {
    private boolean official;

    public Infiltrator(EntityType<? extends Infiltrator> type, Level level) {
        super(type, level);
        xpReward = 40;
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new PounceGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(4, new InfiltrateGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    /** Marks the one that came down in the asteroid, which the world keeps track of. */
    public void setOfficial() {
        official = true;
    }

    public boolean isOfficial() {
        return official;
    }

    /** Passes for a shadow: golems and other mobs ignore it until it shows its claws. */
    @Override
    public boolean canBeSeenAsEnemy() {
        if (!level().isClientSide && getTarget() == null && !awake()) return false;
        return super.canBeSeenAsEnemy();
    }

    private boolean awake() {
        return level() instanceof ServerLevel level && InvasionData.get(level).cultAwake;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive() || tickCount % 20 != 0) return;
        InvasionData data = InvasionData.get(level);
        // an old body that was left behind and has since been replaced
        if (official && !getUUID().equals(data.infiltrator)) {
            discard();
            return;
        }
        LivingEntity target = getTarget();
        if (data.cultAwake) {
            if (target == null || !target.isAlive()) {
                setTarget(level.getNearestPlayer(getX(), getY(), getZ(), 48, true));
            }
        } else if (target != null && distanceToSqr(target) > 24 * 24) {
            setTarget(null);   // slips away and goes back to work
        }
    }

    @Override
    public void die(DamageSource source) {
        if (official && level() instanceof ServerLevel level) {
            InvasionData data = InvasionData.get(level);
            data.infiltrator = null;
            data.setDirty();
        }
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Official", official);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        official = tag.getBoolean("Official");
    }

    @Override public boolean removeWhenFarAway(double distanceSqr) { return false; }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
