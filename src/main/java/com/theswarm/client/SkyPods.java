package com.theswarm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The sky of a doomed world: pods raining far off, burning horizons, red lightning. Scenery only. */
final class SkyPods {
    private SkyPods() {}

    private static final int MAX_PODS = 240;
    /** Pods launched per tick for every ship in orbit. */
    private static final float PER_SHIP = 0.04F;
    private static final int FLASH_TICKS = 14;

    private static final class Pod {
        float azimuth, slant, from, to, size, range;
        int age, life;
    }

    private static final int MAX_FIRES = 14;
    private static final int FIRE_TICKS = 900;
    private static final int BOLT_TICKS = 9;
    /** How much farther than the fleet all this happens, as a multiple of the view distance. */
    private static final float DEPTH = 1.7F;

    /** Something burning where a pod struck. */
    private static final class Fire {
        float azimuth, height, width, lean;
        int age;
    }

    private static final List<Pod> PODS = new ArrayList<>();
    private static final List<Fire> FIRES = new ArrayList<>();
    private static final Vector3f[] BOLT = new Vector3f[9];
    private static int boltAge = BOLT_TICKS;
    private static int thunderIn = -1;
    private static int roarIn = 300;
    private static int time;
    private static float fleet;
    private static final Random RANDOM = new Random();
    private static SwarmModel<Entity> model;
    private static float due;
    private static float compass;
    private static int quiet;

    static void clear() {
        PODS.clear();
        FIRES.clear();
        boltAge = BOLT_TICKS;
        thunderIn = -1;
        model = null;
        due = 0;
        fleet = 0;
    }

    /** 0 with an empty sky, 1 with the whole fleet overhead. */
    static float fleet() {
        return fleet;
    }

    /** A slow double beat that the haze throbs to. */
    static float pulse(float partial) {
        float beat = (time + partial) % 70;
        float first = beat < 8 ? Mth.sin(beat / 8 * Mth.PI) : 0;
        float second = beat > 12 && beat < 20 ? Mth.sin((beat - 12) / 8 * Mth.PI) * 0.6F : 0;
        return (first + second) * fleet;
    }

    /** Brightness of the lightning right now. */
    static float flash(float partial) {
        if (boltAge >= BOLT_TICKS) return 0;
        float age = boltAge + partial;
        return Mth.clamp((1 - age / BOLT_TICKS) * (age > 3 && age < 5 ? 0.3F : 1), 0, 1);
    }

    static void tick(Minecraft mc, int ships) {
        time++;
        fleet += (Math.min(1, ships / 20.0F) - fleet) * 0.01F;
        if (quiet > 0) quiet--;
        atmosphere(mc, ships);
        for (Iterator<Pod> it = PODS.iterator(); it.hasNext(); ) {
            Pod pod = it.next();
            pod.age++;
            if (pod.age == pod.life && RANDOM.nextInt(9) == 0 && FIRES.size() < MAX_FIRES) {
                FIRES.add(burn(pod.azimuth + pod.slant));
            }
            if (pod.age == pod.life && quiet == 0 && mc.player != null && RANDOM.nextInt(3) == 0) {
                // a thud, far away
                mc.player.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, 0.25F, 0.4F + RANDOM.nextFloat() * 0.2F);
                quiet = 25;
            }
            if (pod.age > pod.life + FLASH_TICKS) it.remove();
        }
        due += ships * PER_SHIP;
        while (due >= 1) {
            due--;
            if (PODS.size() < MAX_PODS) PODS.add(launch());
        }
    }

    private static Fire burn(float azimuth) {
        Fire fire = new Fire();
        fire.azimuth = azimuth;
        fire.height = 0.16F + RANDOM.nextFloat() * 0.2F;
        fire.width = 0.018F + RANDOM.nextFloat() * 0.022F;
        fire.lean = (RANDOM.nextFloat() - 0.5F) * 0.14F;
        return fire;
    }

    /** Smoke, lightning, drifting spores and far-off voices. */
    private static void atmosphere(Minecraft mc, int ships) {
        FIRES.removeIf(fire -> ++fire.age > FIRE_TICKS);
        if (boltAge < BOLT_TICKS) boltAge++;
        if (mc.player == null || mc.level == null) return;
        if (thunderIn >= 0 && thunderIn-- == 0) {
            mc.player.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 0.35F);
        }
        if (ships <= 0) return;
        if (boltAge >= BOLT_TICKS && RANDOM.nextInt(Math.max(70, 420 - ships * 15)) == 0) strikeSky();
        if (--roarIn <= 0) {
            roarIn = 400 + RANDOM.nextInt(600);
            if (RANDOM.nextBoolean()) mc.player.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.22F, 0.3F);
            else mc.player.playSound(SoundEvents.WARDEN_ROAR, 0.2F, 0.4F);
        }
        // spores sift down wherever the sky is open
        BlockPos eyes = BlockPos.containing(mc.player.getEyePosition());
        if (!mc.level.canSeeSky(eyes)) return;
        for (int i = 0; i < 1 + ships / 3; i++) {
            mc.level.addParticle(ParticleTypes.CRIMSON_SPORE,
                    mc.player.getX() + RANDOM.nextGaussian() * 9, mc.player.getY() + RANDOM.nextFloat() * 10,
                    mc.player.getZ() + RANDOM.nextGaussian() * 9, 0, -0.04, 0);
        }
    }

    /** A jagged red bolt crawls across the sky. */
    private static void strikeSky() {
        float azimuth = RANDOM.nextFloat() * Mth.TWO_PI;
        float elevation = 0.55F + RANDOM.nextFloat() * 0.4F;
        float drift = (RANDOM.nextBoolean() ? 1 : -1) * 0.07F;
        for (int i = 0; i < BOLT.length; i++) {
            BOLT[i] = direction(azimuth + drift * i + (RANDOM.nextFloat() - 0.5F) * 0.08F,
                    elevation - i * 0.055F + (RANDOM.nextFloat() - 0.5F) * 0.09F);
        }
        boltAge = 0;
        thunderIn = 25 + RANDOM.nextInt(35);
    }

    private static Vector3f direction(float azimuth, float elevation) {
        return new Vector3f(Mth.cos(azimuth) * Mth.cos(elevation), Mth.sin(elevation),
                Mth.sin(azimuth) * Mth.cos(elevation));
    }

    private static Pod launch() {
        Pod pod = new Pod();
        // stepping by the golden angle surrounds the player evenly, with no quiet side
        compass = (compass + 137.5F) % 360;
        pod.azimuth = (compass + RANDOM.nextFloat() * 30 - 15) * Mth.DEG_TO_RAD;
        pod.slant = (RANDOM.nextFloat() - 0.5F) * 0.25F;
        pod.from = (30 + RANDOM.nextFloat() * 45) * Mth.DEG_TO_RAD;
        pod.to = RANDOM.nextFloat() * 3 * Mth.DEG_TO_RAD;
        pod.size = 0.45F + RANDOM.nextFloat() * 0.6F;
        pod.range = 0.85F + RANDOM.nextFloat() * 0.15F;
        pod.life = 150 + RANDOM.nextInt(130);
        return pod;
    }

    /** Where a pod is at a point in its fall, relative to the camera. */
    private static Vector3f at(Pod pod, float t, float distance) {
        t = Mth.clamp(t, 0, 1);
        // it gathers speed as it comes down
        float fall = t * (0.45F + 0.55F * t);
        float elevation = Mth.lerp(fall, pod.from, pod.to);
        return direction(pod.azimuth + pod.slant * fall, elevation).mul(distance * pod.range);
    }

    static void render(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, float partial) {
        if (PODS.isEmpty() && FIRES.isEmpty() && boltAge >= BOLT_TICKS) return;
        // well beyond the loaded land, so hills stand in front; the distance fog is lifted so it still shows
        float distance = mc.options.getEffectiveRenderDistance() * 16 * DEPTH;
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(distance * 4);
        RenderSystem.setShaderFogEnd(distance * 5);
        smoke(mc, pose, buffers, partial, distance);
        if (model == null) model = new SwarmModel<>(mc.getEntityModels().bakeLayer(SwarmRenderers.layer("drop_pod")));
        model.setupAnim(null, 0, 0, 0, 0, 0);
        float scale = distance / 140.0F;

        // the pods themselves, dark against the sky, then their glowing seams
        for (int pass = 0; pass < 2; pass++) {
            RenderType type = pass == 0 ? RenderType.entitySolid(SwarmRenderers.texture("drop_pod"))
                    : RenderType.eyes(SwarmRenderers.texture("drop_pod_glow"));
            for (Pod pod : PODS) {
                if (pod.age >= pod.life) continue;
                Vector3f where = at(pod, (pod.age + partial) / pod.life, distance);
                float size = pod.size * scale;
                pose.pushPose();
                pose.translate(where.x, where.y, where.z);
                pose.mulPose(Axis.YP.rotationDegrees((pod.age + partial) * 7));
                pose.scale(-size, -size, size);
                pose.translate(0, -0.75, 0);
                model.renderToBuffer(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            buffers.endBatch(type);
        }

        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        for (Fire fire : FIRES) {
            // the glow under the smoke, flickering
            float age = fire.age + partial;
            float heat = Mth.clamp(age / 20, 0, 1) * Mth.clamp((FIRE_TICKS - age) / 200, 0, 1);
            float flicker = 0.75F + 0.25F * Mth.sin(age * 0.43F + fire.azimuth * 9);
            Vector3f low = direction(fire.azimuth, -0.02F).mul(distance);
            Vector3f high = direction(fire.azimuth, fire.height * 0.4F).mul(distance);
            SkyEffects.beam(out, matrix, low, high, distance * fire.width * 2.6F, 150, 20, 15, (int) (heat * flicker * 90));
            SkyEffects.beam(out, matrix, low, new Vector3f(low).lerp(high, 0.4F), distance * fire.width * 1.3F,
                    255, 100, 30, (int) (heat * flicker * 170));
        }
        float light = flash(partial);
        if (light > 0) {
            for (int i = 0; i + 1 < BOLT.length; i++) {
                Vector3f from = new Vector3f(BOLT[i]).mul(distance);
                Vector3f to = new Vector3f(BOLT[i + 1]).mul(distance);
                float width = distance * 0.004F * (1 - i / (float) BOLT.length * 0.7F);
                SkyEffects.beam(out, matrix, from, to, width * 4, 130, 10, 40, (int) (light * 80));
                SkyEffects.beam(out, matrix, from, to, width, 255, 130, 140, (int) (light * 230));
            }
        }
        for (Pod pod : PODS) {
            if (pod.age < pod.life) {
                float t = (pod.age + partial) / pod.life;
                float width = pod.size * scale * 0.3F;
                Vector3f head = at(pod, t, distance);
                Vector3f middle = at(pod, t - 0.07F, distance);
                Vector3f tail = at(pod, t - 0.18F, distance);
                // burning entry trail, hottest next to the pod
                SkyEffects.beam(out, matrix, middle, head, width, 255, 130, 60, 170);
                SkyEffects.beam(out, matrix, tail, middle, width * 0.55F, 190, 40, 90, 80);
            } else {
                // where it struck, something flares behind the hills
                float t = (pod.age - pod.life + partial) / FLASH_TICKS;
                float fade = Mth.clamp(1 - t, 0, 1);
                float reach = pod.size * scale * (1.5F + t * 3);
                pose.pushPose();
                Vector3f where = at(pod, 1, distance);
                pose.translate(where.x, where.y, where.z);
                pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
                Matrix4f facing = pose.last().pose();
                SkyEffects.quad(out, facing, new Vector3f(-reach * 1.8F, 0, 0), new Vector3f(0, -reach * 0.5F, 0),
                        new Vector3f(reach * 1.8F, 0, 0), new Vector3f(0, reach * 0.9F, 0), 255, 110, 60, (int) (fade * 200));
                pose.popPose();
            }
        }
        buffers.endBatch(RenderType.lightning());
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    /** Billowing columns: puffs that boil up from each strike, glow underneath, then spread and fade. */
    private static void smoke(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, float partial,
                              float distance) {
        if (FIRES.isEmpty()) return;
        RenderType type = RenderType.entityTranslucentEmissive(SwarmRenderers.texture("smoke"));
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        Vector3f right = new Vector3f(1, 0, 0).rotate(mc.gameRenderer.getMainCamera().rotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(mc.gameRenderer.getMainCamera().rotation());
        Vector3f normal = new Vector3f(0, 1, 0);
        int puffs = 22;
        for (Fire fire : FIRES) {
            float age = fire.age + partial;
            float fade = Mth.clamp((FIRE_TICKS - age) / 200, 0, 1);
            for (int i = 0; i < puffs; i++) {
                // each puff rises in turn; none appear before the fire has had time to send them up
                float travelled = age * 0.0022F - i / (float) puffs;
                if (travelled < 0) continue;
                float h = travelled % 1;
                float wobble = Mth.sin(i * 12.9F + fire.azimuth * 7);
                Vector3f at = direction(fire.azimuth + fire.lean * h * h * 1.6F + wobble * fire.width * h,
                        fire.height * 1.25F * (float) Math.pow(h, 0.8F)).mul(distance * 1.01F);
                float size = distance * fire.width * (0.8F + h * 2.6F + wobble * 0.25F);
                float turn = i * 2.1F + age * 0.006F * (i % 2 == 0 ? 1 : -1);
                Vector3f x = new Vector3f(right).mul(Mth.cos(turn)).add(new Vector3f(up).mul(Mth.sin(turn))).mul(size);
                Vector3f y = new Vector3f(up).mul(Mth.cos(turn)).sub(new Vector3f(right).mul(Mth.sin(turn))).mul(size);
                // firelit near the ground, ashen higher up
                float lit = Mth.clamp(1 - h * 3.2F, 0, 1);
                int r = (int) Mth.lerp(lit, 30 + h * 30, 190);
                int g = (int) Mth.lerp(lit, 14 + h * 22, 62);
                int b = (int) Mth.lerp(lit, 20 + h * 28, 30);
                int a = (int) (fade * Mth.clamp(h * 12, 0, 1) * (1 - h) * 245);
                if (a < 30) continue;
                SkyHorrors.vertex(out, matrix, new Vector3f(at).sub(x).sub(y), normal, 0, 1, r, g, b, a);
                SkyHorrors.vertex(out, matrix, new Vector3f(at).add(x).sub(y), normal, 1, 1, r, g, b, a);
                SkyHorrors.vertex(out, matrix, new Vector3f(at).add(x).add(y), normal, 1, 0, r, g, b, a);
                SkyHorrors.vertex(out, matrix, new Vector3f(at).sub(x).add(y), normal, 0, 0, r, g, b, a);
            }
        }
        buffers.endBatch(type);
    }
}
