package com.theswarm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theswarm.InvasionManager;
import com.theswarm.TheSwarm;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The feeding tendrils of the maw ships, and the flocks that circle under the fleet. Scenery only. */
final class SkyHorrors {
    private SkyHorrors() {}

    /** A maw ship in the sky: which one it is, its compass angle, where it hangs and how big it is. */
    record Maw(int index, float angle, Vector3f at, float size) {}

    private static final int MAX_TENDRILS = 4;
    private static final int SEGMENTS = 30;
    private static final int SIDES = 10;
    private static final float DEPTH = 1.7F;
    private static final ResourceLocation FLESH =
            ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "textures/block/hive_flesh.png");
    private static final float[] GROWTH = new float[InvasionManager.MAX_SHIPS];

    static void clear() {
        Arrays.fill(GROWTH, 0);
    }

    /** A tendril takes about fifteen seconds to reach the ground, and withdraws when its ship leaves. */
    static void grow(int ship, boolean feeding) {
        GROWTH[ship] = Mth.clamp(GROWTH[ship] + (feeding ? 1 / 300.0F : -1 / 80.0F), 0, 1);
    }

    static void render(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, List<Maw> maws,
                       float shipDistance, float time, float fleet) {
        float far = mc.options.getEffectiveRenderDistance() * 16 * DEPTH;
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(far * 4);
        RenderSystem.setShaderFogEnd(far * 5);
        Matrix4f matrix = pose.last().pose();
        Vector3f right = new Vector3f(1, 0, 0).rotate(mc.gameRenderer.getMainCamera().rotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(mc.gameRenderer.getMainCamera().rotation());

        int drawn = 0;
        RenderType flesh = RenderType.entityCutoutNoCull(FLESH);
        VertexConsumer skin = buffers.getBuffer(flesh);
        for (Maw maw : maws) {
            float grown = GROWTH[maw.index()];
            if (grown <= 0 || drawn >= MAX_TENDRILS) continue;
            drawn++;
            trunk(skin, matrix, maw, shipDistance, far, grown, time);
        }
        buffers.endBatch(flesh);

        // torn-up earth spiralling into the maw
        VertexConsumer dirt = buffers.getBuffer(RenderType.debugQuads());
        drawn = 0;
        for (Maw maw : maws) {
            if (GROWTH[maw.index()] < 0.98F || drawn >= MAX_TENDRILS) continue;
            drawn++;
            Vector3f[] path = path(maw, shipDistance, far);
            for (int i = 0; i < 40; i++) {
                float rise = (time * 0.004F + i * 0.137F) % 1;
                Vector3f at = point(path, 1 - rise * 0.55F, maw.index(), time, far);
                float swirl = time * 0.06F + i * 2.4F;
                float reach = far * (0.075F - rise * 0.045F);
                at.add(Mth.cos(swirl) * reach, Mth.sin(swirl * 0.7F) * reach * 0.4F, Mth.sin(swirl) * reach);
                speck(dirt, matrix, at, right, up, far * (0.004F + (i % 5) * 0.0015F), 38, 22, 18, (int) (230 * (1 - rise)));
            }
        }
        flocks(dirt, matrix, right, up, shipDistance, time, fleet);
        buffers.endBatch(RenderType.debugQuads());

        // the ground glows where each one is feeding
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        drawn = 0;
        for (Maw maw : maws) {
            if (GROWTH[maw.index()] < 0.98F || drawn >= MAX_TENDRILS) continue;
            drawn++;
            Vector3f ground = path(maw, shipDistance, far)[3];
            float throb = 0.75F + 0.25F * Mth.sin(time * 0.18F);
            SkyEffects.beam(glow, matrix, new Vector3f(ground), new Vector3f(ground).add(0, far * 0.2F, 0),
                    far * 0.11F, 170, 25, 35, (int) (70 * throb));
            SkyEffects.beam(glow, matrix, new Vector3f(ground), new Vector3f(ground).add(0, far * 0.1F, 0),
                    far * 0.06F, 255, 110, 50, (int) (150 * throb));
        }
        buffers.endBatch(RenderType.lightning());
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    private static Vector3f direction(float azimuth, float elevation) {
        return new Vector3f(Mth.cos(azimuth) * Mth.cos(elevation), Mth.sin(elevation),
                Mth.sin(azimuth) * Mth.cos(elevation));
    }

    /** Control points from the belly of the ship down past the horizon. */
    private static Vector3f[] path(Maw maw, float shipDistance, float far) {
        Vector3f start = new Vector3f(maw.at()).add(0, -shipDistance * 0.03F, 0);
        return new Vector3f[]{
                start,
                new Vector3f(start).add(0, -shipDistance * 0.45F, 0),
                direction(maw.angle() + 0.16F, 0.3F).mul(far * 0.85F),
                direction(maw.angle() + 0.1F, -0.05F).mul(far)};
    }

    private static Vector3f point(Vector3f[] p, float t, int seed, float time, float far) {
        float s = 1 - t;
        Vector3f at = new Vector3f(p[0]).mul(s * s * s)
                .add(new Vector3f(p[1]).mul(3 * s * s * t))
                .add(new Vector3f(p[2]).mul(3 * s * t * t))
                .add(new Vector3f(p[3]).mul(t * t * t));
        // it writhes most in the middle and is anchored at both ends
        float loose = Mth.sin(t * Mth.PI) * far * 0.03F;
        return at.add(Mth.sin(t * 9 - time * 0.045F + seed) * loose, Mth.sin(t * 7 + time * 0.03F) * loose * 0.4F,
                Mth.cos(t * 11 - time * 0.037F + seed * 2) * loose);
    }

    private static void trunk(VertexConsumer out, Matrix4f matrix, Maw maw, float shipDistance, float far,
                              float grown, float time) {
        Vector3f[] path = path(maw, shipDistance, far);
        Vector3f[] spine = new Vector3f[SEGMENTS + 1];
        float[] radius = new float[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = grown * i / SEGMENTS;
            spine[i] = point(path, t, maw.index(), time, far);
            // swallowed matter travels up towards the ship as a series of lumps
            float lump = Math.max(0, Mth.sin(t * 24 + time * 0.16F));
            radius[i] = Mth.lerp(t, shipDistance * 0.045F, far * 0.03F) * maw.size()
                    * (1 + 0.5F * lump * lump * lump * lump);
        }
        tube(out, matrix, spine, radius, 185, 125, 140);

        // near the ground it splits into grasping roots
        int fork = SEGMENTS * 4 / 5;
        if (grown * fork / SEGMENTS < 0.6F) return;
        for (int r = 0; r < 5; r++) {
            float spread = (r - 2) * 0.075F;
            Vector3f end = direction(maw.angle() + 0.1F + spread, -0.05F).mul(far * (0.93F + (r % 2) * 0.08F));
            Vector3f[] root = new Vector3f[9];
            float[] thick = new float[9];
            for (int i = 0; i < 9; i++) {
                float t = i / 8.0F;
                root[i] = new Vector3f(spine[fork]).lerp(end, t);
                root[i].y += Mth.sin(t * Mth.PI) * far * (0.05F + 0.02F * Mth.sin(time * 0.05F + r));
                thick[i] = radius[fork] * 0.5F * (1 - t * 0.75F);
            }
            tube(out, matrix, root, thick, 150, 100, 120);
        }
    }

    private static void tube(VertexConsumer out, Matrix4f matrix, Vector3f[] spine, float[] radius,
                             int red, int green, int blue) {
        Vector3f[] ring = null;
        Vector3f[] normals = null;
        for (int i = 0; i < spine.length; i++) {
            Vector3f along = new Vector3f(spine[Math.min(i + 1, spine.length - 1)]).sub(spine[Math.max(i - 1, 0)]);
            if (along.lengthSquared() < 1.0E-6F) continue;
            along.normalize();
            Vector3f side = along.cross(Math.abs(along.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), new Vector3f()).normalize();
            Vector3f other = along.cross(side, new Vector3f());
            Vector3f[] next = new Vector3f[SIDES + 1];
            Vector3f[] out2 = new Vector3f[SIDES + 1];
            for (int s = 0; s <= SIDES; s++) {
                float a = s * Mth.TWO_PI / SIDES;
                out2[s] = new Vector3f(side).mul(Mth.cos(a)).add(new Vector3f(other).mul(Mth.sin(a)));
                next[s] = new Vector3f(out2[s]).mul(radius[i]).add(spine[i]);
            }
            if (ring != null) {
                // every other band is darker, like armour segments
                float shade = i % 2 == 0 ? 1.0F : 0.62F;
                int r = (int) (red * shade);
                int g = (int) (green * shade);
                int b = (int) (blue * shade);
                for (int s = 0; s < SIDES; s++) {
                    float u0 = s * 3.0F / SIDES;
                    float u1 = (s + 1) * 3.0F / SIDES;
                    vertex(out, matrix, ring[s], normals[s], u0, (i - 1) * 0.8F, r, g, b, 255);
                    vertex(out, matrix, ring[s + 1], normals[s + 1], u1, (i - 1) * 0.8F, r, g, b, 255);
                    vertex(out, matrix, next[s + 1], out2[s + 1], u1, i * 0.8F, r, g, b, 255);
                    vertex(out, matrix, next[s], out2[s], u0, i * 0.8F, r, g, b, 255);
                }
            }
            ring = next;
            normals = out2;
        }
    }

    static void vertex(VertexConsumer out, Matrix4f matrix, Vector3f at, Vector3f normal, float u, float v,
                       int r, int g, int b, int a) {
        out.addVertex(matrix, at.x, at.y, at.z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(normal.x, normal.y, normal.z);
    }

    private static void speck(VertexConsumer out, Matrix4f matrix, Vector3f at, Vector3f right, Vector3f up,
                              float size, int r, int g, int b, int a) {
        Vector3f x = new Vector3f(right).mul(size);
        Vector3f y = new Vector3f(up).mul(size);
        SkyEffects.quad(out, matrix, new Vector3f(at).sub(x), new Vector3f(at).sub(y), new Vector3f(at).add(x),
                new Vector3f(at).add(y), r, g, b, a);
    }

    /** Clouds of distant winged things wheeling beneath the ships; more of them as the fleet grows. */
    private static void flocks(VertexConsumer out, Matrix4f matrix, Vector3f right, Vector3f up,
                               float distance, float time, float fleet) {
        int flocks = (int) Math.ceil(fleet * 5);
        for (int f = 0; f < flocks; f++) {
            float heading = f * 2.4F + time * 0.0016F * (f % 2 == 0 ? 1 : -1);
            float height = 0.2F + (f % 3) * 0.13F + Mth.sin(time * 0.004F + f) * 0.05F;
            for (int i = 0; i < 55; i++) {
                float swirl = time * (0.018F + (i % 7) * 0.002F) + i * 2.4F;
                float spread = 0.04F + (i % 11) * 0.011F;
                Vector3f at = direction(heading + Mth.cos(swirl) * spread * 1.8F,
                        height + Mth.sin(swirl * 1.3F + i) * spread * 0.6F).mul(distance * 0.98F);
                float wing = distance * 0.0045F;
                float beat = Mth.sin(time * 0.6F + i) * wing * 0.7F;
                Vector3f tip = new Vector3f(right).mul(wing);
                Vector3f lift = new Vector3f(up).mul(beat);
                // two swept wings
                SkyEffects.quad(out, matrix, new Vector3f(at).sub(tip).add(lift), at,
                        new Vector3f(at).add(tip).add(lift), new Vector3f(at).sub(new Vector3f(up).mul(wing * 0.45F)),
                        18, 6, 12, 215);
            }
        }
    }
}
