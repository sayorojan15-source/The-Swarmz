package com.theswarm.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.Level;

/** What a villager or pillager of the brood becomes when it stops pretending. */
public class GenestealerHybrid extends SwarmMob implements VillagerDataHolder {
    private static final EntityDataAccessor<VillagerData> JOB =
            SynchedEntityData.defineId(GenestealerHybrid.class, EntityDataSerializers.VILLAGER_DATA);

    public GenestealerHybrid(EntityType<? extends GenestealerHybrid> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(JOB, new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
    }

    @Override
    public VillagerData getVillagerData() {
        return entityData.get(JOB);
    }

    @Override
    public void setVillagerData(VillagerData data) {
        entityData.set(JOB, data);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        VillagerData.CODEC.encodeStart(NbtOps.INSTANCE, getVillagerData()).result().ifPresent(data -> tag.put("VillagerData", data));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("VillagerData")) {
            VillagerData.CODEC.parse(NbtOps.INSTANCE, tag.get("VillagerData")).result().ifPresent(this::setVillagerData);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ZOMBIE_VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ZOMBIE_VILLAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ZOMBIE_VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
