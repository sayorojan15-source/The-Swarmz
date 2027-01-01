package com.theswarm.entity;

import com.theswarm.SwarmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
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
        goalSelector.addGoal(2, new MarchOnPreyGoal(this));
        addAttackGoal();
        goalSelector.addGoal(1, new BreachGoal(this));
        addStrollGoal();
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HuntGoal(this));
    }

    public static final int ATTACK_TICKS = 12;
    private static final byte ATTACK_EVENT = 4;
    private int attackTicks;
    private int attackCount;

    /** Lets the model alternate which arm strikes. */
    public int attackCount() {
        return attackCount;
    }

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
        if (id == ATTACK_EVENT) {
            attackTicks = ATTACK_TICKS;
            attackCount++;
        } else {
            super.handleEntityEvent(id);
        }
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
        return !(target instanceof SwarmMob) && !com.theswarm.ScoutManager.isHybrid(target) && !(target instanceof Broodheart) && !(target instanceof ArmorStand)
                && super.canAttack(target);
    }

    /** Breaks weak blocks around the upper body. Containers, machines and hard blocks are spared. */
    protected void smashWalls(float maxHardness) {
        if (!SwarmConfig.BULWARK_BREAKS_BLOCKS.get() || !level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        AABB box = getBoundingBox().inflate(0.7, 0.0, 0.7);
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 1.0, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level().getBlockState(pos);
            float hardness = state.getDestroySpeed(level(), pos);
            if (state.isAir() || state.hasBlockEntity() || hardness < 0 || hardness > maxHardness) continue;
            broke |= level().destroyBlock(pos.immutable(), true, this);
        }
        if (broke) playSound(SoundEvents.RAVAGER_ATTACK, 2.0F, 0.6F);
    }

    /** Hunters are only removed when they are very far from every player. */
    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return distanceSqr > 200 * 200;
    }
}
