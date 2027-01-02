package com.theswarm.client;

import com.theswarm.TheSwarm;
import com.theswarm.entity.AcidGlob;
import com.theswarm.entity.Anchors;
import com.theswarm.entity.Broodheart;
import com.theswarm.entity.Colossus;
import com.theswarm.entity.Gloomwing;
import com.theswarm.entity.Infiltrator;
import com.theswarm.entity.Mawlock;
import com.theswarm.entity.NewBrood;
import com.theswarm.entity.Spitter;
import com.theswarm.entity.Sunderwyrm;
import com.theswarm.entity.SwarmMob;
import com.theswarm.entity.Veilstalker;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

/** Particles that give every creature some presence. Purely visual, and only for those close enough to see. */
@EventBusSubscriber(modid = TheSwarm.ID, value = Dist.CLIENT)
public final class CreatureEffects {
    private CreatureEffects() {}

    private static final double RANGE = 56;
    private static final DustParticleOptions ICHOR = dust(0.62F, 0.95F, 0.16F, 1.2F);
    private static final DustParticleOptions GORE = dust(0.34F, 0.05F, 0.1F, 1.5F);
    private static final DustParticleOptions MIND = dust(0.72F, 0.28F, 0.9F, 1.1F);
    private static final DustParticleOptions SILK = dust(0.9F, 0.9F, 0.92F, 1.0F);
    private static final DustParticleOptions SHARD = dust(0.84F, 0.78F, 0.63F, 0.9F);
    private static final Map<Entity, Boolean> AIRBORNE = new WeakHashMap<>();

    private static DustParticleOptions dust(float r, float g, float b, float size) {
        return new DustParticleOptions(new Vector3f(r, g, b), size);
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        Level level = entity.level();
        if (!level.isClientSide) return;
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null || viewer.distanceToSqr(entity) > RANGE * RANGE) return;
        if (entity instanceof AcidGlob glob) {
            trail(level, glob);
        } else if (entity instanceof SwarmMob || entity instanceof Broodheart) {
            creature(level, (LivingEntity) entity);
        }
    }

    private static void trail(Level level, AcidGlob glob) {
        boolean web = glob.getItem().is(Items.COBWEB);
        boolean spine = glob.getItem().is(Items.BONE);
        DustParticleOptions colour = web ? SILK : spine ? SHARD : ICHOR;
        Vec3 back = glob.getDeltaMovement().scale(-0.33);
        for (int i = 0; i < 3; i++) {
            level.addParticle(colour, glob.getX() + back.x * i, glob.getY() + 0.1 + back.y * i, glob.getZ() + back.z * i, 0, 0, 0);
        }
        if (!web && !spine && glob.tickCount % 2 == 0) {
            level.addParticle(ParticleTypes.ITEM_SLIME, glob.getX(), glob.getY(), glob.getZ(), 0, 0, 0);
        }
    }

    private static void creature(Level level, LivingEntity mob) {
        // the hidden stay hidden: no particle gives away a cloaked stalker or a burrowing beast
        if (mob instanceof Veilstalker stalker && stalker.isCloaked()) return;
        RandomSource random = mob.getRandom();
        float width = mob.getBbWidth();
        float height = mob.getBbHeight();

        if (mob.deathTime == 1) {
            burst(level, mob, GORE, (int) (22 + width * 22), width, 0.9);
            burst(level, mob, ICHOR, (int) (10 + width * 12), width, 0.9);
            burst(level, mob, ParticleTypes.ITEM_SLIME, (int) (8 + width * 10), width, 0.8);
        } else if (mob.deathTime == 18) {
            burst(level, mob, ParticleTypes.LARGE_SMOKE, (int) (6 + width * 8), width, 0.6);
        }
        if (mob.deathTime > 0) return;

        // struck: a spurt of ichor
        if (mob.hurtTime == 9) {
            burst(level, mob, ICHOR, (int) (6 + width * 5), width * 0.6F, 0.6);
            burst(level, mob, GORE, (int) (4 + width * 4), width * 0.6F, 0.5);
        }

        if (mob instanceof Infiltrator) return;

        // a glimmer off whatever glows on it
        List<Vec3> lights = Anchors.points(mob, "glow");
        if (!lights.isEmpty() && random.nextInt(12) == 0) {
            Vec3 light = lights.get(random.nextInt(lights.size()));
            level.addParticle(ICHOR, light.x, light.y, light.z, 0, 0.02, 0);
        }

        if (mob.tickCount == 2) {
            ground(level, mob, (int) (14 + width * 14), width);
            burst(level, mob, GORE, (int) (6 + width * 8), width, 0.5);
        }

        if (mob.isInvisible()) {
            // something is moving under the ground
            ground(level, mob, 8, width);
            return;
        }

        if (mob instanceof SwarmMob swarm) {
            float swing = swarm.attackProgress(0);
            if (swing > 0.46F && swing < 0.54F) slash(level, mob);
        }

        boolean flying = mob instanceof Gloomwing || mob instanceof NewBrood.Floater;
        boolean titan = mob instanceof Colossus || mob instanceof Mawlock || mob instanceof Sunderwyrm;
        double speed = mob.position().distanceToSqr(mob.xOld, mob.yOld, mob.zOld);

        // footfalls under the feet themselves; anything charging leaves a trail behind
        if (!flying && mob.onGround()) {
            List<Vec3> feet = Anchors.points(mob, "feet");
            int beat = titan ? 6 : width >= 1.5F ? 8 : 5;
            if (speed > 0.001 && mob.tickCount % beat == 0) {
                if (feet.isEmpty()) {
                    // no feet: a furrow where the tail drags
                    chips(level, mob, Anchors.first(mob, "tail"), 3, 0.25F);
                } else {
                    Vec3 foot = feet.get(mob.tickCount / beat % feet.size());
                    chips(level, mob, foot, titan ? 24 : width >= 1.5F ? 8 : 2, titan ? 0.9F : 0.25F);
                }
            }
            if (speed > 0.16) {
                Vec3 heel = Anchors.first(mob, "tail");
                chips(level, mob, new Vec3(heel.x, mob.getY(), heel.z), 6, width * 0.4F);
                level.addParticle(ParticleTypes.CLOUD, heel.x, mob.getY() + 0.2, heel.z, 0, 0.02, 0);
            }
        }
        // a thud where a leap lands
        if (!flying) {
            Boolean was = AIRBORNE.put(mob, !mob.onGround());
            if (was != null && was && mob.onGround()) ground(level, mob, (int) (10 + width * 10), width * 1.3F);
        }

        // slaver from the jaws
        if (random.nextInt(14) == 0) {
            Vec3 jaws = Anchors.first(mob, "mouth");
            level.addParticle(ICHOR, jaws.x, jaws.y - 0.05, jaws.z, 0, -0.05, 0);
        }

        if (mob instanceof NewBrood.Overmind) {
            Vec3 brain = Anchors.first(mob, "core");
            for (int i = 0; i < 2; i++) {
                double angle = mob.tickCount * 0.18 + i * Math.PI;
                level.addParticle(MIND, brain.x + Math.cos(angle) * 0.9, brain.y + Math.sin(angle * 0.7) * 0.4,
                        brain.z + Math.sin(angle) * 0.9, 0, 0, 0);
            }
            if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.WITCH, brain.x, brain.y + 0.5, brain.z, 0, 0, 0);
        } else if (mob instanceof NewBrood.SporeDrifter) {
            if (random.nextInt(2) == 0) drift(level, mob, ParticleTypes.SPORE_BLOSSOM_AIR);
            if (random.nextInt(6) == 0) drift(level, mob, ICHOR);
        } else if (mob instanceof NewBrood.Bloater bloater) {
            // bubbles faster the closer it is to bursting
            int bubbles = (int) (bloater.swell() * 5);
            for (int i = 0; i < bubbles; i++) drift(level, mob, i % 2 == 0 ? ICHOR : ParticleTypes.ITEM_SLIME);
        } else if (mob instanceof NewBrood.Broodtender) {
            double angle = mob.tickCount * 0.12;
            level.addParticle(ICHOR, mob.getX() + Math.cos(angle) * 1.2, mob.getY() + 0.3, mob.getZ() + Math.sin(angle) * 1.2, 0, 0.05, 0);
        } else if (mob instanceof NewBrood.Broodmother) {
            if (random.nextInt(3) == 0) drift(level, mob, ParticleTypes.ITEM_SLIME);
        } else if (mob instanceof Spitter && !(mob instanceof NewBrood.Snarer) && !(mob instanceof NewBrood.Spinecaster)) {
            if (random.nextInt(4) == 0) {
                Vec3 jaws = Anchors.first(mob, "mouth");
                level.addParticle(ParticleTypes.ITEM_SLIME, jaws.x, jaws.y, jaws.z, 0, 0, 0);
            }
        } else if (mob instanceof Broodheart) {
            // a ring of spores on every beat
            if (mob.tickCount % 30 == 0) {
                for (int i = 0; i < 24; i++) {
                    double angle = i * Math.PI / 12;
                    level.addParticle(GORE, mob.getX() + Math.cos(angle) * 1.8, mob.getY() + 0.3, mob.getZ() + Math.sin(angle) * 1.8, 0, 0, 0);
                }
            }
            if (random.nextInt(3) == 0) drift(level, mob, ParticleTypes.SPORE_BLOSSOM_AIR);
        } else if (flying && speed > 0.04) {
            // streaks off the wingtips during a dive
            for (Vec3 tip : Anchors.points(mob, "wing")) level.addParticle(GORE, tip.x, tip.y, tip.z, 0, 0, 0);
        }
    }

    /** Raking arcs where each claw comes through, or a snapping bite for those without any. */
    private static void slash(Level level, LivingEntity mob) {
        List<Vec3> claws = Anchors.points(mob, "claw");
        double reach = 0.25 + mob.getBbWidth() * 0.25;
        double heading = Math.toRadians(mob.yBodyRot + 90);
        boolean bite = claws.isEmpty();
        for (Vec3 claw : bite ? List.of(Anchors.first(mob, "mouth")) : claws) {
            for (int rake = -1; rake <= 1; rake++) {
                for (int i = 0; i <= 5; i++) {
                    double sweep = (i / 5.0 - 0.5) * 1.6;
                    double forward = Math.cos(sweep) * reach;
                    double across = Math.sin(sweep) * reach;
                    level.addParticle(rake == 0 ? SHARD : GORE,
                            claw.x + Math.cos(heading) * forward - Math.sin(heading) * across,
                            claw.y + rake * 0.12 - sweep * 0.25,
                            claw.z + Math.sin(heading) * forward + Math.cos(heading) * across, 0, 0, 0);
                }
            }
        }
        if (mob.getBbWidth() >= 1.5F) {
            Vec3 front = Anchors.first(mob, "mouth");
            level.addParticle(ParticleTypes.SWEEP_ATTACK, front.x, front.y, front.z, 0, 0, 0);
        }
    }

    private static void chips(Level level, Entity mob, Vec3 at, int count, float spread) {
        BlockState state = level.getBlockState(BlockPos.containing(at.x, mob.getY() - 0.2, at.z));
        if (state.isAir()) return;
        BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < count; i++) {
            level.addParticle(chips, at.x + (level.random.nextDouble() - 0.5) * spread * 2, mob.getY() + 0.1,
                    at.z + (level.random.nextDouble() - 0.5) * spread * 2, 0, 0.12, 0);
        }
    }

    private static void burst(Level level, Entity mob, ParticleOptions particle, int count, float spread, double force) {
        RandomSource random = level.random;
        for (int i = 0; i < Math.min(count, 120); i++) {
            level.addParticle(particle, mob.getX() + (random.nextDouble() - 0.5) * spread * 1.4,
                    mob.getY() + random.nextDouble() * mob.getBbHeight(),
                    mob.getZ() + (random.nextDouble() - 0.5) * spread * 1.4,
                    (random.nextDouble() - 0.5) * force * 0.5, random.nextDouble() * force * 0.4,
                    (random.nextDouble() - 0.5) * force * 0.5);
        }
    }

    private static void drift(Level level, Entity mob, ParticleOptions particle) {
        RandomSource random = level.random;
        level.addParticle(particle, mob.getX() + (random.nextDouble() - 0.5) * mob.getBbWidth() * 1.3,
                mob.getY() + random.nextDouble() * mob.getBbHeight(),
                mob.getZ() + (random.nextDouble() - 0.5) * mob.getBbWidth() * 1.3, 0, -0.02, 0);
    }

    /** Chips of whatever the creature is standing on. */
    private static void ground(Level level, Entity mob, int count, float spread) {
        BlockState state = level.getBlockState(BlockPos.containing(mob.getX(), mob.getY() - 0.2, mob.getZ()));
        if (state.isAir()) return;
        BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, state);
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            level.addParticle(chips, mob.getX() + (random.nextDouble() - 0.5) * spread * 1.8, mob.getY() + 0.1,
                    mob.getZ() + (random.nextDouble() - 0.5) * spread * 1.8, 0, 0.15, 0);
        }
    }
}
