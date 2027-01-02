package com.theswarm.entity;

import com.theswarm.InvasionData;
import com.theswarm.ScoutManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A cloaked spy that studies its prey: where they live, which doors they use, where the walls are thin.
 * Struck, it fights like an ambusher, and slips back out of sight once it has shaken them off.
 */
public class Veilstalker extends SwarmMob {
    private static final EntityDataAccessor<Boolean> CLOAKED =
            SynchedEntityData.defineId(Veilstalker.class, EntityDataSerializers.BOOLEAN);
    private boolean official;
    private int lastContact;

    public Veilstalker(EntityType<? extends Veilstalker> type, Level level) {
        super(type, level);
        xpReward = 80;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 11.0)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new StalkPreyGoal(this));
        goalSelector.addGoal(1, new LictorHuntGoal(this));
        goalSelector.addGoal(2, new FleshHookGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLOAKED, true);
    }

    public boolean isCloaked() {
        return entityData.get(CLOAKED);
    }

    public void reveal() {
        if (!isCloaked()) return;
        entityData.set(CLOAKED, false);
        lastContact = tickCount;
        playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.4F);
    }

    /** Fades out again once nobody has laid eyes or hands on it for a while. */
    private void tryToVanish(ServerLevel level) {
        if (tickCount - lastContact < 200) return;
        Player near = level.getNearestPlayer(getX(), getY(), getZ(), 48, true);
        if (near != null && (distanceToSqr(near) < 16 * 16 || near.hasLineOfSight(this) && distanceToSqr(near) < 32 * 32)) return;
        entityData.set(CLOAKED, true);
        setTarget(null);
        setLastHurtByMob(null);
        getNavigation().stop();
    }

    /** Remembers the doors its prey actually uses, and puts them first in line to be broken. */
    private void watchDoors(ServerLevel level, InvasionData data, Player player) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -3; x <= 3; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -3; z <= 3; z++) {
                    pos.set(player.getBlockX() + x, player.getBlockY() + y, player.getBlockZ() + z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.hasProperty(BlockStateProperties.OPEN) || !state.getValue(BlockStateProperties.OPEN)
                            || !ScoutManager.isWeak(state)) continue;
                    BlockPos door = pos.immutable();
                    if (!data.weakPoints.isEmpty() && data.weakPoints.get(0).equals(door)) return;
                    data.weakPoints.remove(door);
                    data.weakPoints.add(0, door);
                    if (data.weakPoints.size() > 24) data.weakPoints.remove(data.weakPoints.size() - 1);
                    data.setDirty();
                    return;
                }
            }
        }
    }

    public void setOfficial() {
        official = true;
    }

    /** Nothing can target what it cannot see. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return !isCloaked() && super.canBeSeenAsEnemy();
    }

    /** While cloaked it only watches. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !isCloaked() && super.canAttack(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof Player player) {
            lastContact = tickCount;
            reveal();
            if (!player.isCreative()) setTarget(player);
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive() || tickCount % 20 != 0) return;
        InvasionData data = InvasionData.get(level);
        if (official && !getUUID().equals(data.stalker)) {
            discard();
            return;
        }
        if (data.phase == InvasionData.INVASION) {
            reveal();
            return;
        }
        if (!isCloaked()) {
            tryToVanish(level);
            return;
        }
        // it knits itself back together while hidden
        if (tickCount % 40 == 0) heal(1.0F);
        Player watched = level.getNearestPlayer(getX(), getY(), getZ(), 64, true);
        if (watched != null && distanceToSqr(watched) < 48 * 48) watchDoors(level, data, watched);
        // learn where the prey goes, and once near its home, how to get in
        if (tickCount % 100 == 0) {
            Player near = level.getNearestPlayer(getX(), getY(), getZ(), 64, true);
            if (near instanceof ServerPlayer player) ScoutManager.observe(level, data, player);
        }
        BlockPos base = data.base;
        if (base != null && base.distSqr(blockPosition()) < 64 * 64) {
            ScoutManager.probeBase(level, data, (tickCount / 20) % 6);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (official && level() instanceof ServerLevel level) ScoutManager.stalkerDied(level, InvasionData.get(level));
        super.die(source);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!isCloaked()) super.playStepSound(pos, state);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Official", official);
        tag.putBoolean("Cloaked", isCloaked());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        official = tag.getBoolean("Official");
        if (tag.contains("Cloaked")) entityData.set(CLOAKED, tag.getBoolean("Cloaked"));
    }

    @Override public boolean removeWhenFarAway(double distanceSqr) { return false; }
    @Override protected SoundEvent getAmbientSound() { return isCloaked() ? null : SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 1.6F; }
}
