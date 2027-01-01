package com.theswarm.client;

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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The endless rain of bio pods on the horizon. Scenery only: nothing here lands in the world. */
final class SkyPods {
    private SkyPods() {}

    private static final int MAX_PODS = 160;
    /** Pods launched per tick for every ship in orbit. */
    private static final float PER_SHIP = 0.04F;
    private static final int FLASH_TICKS = 14;

    private static final class Pod {
        float azimuth, slant, from, to, size, range;
        int age, life;
    }

    private static final List<Pod> PODS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static SwarmModel<Entity> model;
    private static float due;
    private static float compass;
    private static int quiet;

    static void clear() {
        PODS.clear();
        model = null;
        due = 0;
    }

    static void tick(Minecraft mc, int ships) {
        if (quiet > 0) quiet--;
        for (Iterator<Pod> it = PODS.iterator(); it.hasNext(); ) {
            Pod pod = it.next();
            pod.age++;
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

    private static Pod launch() {
        Pod pod = new Pod();
        // stepping by the golden angle surrounds the player evenly, with no quiet side
        compass = (compass + 137.5F) % 360;
        pod.azimuth = (compass + RANDOM.nextFloat() * 30 - 15) * Mth.DEG_TO_RAD;
        pod.slant = (RANDOM.nextFloat() - 0.5F) * 0.25F;
        pod.from = (38 + RANDOM.nextFloat() * 42) * Mth.DEG_TO_RAD;
        pod.to = RANDOM.nextFloat() * 5 * Mth.DEG_TO_RAD;
        // a few are much closer than the rest
        boolean near = RANDOM.nextInt(7) == 0;
        pod.size = near ? 2.6F + RANDOM.nextFloat() : 0.9F + RANDOM.nextFloat() * 1.1F;
        pod.range = near ? 0.6F : 0.78F + RANDOM.nextFloat() * 0.22F;
        pod.life = near ? 60 + RANDOM.nextInt(30) : 90 + RANDOM.nextInt(80);
        return pod;
    }

    /** Where a pod is at a point in its fall, relative to the camera. */
    private static Vector3f at(Pod pod, float t, float distance) {
        t = Mth.clamp(t, 0, 1);
        // it gathers speed as it comes down
        float fall = t * (0.45F + 0.55F * t);
        float elevation = Mth.lerp(fall, pod.from, pod.to);
        float azimuth = pod.azimuth + pod.slant * fall;
        return new Vector3f(Mth.cos(azimuth) * Mth.cos(elevation), Mth.sin(elevation),
                Mth.sin(azimuth) * Mth.cos(elevation)).mul(distance * pod.range);
    }

    static void render(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, float partial, float distance) {
        if (PODS.isEmpty()) return;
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
        for (Pod pod : PODS) {
            if (pod.age < pod.life) {
                float t = (pod.age + partial) / pod.life;
                float width = pod.size * scale * 0.35F;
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
    }
}
