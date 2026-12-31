package com.theswarm.entity;

import com.theswarm.SwarmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Slow siege beast. Smashes through weak walls to reach its target. */
public class Bulwark extends SwarmMob {
    public Bulwark(EntityType<? extends Bulwark> type, Level level) {
        super(type, level);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 140.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isAlive() && tickCount % 15 == 0 && horizontalCollision && getTarget() != null
                && SwarmConfig.BULWARK_BREAKS_BLOCKS.get() && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            smash();
        }
    }

    private void smash() {
        AABB box = getBoundingBox().inflate(0.6, 0.0, 0.6);
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 1.0, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level().getBlockState(pos);
            float hardness = state.getDestroySpeed(level(), pos);
            // containers and machines are spared, as are hard blocks such as iron and obsidian
            if (state.isAir() || state.hasBlockEntity() || hardness < 0 || hardness > 3.0F) continue;
            broke |= level().destroyBlock(pos.immutable(), true, this);
        }
        if (broke) playSound(SoundEvents.RAVAGER_ATTACK, 2.0F, 0.6F);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F + random.nextFloat() * 0.1F; }
}
