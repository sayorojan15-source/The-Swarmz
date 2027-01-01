package com.theswarm.entity;

import com.theswarm.SwarmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Six-legged ground titan with scythe forelimbs, a vertical maw and a bladed tail. */
public class Mawlock extends SwarmMob {
    public static final int IDLE = 0, CLAW_LEFT = 1, CLAW_RIGHT = 2, BITE = 3, TAIL = 4, STOMP = 5;
    private static final int DEATH_TICKS = 100;
    public static final float RENDER_SCALE = 1.3F;
    // x and z of each foot in model pixels: front, middle, rear; left then right
    private static final float[][] FEET = {{29, -56}, {-29, -56}, {45, 7}, {-45, 7}, {31, 45}, {-31, 45}};
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Mawlock.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.theswarm.mawlock"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_20);
    private int actionTicks;
    private int rest = 30;
    private int stompCooldown = 100;
    private boolean leftClaw;
    private float stepDistance;
    private boolean leftStep;
    private final float[] footNow = new float[6];
    private final float[] footBefore = new float[6];

    public Mawlock(EntityType<? extends Mawlock> type, Level level) {
        super(type, level);
        xpReward = 1000;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 18.0)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 2.5)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new StalkGoal(this));
        targetSelector.addGoal(1, new HuntGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, IDLE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) actionTicks = 0;
    }

    public int action() {
        return entityData.get(ACTION);
    }

    public float actionTime(float partialTick) {
        return actionTicks + partialTick;
    }

    private void begin(int action) {
        entityData.set(ACTION, action);
        actionTicks = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        actionTicks++;
        if (level().isClientSide) feelForGround();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        bar.setProgress(getHealth() / getMaxHealth());
        footsteps(level);
        if (horizontalCollision && getTarget() != null && tickCount % 10 == 0) smashWalls(5.0F);
        if (stompCooldown > 0) stompCooldown--;

        LivingEntity target = getTarget();
        if (action() == IDLE) {
            if (--rest <= 0 && target != null) choose(target);
            return;
        }
        getNavigation().stop();
        // track the prey during the wind-up only, so a quick player can dodge the blow
        if (target != null && action() != TAIL && actionTicks < 11) turnToward(target, 8);
        switch (action()) {
            case CLAW_LEFT, CLAW_RIGHT -> {
                if (actionTicks == 16) {
                    hit(level, arc(5.5, 5), 24.0F, 1.6, 0.3);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
                }
                if (actionTicks >= 32) finish();
            }
            case BITE -> {
                if (actionTicks == 13) {
                    hit(level, arc(6, 3), 34.0F, 0.6, 0.2);
                    playSound(SoundEvents.RAVAGER_ATTACK, 4.0F, 0.5F);
                }
                if (actionTicks >= 26) finish();
            }
            case TAIL -> {
                if (actionTicks == 18) {
                    hit(level, arc(-6, 7), 20.0F, 2.6, 0.4);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
                }
                if (actionTicks >= 34) finish();
            }
            case STOMP -> {
                if (actionTicks == 19) stomp(level);
                if (actionTicks >= 34) finish();
            }
            default -> finish();
        }
    }

    /** Client side: finds the height of the ground under each foot, relative to the body. */
    private void feelForGround() {
        float yaw = (180 - yBodyRot) * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        for (int i = 0; i < 6; i++) {
            double x = -FEET[i][0] * RENDER_SCALE / 16;
            double z = FEET[i][1] * RENDER_SCALE / 16;
            float wanted = groundOffset(getX() + x * cos + z * sin, getZ() - x * sin + z * cos);
            footBefore[i] = footNow[i];
            footNow[i] += (wanted - footNow[i]) * 0.3F;
        }
    }

    private float groundOffset(double x, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = Mth.floor(getY() + 2);
        for (int y = top; y >= top - 6; y--) {
            pos.set(Mth.floor(x), y, Mth.floor(z));
            VoxelShape shape = level().getBlockState(pos).getCollisionShape(level(), pos);
            if (!shape.isEmpty()) {
                return (float) Mth.clamp(y + shape.max(Direction.Axis.Y) - getY(), -2.5, 2.0);
            }
        }
        return -2.5F;
    }

    /** How far above (or below) the body's own footing this foot should stand, in blocks. */
    public float footOffset(int foot, float partialTick) {
        return Mth.lerp(partialTick, footBefore[foot], footNow[foot]);
    }

    /** Crushes foliage the titan wades through. */
    private void trample(ServerLevel level) {
        if (!SwarmConfig.BULWARK_BREAKS_BLOCKS.get() || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        AABB box = getBoundingBox().inflate(1.5, 0, 1.5);
        int floor = Mth.floor(box.minY);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), floor, Mth.floor(box.minZ),
                Mth.floor(box.maxX), floor + 4, Mth.floor(box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS)
                    || state.is(BlockTags.SAPLINGS) || state.canBeReplaced()) {
                level.destroyBlock(pos.immutable(), false, this);
            }
        }
    }

    private void choose(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > 11 || Math.abs(target.getY() - getY()) > 8) return;
        float toTarget = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        float off = Math.abs(Mth.wrapDegrees(toTarget - yBodyRot));
        if (off > 110) {
            begin(TAIL);
        } else if (off > 55) {
            return;   // StalkGoal keeps turning until the front faces the prey
        } else if (stompCooldown <= 0 && d < 8) {
            stompCooldown = 180;
            begin(STOMP);
        } else if (d < 7 && random.nextInt(3) == 0) {
            begin(BITE);
        } else {
            leftClaw = !leftClaw;
            begin(leftClaw ? CLAW_LEFT : CLAW_RIGHT);
        }
        playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.45F);
    }

    private void finish() {
        rest = getHealth() < getMaxHealth() / 2 ? 10 : 24;
        begin(IDLE);
    }

    void turnToward(LivingEntity target, float maxDegrees) {
        float wanted = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX()) * 180 / Math.PI) - 90;
        float yaw = Mth.approachDegrees(yBodyRot, wanted, maxDegrees);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** A box centred this far in front of the body (negative is behind). */
    private AABB arc(double forward, double radius) {
        Vec3 center = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(forward)).add(0, 1.5, 0);
        return new AABB(center, center).inflate(radius, 3.5, radius);
    }

    private void hit(ServerLevel level, AABB area, float damage, double push, double lift) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, e -> e != this && canAttack(e))) {
            if (victim.hurt(damageSources().mobAttack(this), damage)) {
                victim.knockback(push, getX() - victim.getX(), getZ() - victim.getZ());
                victim.setDeltaMovement(victim.getDeltaMovement().add(0, lift, 0));
                victim.hurtMarked = true;
            }
        }
    }

    private void stomp(ServerLevel level) {
        hit(level, getBoundingBox().inflate(6, 1, 6), 18.0F, 1.8, 0.7);
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            dust(level, getX() + Math.cos(a) * 5, getZ() + Math.sin(a) * 5, 8);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 12, 3, 0.1, 3, 0);
        playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 3.0F, 0.5F);
    }

    private void dust(ServerLevel level, double x, double z, int count) {
        BlockState ground = level.getBlockState(BlockPos.containing(x, getY() - 0.5, z));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.1, z,
                    count, 0.4, 0.05, 0.4, 0.1);
        }
    }

    /** Thuds and dust each time a set of feet comes down. */
    private void footsteps(ServerLevel level) {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        stepDistance += (float) Math.sqrt(dx * dx + dz * dz);
        if (stepDistance < 1.6F || !onGround()) return;
        stepDistance = 0;
        trample(level);
        leftStep = !leftStep;
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        for (int i = -1; i <= 1; i++) {
            // the two sets of three feet mirror each other
            double side = (leftStep == (i != 0) ? 1 : -1) * 3.5;
            dust(level, getX() + ahead.x * i * 3.5 + ahead.z * side, getZ() + ahead.z * i * 3.5 - ahead.x * side, 10);
        }
        playSound(SoundEvents.RAVAGER_STEP, 2.5F, 0.5F);
    }

    /** Collapses over several seconds instead of the usual topple. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel level) {
            if (deathTime == 56) {
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    dust(level, getX() + Math.cos(a) * 4, getZ() + Math.sin(a) * 4, 14);
                }
                playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 3.0F, 0.4F);
            }
            if (deathTime >= DEATH_TICKS && !isRemoved()) {
                level.broadcastEntityEvent(this, (byte) 60);
                remove(Entity.RemovalReason.KILLED);
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(7, 2, 7);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distanceSqr) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.45F; }
}
