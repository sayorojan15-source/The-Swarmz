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
    private static final int SEGMENTS = 16;
    /** How light falls on the four sides of a box, as it does on blocks. */
    private static final float[] SHADE = {1.0F, 0.72F, 0.5F, 0.72F};
    private static final float DEPTH = 1.7F;
    private static final ResourceLocation FLESH =
            ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "textures/block/hive_flesh.png");
    private static final float[] GROWTH = new float[InvasionManager.MAX_SHIPS];

    static void clear() {
        Arrays.fill(GROWTH, 0);
    }

    /** A tendril takes about a minute to reach the ground, and withdraws when its ship leaves. */
    static void grow(int ship, boolean feeding) {
        GROWTH[ship] = Mth.clamp(GROWTH[ship] + (feeding ? 1 / 1200.0F : -1 / 200.0F), 0, 1);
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

        // veins, torn-up earth and spines
        VertexConsumer solid = buffers.getBuffer(RenderType.debugQuads());
        drawn = 0;
        for (Maw maw : maws) {
            float grown = GROWTH[maw.index()];
            if (grown <= 0 || drawn >= MAX_TENDRILS) continue;
            drawn++;
            spines(solid, matrix, maw, shipDistance, far, grown, time);
            if (grown >= 0.98F) debris(solid, matrix, maw, shipDistance, far, time);
        }
        flocks(solid, matrix, right, up, shipDistance, time, fleet);
        buffers.endBatch(RenderType.debugQuads());

        dust(buffers, matrix, right, up, maws, shipDistance, far, time);

        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        drawn = 0;
        for (Maw maw : maws) {
            float grown = GROWTH[maw.index()];
            if (grown <= 0 || drawn >= MAX_TENDRILS) continue;
            drawn++;
            veins(glow, matrix, maw, shipDistance, far, grown, time);
            if (grown >= 0.98F) impact(glow, matrix, path(maw, shipDistance, far)[3], far, time + maw.index() * 37);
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
        return at.add(Mth.sin(t * 9 - time * 0.011F + seed) * loose, Mth.sin(t * 7 + time * 0.007F) * loose * 0.4F,
                Mth.cos(t * 11 - time * 0.009F + seed * 2) * loose);
    }

    /** The joints of a tendril: where each one is, and how thick. */
    private record Spine(Vector3f[] joints, float[] width) {}

    private static Spine spine(Maw maw, float shipDistance, float far, float grown, float time) {
        Vector3f[] path = path(maw, shipDistance, far);
        Vector3f[] joints = new Vector3f[SEGMENTS + 1];
        float[] width = new float[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = grown * i / SEGMENTS;
            joints[i] = point(path, t, maw.index(), time, far);
            width[i] = Mth.lerp(t, shipDistance * 0.042F, far * 0.028F) * maw.size() * (1 + 0.28F * gulp(t, time));
        }
        return new Spine(joints, width);
    }

    /** Swallowed matter, climbing slowly towards the ship: 0 most of the time, 1 where a lump is. */
    private static float gulp(float t, float time) {
        float wave = Math.max(0, Mth.sin(t * 17 + time * 0.035F));
        return wave * wave * wave * wave * wave * wave;
    }

    /** The four corner directions of a square cross-section facing along an axis. */
    private static Vector3f[] frame(Vector3f from, Vector3f to) {
        Vector3f along = new Vector3f(to).sub(from).normalize();
        Vector3f side = along.cross(Math.abs(along.y) > 0.97F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0),
                new Vector3f()).normalize();
        Vector3f other = along.cross(side, new Vector3f()).normalize();
        return new Vector3f[]{along, side, other};
    }

    private static Vector3f[] square(Vector3f centre, Vector3f[] frame, float half) {
        Vector3f a = new Vector3f(frame[1]).mul(half);
        Vector3f b = new Vector3f(frame[2]).mul(half);
        return new Vector3f[]{new Vector3f(centre).add(a).add(b), new Vector3f(centre).sub(a).add(b),
                new Vector3f(centre).sub(a).sub(b), new Vector3f(centre).add(a).sub(b)};
    }

    /** One textured box running from one point to another. Its pixels stay square. */
    private static void block(VertexConsumer out, Matrix4f matrix, Vector3f from, Vector3f to, float half,
                              int red, int green, int blue) {
        Vector3f[] frame = frame(from, to);
        Vector3f[] low = square(from, frame, half);
        Vector3f[] high = square(to, frame, half);
        Vector3f flat = new Vector3f(0, 1, 0);   // shading is baked into the colour
        float length = from.distance(to) / (half * 2);
        for (int s = 0; s < 4; s++) {
            int n = (s + 1) % 4;
            float shade = SHADE[s];
            int r = (int) (red * shade);
            int g = (int) (green * shade);
            int b = (int) (blue * shade);
            vertex(out, matrix, low[s], flat, 0, 0, r, g, b, 255);
            vertex(out, matrix, low[n], flat, 1, 0, r, g, b, 255);
            vertex(out, matrix, high[n], flat, 1, length, r, g, b, 255);
            vertex(out, matrix, high[s], flat, 0, length, r, g, b, 255);
        }
        for (Vector3f[] cap : new Vector3f[][]{low, high}) {
            int r = (int) (red * 0.6F);
            int g = (int) (green * 0.6F);
            int b = (int) (blue * 0.6F);
            vertex(out, matrix, cap[0], flat, 0, 0, r, g, b, 255);
            vertex(out, matrix, cap[1], flat, 1, 0, r, g, b, 255);
            vertex(out, matrix, cap[2], flat, 1, 1, r, g, b, 255);
            vertex(out, matrix, cap[3], flat, 0, 1, r, g, b, 255);
        }
    }

    /** A plain shaded box, for spines and rubble. */
    private static void solid(VertexConsumer out, Matrix4f matrix, Vector3f from, Vector3f to, float half,
                              int red, int green, int blue) {
        Vector3f[] frame = frame(from, to);
        Vector3f[] low = square(from, frame, half);
        Vector3f[] high = square(to, frame, half);
        for (int s = 0; s < 4; s++) {
            int n = (s + 1) % 4;
            float shade = SHADE[s];
            SkyEffects.quad(out, matrix, low[s], low[n], high[n], high[s],
                    (int) (red * shade), (int) (green * shade), (int) (blue * shade), 255);
        }
        SkyEffects.quad(out, matrix, low[0], low[1], low[2], low[3], red / 2, green / 2, blue / 2, 255);
        SkyEffects.quad(out, matrix, high[0], high[1], high[2], high[3], red, green, blue, 255);
    }

    private static void trunk(VertexConsumer out, Matrix4f matrix, Maw maw, float shipDistance, float far,
                              float grown, float time) {
        Spine spine = spine(maw, shipDistance, far, grown, time);
        for (int i = 0; i < SEGMENTS; i++) {
            Vector3f from = spine.joints()[i];
            Vector3f to = spine.joints()[i + 1];
            float half = (spine.width()[i] + spine.width()[i + 1]) * 0.5F;
            // segments overlap a little so that bends leave no gaps
            Vector3f over = new Vector3f(to).sub(from).mul(0.08F);
            block(out, matrix, new Vector3f(from).sub(over), new Vector3f(to).add(over),
                    half * (i % 2 == 0 ? 1.0F : 0.88F), 190, 130, 145);
            // a dark armoured collar at every other joint
            if (i % 2 == 0) {
                Vector3f collar = new Vector3f(to).sub(from).mul(0.3F);
                block(out, matrix, new Vector3f(from), new Vector3f(from).add(collar), half * 1.28F, 105, 62, 82);
            }
        }
        // the mouth at the far end: a wider head with jaws that open and close very slowly
        Vector3f tip = spine.joints()[SEGMENTS];
        Vector3f before = spine.joints()[SEGMENTS - 1];
        Vector3f[] frame = frame(before, tip);
        float half = spine.width()[SEGMENTS];
        block(out, matrix, new Vector3f(tip).sub(new Vector3f(frame[0]).mul(half)),
                new Vector3f(tip).add(new Vector3f(frame[0]).mul(half)), half * 1.5F, 130, 70, 90);
        float open = 1.5F + Mth.sin(time * 0.02F + maw.index()) * 0.5F;
        for (int j = 0; j < 4; j++) {
            Vector3f outward = new Vector3f(frame[1 + j % 2]).mul(j < 2 ? 1 : -1);
            Vector3f root = new Vector3f(tip).add(new Vector3f(outward).mul(half * 1.2F));
            Vector3f knee = new Vector3f(root).add(new Vector3f(outward).mul(half * open))
                    .add(new Vector3f(frame[0]).mul(half * 1.8F));
            Vector3f claw = new Vector3f(knee).add(new Vector3f(frame[0]).mul(half * 2.0F))
                    .sub(new Vector3f(outward).mul(half * 0.8F));
            block(out, matrix, root, knee, half * 0.4F, 120, 72, 90);
            block(out, matrix, knee, claw, half * 0.22F, 215, 195, 170);
        }

        // near the ground it splits into grasping roots, each made of a few straight pieces
        int fork = SEGMENTS * 3 / 4;
        if (grown * fork / SEGMENTS < 0.55F) return;
        for (int r = 0; r < 5; r++) {
            float spread = (r - 2) * 0.085F;
            Vector3f end = direction(maw.angle() + 0.1F + spread, -0.04F).mul(far * (0.93F + (r % 2) * 0.08F));
            Vector3f last = spine.joints()[fork];
            for (int i = 1; i <= 5; i++) {
                float t = i / 5.0F;
                Vector3f next = new Vector3f(spine.joints()[fork]).lerp(end, t);
                next.y += Mth.sin(t * Mth.PI) * far * (0.06F + 0.015F * Mth.sin(time * 0.012F + r));
                block(out, matrix, last, next, spine.width()[fork] * 0.48F * (1 - t * 0.65F), 160, 105, 125);
                last = next;
            }
        }
    }

    private static void spines(VertexConsumer out, Matrix4f matrix, Maw maw, float shipDistance, float far,
                               float grown, float time) {
        Spine spine = spine(maw, shipDistance, far, grown, time);
        for (int i = 1; i < SEGMENTS; i += 2) {
            Vector3f[] frame = frame(spine.joints()[i], spine.joints()[i + 1]);
            float half = spine.width()[i];
            for (int j = -1; j <= 1; j += 2) {
                Vector3f outward = new Vector3f(frame[1 + (i / 2) % 2]).mul(j);
                Vector3f root = new Vector3f(spine.joints()[i]).add(new Vector3f(outward).mul(half * 0.8F));
                Vector3f mid = new Vector3f(root).add(new Vector3f(outward).mul(half * 1.0F))
                        .sub(new Vector3f(frame[0]).mul(half * 0.5F));
                Vector3f end = new Vector3f(mid).add(new Vector3f(outward).mul(half * 0.4F))
                        .sub(new Vector3f(frame[0]).mul(half * 1.0F));
                solid(out, matrix, root, mid, half * 0.24F, 176, 160, 132);
                solid(out, matrix, mid, end, half * 0.13F, 214, 200, 164);
            }
        }
    }

    /** Glowing seams down each side, brightening where a lump passes. */
    private static void veins(VertexConsumer out, Matrix4f matrix, Maw maw, float shipDistance, float far,
                              float grown, float time) {
        Spine spine = spine(maw, shipDistance, far, grown, time);
        for (int i = 0; i < SEGMENTS; i++) {
            Vector3f from = spine.joints()[i];
            Vector3f to = spine.joints()[i + 1];
            Vector3f[] frame = frame(from, to);
            float t = grown * (i + 0.5F) / SEGMENTS;
            float lit = gulp(t, time);
            float half = (spine.width()[i] + spine.width()[i + 1]) * 0.5F * (i % 2 == 0 ? 1.02F : 0.9F);
            int alpha = (int) (55 + 190 * lit);
            for (int s = 0; s < 4; s++) {
                Vector3f face = new Vector3f(frame[1 + s % 2]).mul(s < 2 ? half : -half);
                Vector3f width = new Vector3f(frame[2 - s % 2]).mul(half * (0.1F + 0.2F * lit));
                Vector3f a = new Vector3f(from).lerp(to, 0.35F).add(face);
                Vector3f b = new Vector3f(from).lerp(to, 0.95F).add(face);
                SkyEffects.quad(out, matrix, new Vector3f(a).sub(width), new Vector3f(a).add(width),
                        new Vector3f(b).add(width), new Vector3f(b).sub(width), 150, 255, 60, alpha);
            }
        }
    }

    /** Clods of the world, tumbling slowly up around the tendril. */
    private static void debris(VertexConsumer out, Matrix4f matrix, Maw maw, float shipDistance, float far, float time) {
        Vector3f[] path = path(maw, shipDistance, far);
        int[][] kinds = {{121, 85, 58}, {110, 110, 112}, {92, 128, 55}, {121, 85, 58}};
        for (int i = 0; i < 34; i++) {
            float rise = (time * 0.0009F + i * 0.137F) % 1;
            Vector3f at = point(path, 1 - rise * 0.6F, maw.index(), time, far);
            float swirl = time * 0.012F + i * 2.4F;
            float reach = far * (0.085F - rise * 0.05F);
            at.add(Mth.cos(swirl) * reach, Mth.sin(swirl * 0.7F) * reach * 0.4F, Mth.sin(swirl) * reach);
            float size = far * (0.004F + (i % 5) * 0.0018F) * (1 - rise * rise);
            float tumble = time * 0.01F * (i % 2 == 0 ? 1 : -1) + i;
            Vector3f half = new Vector3f(Mth.cos(tumble), Mth.sin(tumble * 0.8F), Mth.sin(tumble)).normalize().mul(size);
            int[] kind = kinds[i % kinds.length];
            solid(out, matrix, new Vector3f(at).sub(half), new Vector3f(at).add(half), size, kind[0], kind[1], kind[2]);
        }
    }

    /** Slow clouds of dust boiling up where the ground is being torn open. */
    private static void dust(MultiBufferSource.BufferSource buffers, Matrix4f matrix, Vector3f right, Vector3f up,
                             List<Maw> maws, float shipDistance, float far, float time) {
        RenderType type = RenderType.entityTranslucentEmissive(SwarmRenderers.texture("smoke"));
        VertexConsumer out = buffers.getBuffer(type);
        Vector3f normal = new Vector3f(0, 1, 0);
        int drawn = 0;
        for (Maw maw : maws) {
            if (GROWTH[maw.index()] < 0.9F || drawn >= MAX_TENDRILS) continue;
            drawn++;
            Vector3f ground = path(maw, shipDistance, far)[3];
            for (int i = 0; i < 16; i++) {
                float age = (time * 0.0016F + i / 16.0F) % 1;
                float angle = i * 2.4F;
                Vector3f at = new Vector3f(ground).add(Mth.cos(angle) * far * 0.14F * age,
                        far * (0.01F + 0.12F * age), Mth.sin(angle) * far * 0.14F * age);
                float size = far * (0.025F + 0.055F * age);
                Vector3f x = new Vector3f(right).mul(size);
                Vector3f y = new Vector3f(up).mul(size);
                int a = (int) (235 * Mth.clamp(age * 8, 0, 1) * (1 - age));
                if (a < 30) continue;
                int r = (int) Mth.lerp(age, 170, 60);
                int g = (int) Mth.lerp(age, 80, 40);
                int b = (int) Mth.lerp(age, 55, 45);
                vertex(out, matrix, new Vector3f(at).sub(x).sub(y), normal, 0, 1, r, g, b, a);
                vertex(out, matrix, new Vector3f(at).add(x).sub(y), normal, 1, 1, r, g, b, a);
                vertex(out, matrix, new Vector3f(at).add(x).add(y), normal, 1, 0, r, g, b, a);
                vertex(out, matrix, new Vector3f(at).sub(x).add(y), normal, 0, 0, r, g, b, a);
            }
        }
        buffers.endBatch(type);
    }

    /** The glow at the feeding site, with square shockwaves rolling out from it. */
    private static void impact(VertexConsumer out, Matrix4f matrix, Vector3f ground, float far, float time) {
        float throb = 0.75F + 0.25F * Mth.sin(time * 0.05F);
        SkyEffects.beam(out, matrix, new Vector3f(ground), new Vector3f(ground).add(0, far * 0.24F, 0),
                far * 0.11F, 170, 25, 35, (int) (70 * throb));
        SkyEffects.beam(out, matrix, new Vector3f(ground), new Vector3f(ground).add(0, far * 0.12F, 0),
                far * 0.06F, 255, 110, 50, (int) (150 * throb));
        for (int ring = 0; ring < 3; ring++) {
            float age = (time * 0.004F + ring / 3.0F) % 1;
            float radius = far * (0.04F + 0.2F * age);
            Vector3f height = new Vector3f(0, far * 0.022F * (1 - age), 0);
            int alpha = (int) (190 * (1 - age));
            for (int s = 0; s < 4; s++) {
                float a = s * Mth.HALF_PI + 0.4F;
                float b = a + Mth.HALF_PI;
                Vector3f from = new Vector3f(ground).add(Mth.cos(a) * radius, far * 0.01F, Mth.sin(a) * radius);
                Vector3f to = new Vector3f(ground).add(Mth.cos(b) * radius, far * 0.01F, Mth.sin(b) * radius);
                SkyEffects.quad(out, matrix, from, to, new Vector3f(to).add(height), new Vector3f(from).add(height),
                        255, 90, 40, alpha);
            }
        }
    }

    static void vertex(VertexConsumer out, Matrix4f matrix, Vector3f at, Vector3f normal, float u, float v,
                       int r, int g, int b, int a) {
        out.addVertex(matrix, at.x, at.y, at.z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(normal.x, normal.y, normal.z);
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
