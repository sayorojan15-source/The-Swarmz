package com.theswarm.entity;

import com.theswarm.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class AcidGlob extends ThrowableItemProjectile {
    public AcidGlob(EntityType<? extends AcidGlob> type, Level level) {
        super(type, level);
    }

    public AcidGlob(Level level, LivingEntity shooter) {
        super(Registry.ACID_GLOB.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !(target instanceof SwarmMob) && !(target instanceof Broodheart) && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (target.hurt(damageSources().thrown(this, getOwner()), 5.0F) && target instanceof LivingEntity living) {
            if (getItem().is(Items.COBWEB)) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            } else if (!getItem().is(Items.BONE)) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY(), getZ(), 20, 0.2, 0.2, 0.2, 0.1);
            discard();
        }
    }
}
