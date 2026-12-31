package com.theswarm.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Shared behaviour of the walking swarm creatures. */
public abstract class SwarmMob extends Monster {
    protected SwarmMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        addAttackGoal();
        addStrollGoal();
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SwarmMob.class, Broodheart.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    public static final int ATTACK_TICKS = 12;
    private static final byte ATTACK_EVENT = 4;
    private int attackTicks;

    /** 0 when idle, otherwise how far through the strike animation we are. */
    public float attackProgress(float partialTick) {
        return attackTicks <= 0 ? 0 : Math.min(1, (ATTACK_TICKS - attackTicks + partialTick) / ATTACK_TICKS);
    }

    protected void animateAttack() {
        level().broadcastEntityEvent(this, ATTACK_EVENT);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        animateAttack();
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ATTACK_EVENT) attackTicks = ATTACK_TICKS;
        else super.handleEntityEvent(id);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (attackTicks > 0) attackTicks--;
    }

    protected void addStrollGoal() {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    protected void addAttackGoal() {
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, false));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof SwarmMob) && !(target instanceof Broodheart) && super.canAttack(target);
    }
}
