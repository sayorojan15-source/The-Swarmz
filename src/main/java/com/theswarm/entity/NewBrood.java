package com.theswarm.entity;

import com.theswarm.Registry;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ten further strains of the swarm, each with one trick of its own. */
public final class NewBrood {
    private NewBrood() {}

    /** Walks on splayed insect legs. */
    public interface Insect {}

    /** Slow and massive. */
    public interface Heavy {}

    /** Adds the newer strains to a landing pod, unlocking more of them as the waves climb. */
    public static void fromPod(ServerLevel level, BlockPos at, int wave, RandomSource random) {
        List<EntityType<? extends SwarmMob>> pool = new ArrayList<>();
        pool.add(Registry.RIPPER.get());
        if (wave >= 1) {
            pool.add(Registry.LEAPER.get());
            pool.add(Registry.SPORE_DRIFTER.get());
            pool.add(Registry.CORRODER.get());
            pool.add(Registry.NEEDLEWING.get());
        }
        if (wave >= 2) {
            pool.add(Registry.BLOATER.get());
            pool.add(Registry.SNARER.get());
            pool.add(Registry.BROODTENDER.get());
            pool.add(Registry.RAZORWING.get());
            pool.add(Registry.SHIELDBACK.get());
            pool.add(Registry.LASHER.get());
        }
        if (wave >= 3) {
            pool.add(Registry.GOREHORN.get());
            pool.add(Registry.TUNNELMAW.get());
            pool.add(Registry.SPINECASTER.get());
            pool.add(Registry.HOWLER.get());
            pool.add(Registry.HARROWER.get());
        }
        if (wave >= 4) {
            pool.add(Registry.OVERMIND.get());
            pool.add(Registry.BROODMOTHER.get());
        }
        int picks = wave >= 3 ? 2 : 1;
        for (int i = 0; i < picks; i++) {
            EntityType<? extends SwarmMob> type = pool.get(random.nextInt(pool.size()));
            // rippers never come alone
            int count = type == Registry.RIPPER.get() ? 4 : 1;
            for (int n = 0; n < count; n++) type.spawn(level, at.above(), MobSpawnType.EVENT);
        }
    }

    private static AttributeSupplier.Builder stats(double health, double speed, double damage, double armor) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.FOLLOW_RANGE, 44.0);
    }

    private static void puff(Entity at, ParticleOptions particle, int count, double spread) {
        if (at.level() instanceof ServerLevel server) {
            server.sendParticles(particle, at.getX(), at.getY() + at.getBbHeight() * 0.5, at.getZ(), count,
                    spread, spread * 0.5, spread, 0.05);
        }
    }

    /** A small, fast devourer that heals as it feeds. */
    public static class Ripper extends SwarmMob {
        public Ripper(EntityType<? extends Ripper> type, Level level) {
            super(type, level);
            xpReward = 3;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(8, 0.34, 2, 0);
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            boolean hit = super.doHurtTarget(target);
            if (hit) heal(2);
            return hit;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    }

    /** Bounds onto its prey from range. */
    public static class Leaper extends SwarmMob {
        public Leaper(EntityType<? extends Leaper> type, Level level) {
            super(type, level);
            xpReward = 12;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(28, 0.3, 7, 3).add(Attributes.STEP_HEIGHT, 1.1);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(2, new PounceGoal(this));
        }

        @Override
        public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
            return false;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
        @Override public float getVoicePitch() { return 1.3F; }
    }

    /** Lowers its horns and charges, throwing whatever it hits and breaking weak walls. */
    public static class Gorehorn extends SwarmMob implements Heavy {
        public Gorehorn(EntityType<? extends Gorehorn> type, Level level) {
            super(type, level);
            xpReward = 35;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(90, 0.25, 11, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1.1);
        }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            goalSelector.addGoal(1, new ChargeGoal(this));
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.HOGLIN_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.HOGLIN_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.HOGLIN_DEATH; }
        @Override public float getVoicePitch() { return 0.6F; }
    }

    private static class ChargeGoal extends Goal {
        private static final int WIND_UP = 18;
        private static final int RUN = 22;
        private final Gorehorn mob;
        private long readyAt;
        private int time;
        private Vec3 heading = Vec3.ZERO;

        ChargeGoal(Gorehorn mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            if (target == null || !mob.onGround() || mob.level().getGameTime() < readyAt) return false;
            double d = mob.distanceToSqr(target);
            return d > 25 && d < 256 && mob.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return time < WIND_UP + RUN;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            mob.getNavigation().stop();
            mob.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.7F);
        }

        @Override
        public void stop() {
            readyAt = mob.level().getGameTime() + 120;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            time++;
            if (time <= WIND_UP) {
                // paws the ground while it takes aim; the direction is fixed once it sets off
                puff(mob, ParticleTypes.CLOUD, 2, 0.6);
                if (target != null) {
                    mob.getLookControl().setLookAt(target, 30, 30);
                    Vec3 to = target.position().subtract(mob.position());
                    heading = new Vec3(to.x, 0, to.z).normalize();
                    float yaw = (float) (Math.atan2(heading.z, heading.x) * 180 / Math.PI) - 90;
                    mob.setYRot(yaw);
                    mob.yBodyRot = yaw;
                }
                return;
            }
            mob.setDeltaMovement(heading.x * 0.75, mob.getDeltaMovement().y, heading.z * 0.75);
            if (target != null && mob.getBoundingBox().inflate(0.5).intersects(target.getBoundingBox())) {
                if (mob.doHurtTarget(target)) {
                    target.push(heading.x * 1.6, 0.7, heading.z * 1.6);
                    target.hurtMarked = true;
                }
                time = WIND_UP + RUN;
            } else if (mob.horizontalCollision) {
                mob.smashWalls(2.5F);
            }
        }
    }

    /** A walking sac of caustic fluid. It swells beside its prey and bursts, and bursts if killed. */
    public static class Bloater extends SwarmMob implements Insect {
        private static final EntityDataAccessor<Integer> FUSE =
                SynchedEntityData.defineId(Bloater.class, EntityDataSerializers.INT);
        private static final int FUSE_TICKS = 30;
        private boolean burst;

        public Bloater(EntityType<? extends Bloater> type, Level level) {
            super(type, level);
            xpReward = 10;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(24, 0.24, 2, 0);
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
            super.defineSynchedData(builder);
            builder.define(FUSE, 0);
        }

        /** 0 at rest, 1 about to burst. */
        public float swell() {
            return entityData.get(FUSE) / (float) FUSE_TICKS;
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide || !isAlive()) return;
            int fuse = entityData.get(FUSE);
            LivingEntity target = getTarget();
            if (target != null && distanceToSqr(target) < 9) {
                if (fuse == 0) playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.6F);
                fuse++;
            } else if (fuse > 0) {
                fuse--;
            }
            entityData.set(FUSE, fuse);
            if (fuse >= FUSE_TICKS) {
                burst();
                discard();
            }
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            if (!level().isClientSide) burst();
        }

        private void burst() {
            if (burst) return;
            burst = true;
            // hurts creatures only; blocks are left standing
            level().explode(this, getX(), getY() + 0.5, getZ(), 2.4F, Level.ExplosionInteraction.NONE);
            AreaEffectCloud cloud = new AreaEffectCloud(level(), getX(), getY(), getZ());
            cloud.setRadius(3.0F);
            cloud.setDuration(100);
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
            level().addFreshEntity(cloud);
            puff(this, ParticleTypes.ITEM_SLIME, 80, 1.2);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
        @Override public float getVoicePitch() { return 0.7F; }
    }

    /** Burrows and comes up right beside its prey. */
    public static class Tunnelmaw extends SwarmMob {
        private static final int DIG_TICKS = 30;
        private int digging;
        private int cooldown = 60;

        public Tunnelmaw(EntityType<? extends Tunnelmaw> type, Level level) {
            super(type, level);
            xpReward = 20;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(45, 0.26, 8, 6);
        }

        @Override
        public boolean isInvulnerableTo(DamageSource source) {
            return digging > 0 && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                    || super.isInvulnerableTo(source);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide || !isAlive()) return;
            LivingEntity target = getTarget();
            if (digging > 0) {
                getNavigation().stop();
                BlockState ground = level().getBlockState(blockPosition().below());
                if (!ground.isAir() && digging % 3 == 0) {
                    puff(this, new BlockParticleOption(ParticleTypes.BLOCK, ground), 25, 0.8);
                }
                if (--digging == 0) surface(target);
            } else if (cooldown > 0) {
                cooldown--;
            } else if (target != null && onGround() && distanceToSqr(target) > 64) {
                digging = DIG_TICKS;
                setInvisible(true);
                playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.5F);
            }
        }

        private void surface(LivingEntity target) {
            if (target != null) {
                for (int i = 0; i < 12; i++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    if (randomTeleport(target.getX() + Math.cos(angle) * 2.5, target.getY() + 1,
                            target.getZ() + Math.sin(angle) * 2.5, false)) break;
                }
            }
            setInvisible(false);
            cooldown = 160;
            playSound(SoundEvents.WARDEN_EMERGE, 0.8F, 1.6F);
            puff(this, ParticleTypes.CLOUD, 20, 0.8);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
        @Override public float getVoicePitch() { return 1.2F; }
    }

    /** Anything that hangs in the air. */
    public abstract static class Floater extends SwarmMob {
        protected Floater(EntityType<? extends Floater> type, Level level) {
            super(type, level);
            moveControl = new FlyingMoveControl(this, 20, true);
        }

        @Override
        protected PathNavigation createNavigation(Level level) {
            FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
            navigation.setCanOpenDoors(false);
            navigation.setCanFloat(true);
            return navigation;
        }

        @Override
        protected void addStrollGoal() {
            goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        }

        @Override
        public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
            return false;
        }

        @Override
        protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}
    }

    /** Circles its prey at a set distance and height. */
    private static class HoverGoal extends Goal {
        private final SwarmMob mob;
        private final double range, height, speed;

        HoverGoal(SwarmMob mob, double range, double height, double speed) {
            this.mob = mob;
            this.range = range;
            this.height = height;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30, 30);
            double angle = mob.tickCount * 0.02 + mob.getId();
            mob.getMoveControl().setWantedPosition(target.getX() + Math.cos(angle) * range, target.getY() + height,
                    target.getZ() + Math.sin(angle) * range, speed);
        }
    }

    /** The mind of the brood: strengthens the creatures around it and lashes prey from above. */
    public static class Overmind extends Floater {
        public Overmind(EntityType<? extends Overmind> type, Level level) {
            super(type, level);
            xpReward = 60;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(60, 0.22, 4, 4).add(Attributes.FLYING_SPEED, 0.4);
        }

        @Override
        protected void addAttackGoal() {
            goalSelector.addGoal(3, new HoverGoal(this, 10, 4, 1.0));
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel server) || !isAlive()) return;
            if (tickCount % 60 == 0) {
                for (SwarmMob kin : server.getEntitiesOfClass(SwarmMob.class, getBoundingBox().inflate(16),
                        e -> e != this && e.isAlive())) {
                    kin.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0));
                    kin.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0));
                }
                puff(this, ParticleTypes.WITCH, 40, 2.0);
            }
            LivingEntity target = getTarget();
            if (target != null && tickCount % 50 == 25 && distanceToSqr(target) < 400 && getSensing().hasLineOfSight(target)) {
                Vec3 from = Anchors.first(this, "mouth");
                Vec3 line = target.getEyePosition().subtract(from);
                for (int i = 1; i <= 20; i++) {
                    Vec3 p = from.add(line.scale(i / 20.0));
                    server.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
                }
                target.hurt(damageSources().indirectMagic(this, this), 5.0F);
                playSound(SoundEvents.EVOKER_CAST_SPELL, 1.5F, 0.6F);
                animateAttack();
            }
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WARDEN_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
        @Override public float getVoicePitch() { return 1.5F; }
    }

    /** A drifting mine. It bumps into its prey and goes off. */
    public static class SporeDrifter extends Floater {
        private boolean burst;

        public SporeDrifter(EntityType<? extends SporeDrifter> type, Level level) {
            super(type, level);
            xpReward = 6;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(6, 0.15, 0, 0).add(Attributes.FLYING_SPEED, 0.25);
        }

        @Override
        protected void addAttackGoal() {
            goalSelector.addGoal(3, new HoverGoal(this, 0, 0.6, 1.0));
        }

        @Override
        public void aiStep() {
            super.aiStep();
            LivingEntity target = getTarget();
            if (!level().isClientSide && isAlive() && target != null
                    && getBoundingBox().inflate(0.4).intersects(target.getBoundingBox())) {
                burst();
                discard();
            }
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            if (!level().isClientSide) burst();
        }

        private void burst() {
            if (burst) return;
            burst = true;
            level().explode(this, getX(), getY() + 0.5, getZ(), 1.8F, Level.ExplosionInteraction.NONE);
            puff(this, ParticleTypes.SPORE_BLOSSOM_AIR, 120, 1.5);
        }

        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    }

    /** Tends the swarm, closing the wounds of everything nearby. */
    public static class Broodtender extends SwarmMob implements Insect {
        public Broodtender(EntityType<? extends Broodtender> type, Level level) {
            super(type, level);
            xpReward = 20;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(36, 0.26, 3, 2);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel server) || !isAlive() || tickCount % 40 != 0) return;
            for (LivingEntity kin : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10),
                    e -> e != this && (e instanceof SwarmMob || e instanceof Broodheart) && e.isAlive()
                            && e.getHealth() < e.getMaxHealth())) {
                kin.heal(4);
                puff(kin, ParticleTypes.HAPPY_VILLAGER, 10, 0.6);
            }
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
        @Override public float getVoicePitch() { return 1.6F; }
    }

    /** Spits webbing that roots its prey for the others. */
    public static class Snarer extends Spitter {
        public Snarer(EntityType<? extends Snarer> type, Level level) {
            super(type, level);
            xpReward = 12;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(20, 0.28, 2, 1);
        }

        @Override
        void spitAt(Vec3 aim) {
            AcidGlob web = new AcidGlob(level(), this);
            web.setItem(new ItemStack(Items.COBWEB));
            web.setPos(Anchors.muzzle(this, Anchors.first(this, "mouth")));
            double dx = aim.x - web.getX();
            double dz = aim.z - web.getZ();
            web.shoot(dx, aim.y - web.getY() + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 1.2F, 3.0F);
            level().addFreshEntity(web);
            playSound(SoundEvents.LLAMA_SPIT, 1.0F, 1.4F);
            animateAttack();
        }
    }

    /** Long-limbed artillery that fires its spines in volleys of three. */
    public static class Spinecaster extends Spitter {
        public Spinecaster(EntityType<? extends Spinecaster> type, Level level) {
            super(type, level);
            xpReward = 25;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(50, 0.2, 3, 8);
        }

        @Override
        void spitAt(Vec3 aim) {
            for (int i = -1; i <= 1; i++) {
                AcidGlob glob = new AcidGlob(level(), this);
                glob.setItem(new ItemStack(Items.BONE));
                java.util.List<Vec3> guns = Anchors.points(this, "gun");
                if (!guns.isEmpty()) glob.setPos(Anchors.muzzle(this, guns.get(Math.floorMod(i, guns.size()))));
                double dx = aim.x - glob.getX();
                double dz = aim.z - glob.getZ();
                double flat = Math.sqrt(dx * dx + dz * dz);
                // the outer two land to either side, so sidestepping is not enough
                glob.shoot(dx - dz * i * 0.14, aim.y - glob.getY() + flat * 0.12, dz + dx * i * 0.14, 1.25F, 1.0F);
                level().addFreshEntity(glob);
            }
            playSound(SoundEvents.CROSSBOW_SHOOT, 1.5F, 0.5F);
            animateAttack();
        }
    }

    /** A bloated egg-layer. Rippers hatch from her as she walks, and more spill out when she dies. */
    public static class Broodmother extends SwarmMob implements Insect {
        private static final int BROOD_LIMIT = 8;

        public Broodmother(EntityType<? extends Broodmother> type, Level level) {
            super(type, level);
            xpReward = 60;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(110, 0.18, 8, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1.1);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel server) || !isAlive() || getTarget() == null || tickCount % 200 != 0) return;
            if (server.getEntitiesOfClass(Ripper.class, getBoundingBox().inflate(16)).size() < BROOD_LIMIT) {
                hatch(server, 2);
            }
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            if (level() instanceof ServerLevel server) hatch(server, 5);
        }

        private void hatch(ServerLevel server, int count) {
            for (int i = 0; i < count; i++) Registry.RIPPER.get().spawn(server, blockPosition().above(), MobSpawnType.MOB_SUMMONED);
            playSound(SoundEvents.TURTLE_EGG_HATCH, 2.0F, 0.6F);
            puff(this, ParticleTypes.ITEM_SLIME, 40, 1.2);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.HOGLIN_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
        @Override public float getVoicePitch() { return 0.5F; }
    }

    /** A fast flying blade whose cuts keep bleeding. */
    public static class Razorwing extends Floater {
        public Razorwing(EntityType<? extends Razorwing> type, Level level) {
            super(type, level);
            xpReward = 14;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(18, 0.34, 5, 0).add(Attributes.FLYING_SPEED, 0.9);
        }

        @Override
        protected void addAttackGoal() {
            goalSelector.addGoal(3, new DiveGoal(this));
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            boolean hit = super.doHurtTarget(target);
            if (hit && target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
            return hit;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PHANTOM_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }
        @Override public float getVoicePitch() { return 1.8F; }
    }

    /** A living bunker. Arrows and other projectiles barely scratch it. */
    public static class Shieldback extends SwarmMob implements Insect {
        public Shieldback(EntityType<? extends Shieldback> type, Level level) {
            super(type, level);
            xpReward = 25;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(60, 0.2, 7, 14).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
                playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.7F);
                amount *= 0.2F;
            }
            return super.hurt(source, amount);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.TURTLE_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
        @Override public float getVoicePitch() { return 0.8F; }
    }

    /** Screams the swarm into a frenzy and leaves its prey reeling in the dark. */
    public static class Howler extends SwarmMob implements Insect {
        public Howler(EntityType<? extends Howler> type, Level level) {
            super(type, level);
            xpReward = 20;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(40, 0.28, 5, 3);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel server) || !isAlive() || tickCount % 160 != 80) return;
            LivingEntity target = getTarget();
            if (target == null || distanceToSqr(target) > 24 * 24) return;
            playSound(SoundEvents.WARDEN_ROAR, 2.0F, 1.5F);
            animateAttack();
            // the scream spreads out from the jaws as widening rings
            Vec3 mouth = Anchors.first(this, "mouth");
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
            for (int i = 0; i < 18; i++) {
                Vec3 way = ahead.yRot((random.nextFloat() - 0.5F) * 1.4F);
                // a count of zero sends the offsets as a velocity
                server.sendParticles(com.theswarm.Particles.SCREAM.get(), mouth.x, mouth.y, mouth.z, 0,
                        way.x, (random.nextDouble() - 0.5) * 0.25, way.z, 0.3 + random.nextDouble() * 0.35);
            }
            for (SwarmMob kin : server.getEntitiesOfClass(SwarmMob.class, getBoundingBox().inflate(16), LivingEntity::isAlive)) {
                kin.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
            }
            for (net.minecraft.world.entity.player.Player player : server.getEntitiesOfClass(
                    net.minecraft.world.entity.player.Player.class, getBoundingBox().inflate(12))) {
                if (player.isCreative() || player.isSpectator()) continue;
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.GOAT_SCREAMING_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.GOAT_SCREAMING_DEATH; }
        @Override public float getVoicePitch() { return 0.6F; }
    }

    /** Whips out its tongue and drags distant prey into reach. */
    public static class Lasher extends SwarmMob implements Insect {
        private int cooldown = 40;

        public Lasher(EntityType<? extends Lasher> type, Level level) {
            super(type, level);
            xpReward = 20;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(45, 0.23, 7, 5);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel server) || !isAlive() || --cooldown > 0) return;
            LivingEntity target = getTarget();
            if (target == null || distanceToSqr(target) < 16 || distanceToSqr(target) > 14 * 14
                    || !getSensing().hasLineOfSight(target)) return;
            cooldown = 100;
            getLookControl().setLookAt(target, 60, 60);
            Vec3 mouth = Anchors.first(this, "mouth");
            Vec3 line = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(mouth);
            for (int i = 0; i <= 24; i++) {
                Vec3 p = mouth.add(line.scale(i / 24.0));
                server.sendParticles(new net.minecraft.core.particles.DustParticleOptions(
                        new org.joml.Vector3f(0.62F, 0.22F, 0.3F), 1.6F), p.x, p.y, p.z, 2, 0.02, 0.02, 0.02, 0);
            }
            if (target.hurt(damageSources().mobAttack(this), 3.0F)) {
                Vec3 pull = position().subtract(target.position()).normalize();
                target.setDeltaMovement(pull.x * 1.1, 0.42, pull.z * 1.1);
                target.hurtMarked = true;
            }
            playSound(SoundEvents.FROG_TONGUE, 2.0F, 0.6F);
            animateAttack();
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.FROG_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.FROG_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.FROG_DEATH; }
        @Override public float getVoicePitch() { return 0.4F; }
    }

    /** Blistered with acid, it leaves pools behind it as it hunts. */
    public static class Corroder extends SwarmMob implements Insect {
        public Corroder(EntityType<? extends Corroder> type, Level level) {
            super(type, level);
            xpReward = 18;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(55, 0.19, 6, 6);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!level().isClientSide && isAlive() && getTarget() != null && onGround() && tickCount % 60 == 0) {
                pool(1.4F, 100);
            }
        }

        @Override
        public void die(DamageSource source) {
            super.die(source);
            if (!level().isClientSide) pool(3.0F, 160);
        }

        private void pool(float radius, int ticks) {
            AreaEffectCloud acid = new AreaEffectCloud(level(), getX(), getY(), getZ());
            acid.setRadius(radius);
            acid.setDuration(ticks);
            acid.setWaitTime(10);
            acid.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
            level().addFreshEntity(acid);
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
        @Override public float getVoicePitch() { return 0.7F; }
    }

    /** A broad-winged bomber that stays high and rains spore sacs on whatever is below. */
    public static class Harrower extends Floater {
        public Harrower(EntityType<? extends Harrower> type, Level level) {
            super(type, level);
            xpReward = 35;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(50, 0.24, 5, 4).add(Attributes.FLYING_SPEED, 0.55);
        }

        @Override
        protected void addAttackGoal() {
            goalSelector.addGoal(3, new BombingRunGoal(this));
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PHANTOM_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }
        @Override public float getVoicePitch() { return 0.5F; }
    }

    /** Flies straight over the prey, lets a bomb go, carries on and comes round again. */
    private static class BombingRunGoal extends Goal {
        private final Harrower mob;
        private double heading;
        private int reload;

        BombingRunGoal(Harrower mob) {
            this.mob = mob;
            this.heading = mob.getRandom().nextDouble() * Math.PI * 2;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            double dx = target.getX() - mob.getX();
            double dz = target.getZ() - mob.getZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            // once well past, turn back towards them from a fresh angle
            if (flat > 14) heading = Math.atan2(dz, dx) + (mob.getRandom().nextDouble() - 0.5) * 0.6;
            mob.getMoveControl().setWantedPosition(mob.getX() + Math.cos(heading) * 8, target.getY() + 9,
                    mob.getZ() + Math.sin(heading) * 8, 1.2);
            if (reload > 0) reload--;
            if (reload == 0 && flat < 3.5 && mob.getY() > target.getY() + 4) {
                reload = 50;
                AcidGlob bomb = new AcidGlob(mob.level(), mob);
                bomb.setItem(new ItemStack(Items.FERMENTED_SPIDER_EYE));
                bomb.setPos(mob.getX(), mob.getY() - 0.2, mob.getZ());
                bomb.setDeltaMovement(dx * 0.04, -0.2, dz * 0.04);
                mob.level().addFreshEntity(bomb);
                mob.playSound(SoundEvents.LLAMA_SPIT, 1.5F, 0.5F);
                mob.animateAttack();
            }
        }
    }

    /** A darting wasp that strafes around its prey and stitches it with needles. */
    public static class Needlewing extends Floater {
        private int reload = 30;
        private int burst;

        public Needlewing(EntityType<? extends Needlewing> type, Level level) {
            super(type, level);
            xpReward = 10;
        }

        public static AttributeSupplier.Builder attributes() {
            return stats(12, 0.36, 2, 0).add(Attributes.FLYING_SPEED, 1.0);
        }

        @Override
        protected void addAttackGoal() {
            goalSelector.addGoal(3, new StrafeGoal(this));
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide || !isAlive()) return;
            LivingEntity target = getTarget();
            if (burst == 0) {
                if (--reload <= 0 && target != null && distanceToSqr(target) < 18 * 18 && getSensing().hasLineOfSight(target)) {
                    burst = 3;
                    reload = 55 + random.nextInt(30);
                }
                return;
            }
            if (tickCount % 4 != 0) return;
            burst--;
            if (target == null) return;
            AcidGlob needle = new AcidGlob(level(), this);
            needle.setItem(new ItemStack(Items.ARROW));
            needle.setPos(Anchors.muzzle(this, Anchors.first(this, "mouth")));
            double dx = target.getX() - needle.getX();
            double dz = target.getZ() - needle.getZ();
            needle.shoot(dx, target.getY(0.5) - needle.getY() + Math.sqrt(dx * dx + dz * dz) * 0.07, dz, 1.6F, 5.0F);
            level().addFreshEntity(needle);
            playSound(SoundEvents.CROSSBOW_SHOOT, 0.7F, 1.8F);
            animateAttack();
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.BEE_LOOP_AGGRESSIVE; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BEE_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.BEE_DEATH; }
        @Override public float getVoicePitch() { return 0.7F; }
    }

    /** Never holds still: jinks from side to side of its prey. */
    private static class StrafeGoal extends Goal {
        private final SwarmMob mob;
        private double angle, height = 3;
        private int time;

        StrafeGoal(SwarmMob mob) {
            this.mob = mob;
            this.angle = mob.getRandom().nextDouble() * Math.PI * 2;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 40, 40);
            if (--time <= 0) {
                time = 12 + mob.getRandom().nextInt(16);
                angle += (mob.getRandom().nextBoolean() ? 1 : -1) * (0.6 + mob.getRandom().nextDouble());
                height = 2 + mob.getRandom().nextDouble() * 3;
            }
            mob.getMoveControl().setWantedPosition(target.getX() + Math.cos(angle) * 7, target.getY() + height,
                    target.getZ() + Math.sin(angle) * 7, 1.6);
        }
    }
}
