package com.theswarm.entity;

import com.theswarm.Infection;
import com.theswarm.InvasionData;
import com.theswarm.Registry;
import com.theswarm.ScoutManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;

/** A falling bio pod. Craters natural ground on impact and releases its cargo. */
public class DropPod extends Entity {
    private boolean carriesHeart;

    public DropPod(EntityType<? extends DropPod> type, Level level) {
        super(type, level);
    }

    public void setCarriesHeart(boolean value) {
        carriesHeart = value;
    }

    private static final EntityDataAccessor<Boolean> TITAN =
            SynchedEntityData.defineId(DropPod.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> ASTEROID =
            SynchedEntityData.defineId(DropPod.class, EntityDataSerializers.BOOLEAN);

    public boolean isAsteroid() {
        return entityData.get(ASTEROID);
    }

    public void setAsteroid(boolean value) {
        entityData.set(ASTEROID, value);
    }

    public boolean isTitan() {
        return entityData.get(TITAN);
    }

    public void setTitan(boolean value) {
        entityData.set(TITAN, value);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TITAN, false);
        builder.define(ASTEROID, false);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, Math.max(-1.4, getDeltaMovement().y - 0.05), 0);
        move(MoverType.SELF, getDeltaMovement());
        if (level().isClientSide && isAsteroid()) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, true,
                        getX() + random.nextGaussian() * 0.4, getY() + 1.5 + i * 0.5, getZ() + random.nextGaussian() * 0.4, 0, 0.05, 0);
            }
        } else if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, true,
                        getX() + random.nextGaussian() * 0.4, getY() + 2.5 + i * 0.4, getZ() + random.nextGaussian() * 0.4, 0, 0.05, 0);
                level().addParticle(ParticleTypes.ITEM_SLIME, getX() + random.nextGaussian() * 0.5, getY() + 2, getZ() + random.nextGaussian() * 0.5, 0, 0, 0);
            }
        } else if (onGround() || isInWater() || isInLava()) {
            burst((ServerLevel) level());
        } else if (getY() < level().getMinBuildHeight()) {
            discard();
        }
    }

    /** A small smoking crater, with rock around it, that does not look like an invasion. */
    private void crash(ServerLevel level) {
        BlockPos center = blockPosition();
        level.explode(this, getX(), getY() + 0.5, getZ(), 3.0F, Level.ExplosionInteraction.NONE);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(3, 0, 3))) {
            double d = pos.distSqr(center.below());
            if (d <= 5 && pos.getY() < center.getY() && Infection.canConsume(level, pos)) {
                level.destroyBlock(pos, false);
            } else if (d <= 12 && random.nextInt(3) == 0 && Infection.canConsume(level, pos)) {
                level.setBlockAndUpdate(pos.immutable(), (random.nextInt(5) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState());
            }
        }
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, getX(), getY(), getZ(), 40, 1.0, 0.5, 1.0, 0.02);
        ScoutManager.release(level, center.below(2));
        discard();
    }

    private void burst(ServerLevel level) {
        if (isAsteroid()) {
            crash(level);
            return;
        }
        BlockPos center = blockPosition();
        level.playSound(null, center, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        level.explode(this, getX(), getY() + 0.5, getZ(), isTitan() ? 6.0F : 2.5F, Level.ExplosionInteraction.NONE);
        if (isTitan()) {
            Registry.COLOSSUS.get().spawn(level, center.above(), MobSpawnType.EVENT);
            Component warning = Component.literal("A COLOSSUS has made landfall!").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
            level.players().forEach(p -> p.sendSystemMessage(warning));
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(3, 0, 3))) {
            double d = pos.distSqr(center.below());
            if (d <= 3 && pos.getY() < center.getY() && Infection.canConsume(level, pos)) {
                level.destroyBlock(pos, false);
            } else if (d <= 10) {
                Infection.infect(level, pos.immutable());
            }
        }
        level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1, getZ(), 120, 1.2, 0.8, 1.2, 0.3);
        InvasionData data = InvasionData.get(level);
        if (carriesHeart) {
            Broodheart heart = Registry.BROODHEART.get().spawn(level, center, MobSpawnType.EVENT);
            if (heart != null) {
                data.hearts.add(heart.getUUID());
                Component message = Component.literal("A Broodheart has taken root at " + center.getX() + ", "
                        + center.getY() + ", " + center.getZ()).withStyle(ChatFormatting.RED);
                level.players().forEach(p -> p.sendSystemMessage(message));
            }
        }
        for (int i = 0; i < (carriesHeart ? 2 : 4); i++) {
            Registry.SKITTERLING.get().spawn(level, center.offset(random.nextInt(3) - 1, 1, random.nextInt(3) - 1), MobSpawnType.EVENT);
        }
        if (!carriesHeart && data.wave >= 1) {
            Registry.SPITTER.get().spawn(level, center.above(), MobSpawnType.EVENT);
        }
        if (!carriesHeart && data.wave >= 1) {
            Registry.GLOOMWING.get().spawn(level, center.above(2), MobSpawnType.EVENT);
        }
        if (!carriesHeart) {
            NewBrood.fromPod(level, center, data.wave, level.random);
        }
        if (!carriesHeart && data.wave >= 2) {
            Registry.REAVER.get().spawn(level, center.above(), MobSpawnType.EVENT);
        }
        if (!carriesHeart) com.theswarm.Waves.reinforce(level, center, data);
        data.setDirty();
        discard();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) {
            InvasionData data = InvasionData.get(server);
            if (data.pods.remove(getUUID())) data.setDirty();
        }
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 65536;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        carriesHeart = tag.getBoolean("Heart");
        setTitan(tag.getBoolean("Titan"));
        setAsteroid(tag.getBoolean("Asteroid"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Heart", carriesHeart);
        tag.putBoolean("Titan", isTitan());
        tag.putBoolean("Asteroid", isAsteroid());
    }
}
