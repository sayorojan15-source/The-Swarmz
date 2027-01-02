package com.theswarm.client;

import com.theswarm.Particles;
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
        ParticleOptions colour = web ? SILK : spine ? SHARD : Particles.ICHOR.get();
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
            // comes apart: wet chunks arcing out, a spray of ichor and a splash at the centre
            burst(level, mob, Particles.GORE.get(), (int) (14 + width * 16), width, 1.1);
            burst(level, mob, Particles.ICHOR.get(), (int) (12 + width * 12), width, 1.0);
            burst(level, mob, Particles.SPLASH.get(), (int) (2 + width * 2), width * 0.5F, 0.2);
        } else if (mob.deathTime == 18) {
            burst(level, mob, ParticleTypes.LARGE_SMOKE, (int) (6 + width * 8), width, 0.6);
            burst(level, mob, Particles.SPORE.get(), (int) (6 + width * 6), width, 0.2);
        }
        if (mob.deathTime > 0) return;

        // struck: ichor sprays back from the wound
        if (mob.hurtTime == 9) {
            burst(level, mob, Particles.SPLASH.get(), 1, width * 0.4F, 0.0);
            burst(level, mob, Particles.ICHOR.get(), (int) (5 + width * 5), width * 0.6F, 0.9);
            burst(level, mob, Particles.GORE.get(), (int) (2 + width * 2), width * 0.6F, 0.6);
        }

        if (mob instanceof Infiltrator) return;

        // a glimmer off whatever glows on it
        List<Vec3> lights = Anchors.points(mob, "glow");
        if (!lights.isEmpty() && random.nextInt(12) == 0) {
            Vec3 light = lights.get(random.nextInt(lights.size()));
            level.addParticle(Particles.ICHOR.get(), light.x, light.y, light.z, 0, 0.02, 0);
        }

        if (mob.tickCount == 2) {
            ground(level, mob, (int) (14 + width * 14), width);
            burst(level, mob, Particles.GORE.get(), (int) (6 + width * 8), width, 0.5);
        }

        if (mob.isInvisible()) {
            // something is moving under the ground
            ground(level, mob, 8, width);
            return;
        }

        // eyes that smear red light behind them as they charge
        boolean rushing = mob.position().distanceToSqr(mob.xOld, mob.yOld, mob.zOld) > 0.004;
        if (rushing || (mob.tickCount + mob.getId()) % 7 == 0) {
            List<Vec3> eyes = Anchors.points(mob, "eye");
            for (int i = 0; i < Math.min(2, eyes.size()); i++) {
                Vec3 eye = eyes.get(i);
                level.addParticle(Particles.GLARE.get(), eye.x, eye.y, eye.z, 0, 0, 0);
            }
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
            level.addParticle(Particles.ICHOR.get(), jaws.x, jaws.y - 0.05, jaws.z, 0, -0.05, 0);
        }

        if (mob instanceof NewBrood.Overmind) {
            Vec3 brain = Anchors.first(mob, "core");
            if (mob.tickCount % 2 == 0) {
                // sparks arcing in towards the mind
                double angle = random.nextDouble() * Math.PI * 2;
                double out = 1.2 + random.nextDouble() * 0.5;
                double up = random.nextDouble() - 0.3;
                level.addParticle(Particles.MIND.get(), brain.x + Math.cos(angle) * out, brain.y + up,
                        brain.z + Math.sin(angle) * out, -Math.cos(angle) * 0.07, -up * 0.05, -Math.sin(angle) * 0.07);
            }
        } else if (mob instanceof NewBrood.SporeDrifter || mob instanceof NewBrood.Harrower) {
            if (random.nextInt(3) == 0) drift(level, mob, Particles.SPORE.get());
            if (random.nextInt(8) == 0) drift(level, mob, Particles.ICHOR.get());
        } else if (mob instanceof NewBrood.Bloater bloater) {
            // bubbles faster the closer it is to bursting
            int bubbles = (int) (bloater.swell() * 5);
            for (int i = 0; i < bubbles; i++) drift(level, mob, i % 2 == 0 ? Particles.ICHOR.get() : Particles.SPLASH.get());
        } else if (mob instanceof NewBrood.Broodtender) {
            // the odd spore lifting off its sacs
            if (!lights.isEmpty() && random.nextInt(6) == 0) {
                Vec3 sac = lights.get(random.nextInt(lights.size()));
                level.addParticle(Particles.SPORE.get(), sac.x, sac.y, sac.z, 0, 0.03, 0);
            }
        } else if (mob instanceof NewBrood.Broodmother) {
            if (random.nextInt(3) == 0) drift(level, mob, ParticleTypes.ITEM_SLIME);
        } else if (mob instanceof Spitter && !(mob instanceof NewBrood.Snarer) && !(mob instanceof NewBrood.Spinecaster)) {
            if (random.nextInt(4) == 0) {
                Vec3 jaws = Anchors.first(mob, "mouth");
                level.addParticle(Particles.ICHOR.get(), jaws.x, jaws.y, jaws.z, 0, 0, 0);
            }
        } else if (mob instanceof Broodheart) {
            // spores gushing upwards on every beat
            if (mob.tickCount % 30 == 0) {
                for (int i = 0; i < 18; i++) {
                    level.addParticle(Particles.SPORE.get(), mob.getX() + (random.nextDouble() - 0.5), mob.getY() + height * 0.8,
                            mob.getZ() + (random.nextDouble() - 0.5), (random.nextDouble() - 0.5) * 0.18,
                            0.08 + random.nextDouble() * 0.12, (random.nextDouble() - 0.5) * 0.18);
                }
            }
        } else if (flying && speed > 0.04) {
            // streaks off the wingtips during a dive
            for (Vec3 tip : Anchors.points(mob, "wing")) level.addParticle(ParticleTypes.CLOUD, tip.x, tip.y, tip.z, 0, 0, 0);
        }
    }

    /** A slash sprite where each claw comes through, or a snapping bite for those without any. */
    private static void slash(Level level, LivingEntity mob) {
        List<Vec3> claws = Anchors.points(mob, "claw");
        double heading = Math.toRadians(mob.yBodyRot + 90);
        double dx = Math.cos(heading);
        double dz = Math.sin(heading);
        double reach = 0.15 + mob.getBbWidth() * 0.2;
        for (Vec3 claw : claws.isEmpty() ? List.of(Anchors.first(mob, "mouth")) : claws) {
            // bigger creatures leave more of them, fanned out
            int rakes = mob.getBbWidth() >= 1.5F ? 3 : 1;
            for (int i = 0; i < rakes; i++) {
                double up = (i - (rakes - 1) / 2.0) * 0.35;
                level.addParticle(Particles.CLAW_SLASH.get(), claw.x + dx * reach, claw.y + up, claw.z + dz * reach,
                        dx * 0.12, -0.03, dz * 0.12);
            }
            for (int i = 0; i < 3; i++) {
                level.addParticle(Particles.GORE.get(), claw.x + dx * reach, claw.y, claw.z + dz * reach,
                        dx * 0.15 + (level.random.nextDouble() - 0.5) * 0.15, level.random.nextDouble() * 0.15,
                        dz * 0.15 + (level.random.nextDouble() - 0.5) * 0.15);
            }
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
