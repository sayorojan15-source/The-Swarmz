package com.theswarm.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.level.Level;

/** Keeps its distance and lobs acid. */
public class Spitter extends SwarmMob implements RangedAttackMob {
    public Spitter(EntityType<? extends Spitter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void addStrollGoal() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    protected void addAttackGoal() {
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 40, 16.0F));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        AcidGlob glob = new AcidGlob(level(), this);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double dy = target.getY(0.4) - glob.getY();
        double lift = Math.sqrt(dx * dx + dz * dz) * 0.12;
        glob.shoot(dx, dy + lift, dz, 1.2F, 4.0F);
        level().addFreshEntity(glob);
        playSound(SoundEvents.LLAMA_SPIT, 1.0F, 0.6F);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.7F + random.nextFloat() * 0.2F; }
}
