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
    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return !effect.is(net.minecraft.world.effect.MobEffects.POISON) && super.canBeAffected(effect);
    }

    protected SwarmMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        // water does not put them off
        setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
        var step = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT);
        if (step != null && step.getBaseValue() < 1.05) step.setBaseValue(1.05);
    }

    // ---- orders from the horde, and getting past whatever is in the way

    private net.minecraft.world.phys.Vec3 order;
    private net.minecraft.world.phys.Vec3 lastSpot;
    private double orderSpeed;
    private boolean mustering;
    private long orderedAt;
    private int stuck;
    private int climbing;

    void order(net.minecraft.world.phys.Vec3 spot, double speed, boolean gathering) {
        order = spot != null && flies() ? spot.add(0, 3, 0) : spot;
        orderSpeed = speed;
        mustering = gathering;
        orderedAt = level().getGameTime();
    }

    /** Null when there is no order, including one the horde has stopped repeating. */
    net.minecraft.world.phys.Vec3 order() {
        return level().getGameTime() - orderedAt > 30 ? null : order;
    }

    double orderSpeed() {
        return orderSpeed;
    }

    boolean mustering() {
        return mustering && order() != null;
    }

    int stuck() {
        return stuck;
    }

    @Override
    public boolean onClimbable() {
        return climbing > 0 && horizontalCollision || super.onClimbable();
    }

    @Override
    public int getMaxFallDistance() {
        return 10;
    }

    private boolean flies() {
        return this instanceof Gloomwing || this instanceof NewBrood.Floater;
    }

    private void getUnstuck() {
        if (climbing > 0) climbing--;
        LivingEntity target = getTarget();
        if (flies() || target == null || mustering()) return;
        // the titans and scouts have their own ways of getting about
        if (this instanceof Mawlock || this instanceof Sunderwyrm || this instanceof Colossus
                || this instanceof Veilstalker || this instanceof Infiltrator) return;
        // a wall between them and prey overhead: they climb over one another to reach it
        if (horizontalCollision && target.getY() > getY() + 1.5 && getBbWidth() < 1.3F && tickCount % 5 == 0
                && !level().getEntitiesOfClass(SwarmMob.class, getBoundingBox().inflate(0.35), e -> e != this).isEmpty()) {
            setDeltaMovement(getDeltaMovement().x, 0.38, getDeltaMovement().z);
        }
        if (tickCount % 20 != 0) return;
        boolean trying = horizontalCollision || !getNavigation().isDone() || !getSensing().hasLineOfSight(target);
        boolean still = lastSpot != null && position().distanceToSqr(lastSpot) < 1.0;
        lastSpot = position();
        stuck = trying && still && distanceToSqr(target) > 9 ? stuck + 1 : 0;
        if (stuck < 2) return;
        if (getBbWidth() < 1.3F) {
            climbing = 60;
            if (onGround()) getJumpControl().jump();
            // if climbing has not helped either, they start tearing at soft walls
            if (stuck >= 5) smashWalls(1.5F);
        } else {
            smashWalls(3.0F);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new HordeGoal(this));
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
        if (!level().isClientSide && isAlive()) getUnstuck();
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
