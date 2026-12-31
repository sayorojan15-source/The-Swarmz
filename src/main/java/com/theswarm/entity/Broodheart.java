package com.theswarm.entity;

import com.theswarm.Infection;
import com.theswarm.InvasionData;
import com.theswarm.Registry;
import com.theswarm.SwarmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** The stationary nest: spreads flesh, hatches creatures, converts animals. */
public class Broodheart extends Monster {
    private static final int MAX_BROOD = 12;
    private int age;

    public Broodheart(EntityType<? extends Broodheart> type, Level level) {
        super(type, level);
        xpReward = 50;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 150.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        age++;
        if (tickCount % 30 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 1.5F, 0.8F);
        if (age % 10 == 0) spread(server);
        if (age % 200 == 0) hatch(server);
        if (age % 100 == 0) convertAnimal(server);
    }

    private void spread(ServerLevel level) {
        int radius = Math.min(32, 4 + age / 400);
        for (int i = 0; i < 4; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = Math.sqrt(random.nextDouble()) * radius;
            int x = (int) Math.floor(getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(getZ() + Math.sin(angle) * dist);
            if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) continue;
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (Math.abs(top.getY() - getBlockY()) > 16) continue;
            Infection.infect(level, top);
            BlockPos above = top.above();
            if (level.getBlockState(above).canBeReplaced() && level.getFluidState(above).isEmpty()
                    && !level.getBlockState(above).isAir()) {
                level.destroyBlock(above, false);
            }
        }
    }

    private boolean roomForMore(ServerLevel level) {
        return level.getEntitiesOfClass(SwarmMob.class, getBoundingBox().inflate(40)).size() < MAX_BROOD;
    }

    private static boolean underCap(ServerLevel level) {
        return level.getEntities(EntityTypeTest.forClass(SwarmMob.class), Entity::isAlive).size() < SwarmConfig.MAX_CREATURES.get();
    }

    private void hatch(ServerLevel level) {
        if (!roomForMore(level) || !underCap(level)) return;
        // the nest matures: Spitters after 3 minutes, Reavers after 5, one Bulwark after 10
        if (age > 12000 && level.getEntitiesOfClass(Bulwark.class, getBoundingBox().inflate(40)).isEmpty()) {
            Registry.BULWARK.get().spawn(level, blockPosition().offset(3, 1, 0), MobSpawnType.MOB_SUMMONED);
        } else if (age > 6000 && random.nextInt(4) == 0) {
            Registry.REAVER.get().spawn(level, blockPosition().above(), MobSpawnType.MOB_SUMMONED);
        } else if (age > 2400 && random.nextInt(4) == 0) {
            Registry.GLOOMWING.get().spawn(level, blockPosition().above(2), MobSpawnType.MOB_SUMMONED);
        } else if (age > 3600 && random.nextInt(3) == 0) {
            Registry.SPITTER.get().spawn(level, blockPosition().above(), MobSpawnType.MOB_SUMMONED);
        } else {
            for (int i = 0; i < 2; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(5) - 2, 1, random.nextInt(5) - 2);
                Registry.SKITTERLING.get().spawn(level, pos, MobSpawnType.MOB_SUMMONED);
            }
        }
        level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1, getZ(), 30, 1.0, 0.6, 1.0, 0.1);
    }

    private void convertAnimal(ServerLevel level) {
        if (!roomForMore(level)) return;
        for (Animal animal : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(12))) {
            boolean pet = animal instanceof TamableAnimal tamable && tamable.isTame();
            if (pet || animal.hasCustomName() || animal.isLeashed() || animal.isVehicle()) continue;
            level.sendParticles(ParticleTypes.ITEM_SLIME, animal.getX(), animal.getY() + 0.5, animal.getZ(), 40, 0.4, 0.4, 0.4, 0.15);
            Registry.SKITTERLING.get().spawn(level, animal.blockPosition(), MobSpawnType.CONVERSION);
            animal.discard();
            return;
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) {
            InvasionData data = InvasionData.get(server);
            if (data.hearts.remove(getUUID())) data.setDirty();
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BroodAge", age);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = tag.getInt("BroodAge");
    }

    @Override public boolean isPushable() { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
}
