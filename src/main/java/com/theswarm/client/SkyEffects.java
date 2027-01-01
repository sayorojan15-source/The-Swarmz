package com.theswarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.theswarm.InvasionData;
import com.theswarm.PhasePayload;
import com.theswarm.TheSwarm;
import com.theswarm.InvasionManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Red-violet haze during the omen and invasion, and the ships in orbit. */
@EventBusSubscriber(modid = TheSwarm.ID, value = Dist.CLIENT)
public final class SkyEffects {
    private SkyEffects() {}

    private static final Map<String, SwarmModel<Entity>> SHIPS = new HashMap<>();

    private record Ship(String model, float angle, float elevation, float size, float drift) {}

    private static final List<Ship> FLEET = buildFleet();
    private static final String[] MODELS = {"hive_ship", "maw_ship", "spine_ship", "brood_ship"};
    /** How far each ship has arrived, 0 to 1. */
    private static final float[] ARRIVAL = new float[InvasionManager.MAX_SHIPS];
    private static float starsVisible = 1;
    private static int warpCooldown = 0;

    private static List<Ship> buildFleet() {
        List<Ship> fleet = new ArrayList<>(List.of(
                new Ship("hive_ship", 20, 48, 1.0F, 0.010F),
                new Ship("maw_ship", 95, 58, 0.9F, 0.006F),
                new Ship("spine_ship", 150, 30, 0.7F, 0.016F),
                new Ship("brood_ship", 215, 44, 0.8F, 0.008F),
                new Ship("hive_ship", 265, 66, 0.55F, 0.012F),
                new Ship("spine_ship", 320, 38, 0.45F, 0.018F)));
        String[] models = {"hive_ship", "maw_ship", "spine_ship", "brood_ship"};
        Random random = new Random(41L);
        for (int i = fleet.size(); i < InvasionManager.MAX_SHIPS; i++) {
            // golden-angle spacing spreads later arrivals over the whole sky
            fleet.add(new Ship(models[i % models.length], (i * 137.5F) % 360, 20 + random.nextFloat() * 60,
                    0.25F + random.nextFloat() * 0.4F, 0.006F + random.nextFloat() * 0.012F));
        }
        return fleet;
    }

    /** Read by the star mixin: 1 is a normal sky, 0 means the fleet hides every star. */
    public static float starsVisible() {
        return starsVisible;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        int ships = PhasePayload.clientPhase == InvasionData.INVASION ? PhasePayload.clientShips : 0;
        if (warpCooldown > 0) warpCooldown--;
        for (int i = 0; i < ARRIVAL.length; i++) {
            if (i < ships) {
                // ships jump in one after another, never all at once
                if (ARRIVAL[i] == 0) {
                    if (warpCooldown > 0) continue;
                    warpCooldown = 9;
                    if (mc.player != null && mc.level.dimension() == Level.OVERWORLD) {
                        mc.player.playSound(SoundEvents.BEACON_POWER_SELECT, 0.35F, 0.5F);
                    }
                }
                float before = ARRIVAL[i];
                ARRIVAL[i] = Math.min(1, before + 0.026F);
                if (before < EXIT && ARRIVAL[i] >= EXIT && mc.player != null && mc.level.dimension() == Level.OVERWORLD) {
                    mc.player.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3F, 0.6F);
                }
            } else {
                ARRIVAL[i] = Math.max(0, ARRIVAL[i] - 0.035F);
            }
        }
        // pods fall only from ships that have finished warping in
        int arrived = 0;
        for (float ship : ARRIVAL) {
            if (ship >= EXIT) arrived++;
        }
        if (mc.level.dimension() == Level.OVERWORLD) {
            SkyPods.tick(mc, ships > 0 ? arrived : 0);
        } else {
            SkyPods.clear();
        }
        float target = mc.level.dimension() == Level.OVERWORLD ? 1 - (float) ships / InvasionManager.MAX_SHIPS : 1;
        starsVisible += Mth.clamp(target - starsVisible, -0.004F, 0.004F);
    }

    private static boolean active(Level level) {
        int phase = PhasePayload.clientPhase;
        return level != null && level.dimension() == Level.OVERWORLD
                && (phase == InvasionData.OMEN || phase == InvasionData.INVASION);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        PhasePayload.clientPhase = InvasionData.CALM;
        PhasePayload.clientShips = 0;
        Arrays.fill(ARRIVAL, 0);
        warpCooldown = 0;
        starsVisible = 1;
        SHIPS.clear();
        SkyPods.clear();
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        if (!active(Minecraft.getInstance().level)) return;
        event.setRed(Mth.lerp(0.45F, event.getRed(), 0.34F));
        event.setGreen(Mth.lerp(0.45F, event.getGreen(), 0.08F));
        event.setBlue(Mth.lerp(0.45F, event.getBlue(), 0.22F));
    }

    @SubscribeEvent
    public static void ships(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return;
        float time = (mc.level.getGameTime() % 72000) + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // keep the ships inside the view distance and scale them to match
        float distance = Math.min(140, mc.options.getEffectiveRenderDistance() * 16 * 0.7F);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        SkyPods.render(mc, pose, buffers, event.getPartialTick().getGameTimeDeltaPartialTick(false), distance);
        // one pass per model and texture keeps draw calls low however big the fleet is
        for (String model : MODELS) {
            SwarmModel<Entity> ship = SHIPS.computeIfAbsent(model,
                    n -> new SwarmModel<>(mc.getEntityModels().bakeLayer(SwarmRenderers.layer(n))));
            boolean posed = false;
            for (int pass = 0; pass < 2; pass++) {
                RenderType type = pass == 0 ? RenderType.entitySolid(SwarmRenderers.texture(model))
                        : RenderType.eyes(SwarmRenderers.texture(model + "_glow"));
                for (int i = 0; i < FLEET.size(); i++) {
                    Ship entry = FLEET.get(i);
                    if (ARRIVAL[i] <= PUNCH || !entry.model().equals(model)) continue;
                    if (!posed) {
                        // tentacles only need posing once per model each frame
                        ship.setupAnim(null, 0, 0, time * 0.7F, 0, 0);
                        posed = true;
                    }
                    pose.pushPose();
                    place(pose, entry, ARRIVAL[i], time, distance);
                    ship.renderToBuffer(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }
                buffers.endBatch(type);
            }
        }
        for (int i = 0; i < FLEET.size(); i++) {
            if (ARRIVAL[i] > 0 && ARRIVAL[i] < 1) warpEffects(mc, pose, buffers, FLEET.get(i), ARRIVAL[i], time, distance);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static float angleOf(Ship entry, float time) {
        return (entry.angle() + time * entry.drift()) * Mth.DEG_TO_RAD;
    }

    private static void moveTo(PoseStack pose, Ship entry, float angle, float distance) {
        float elevation = entry.elevation() * Mth.DEG_TO_RAD;
        pose.translate(Mth.cos(angle) * Mth.cos(elevation) * distance, Mth.sin(elevation) * distance,
                Mth.sin(angle) * Mth.cos(elevation) * distance);
    }

    // arrival timeline: tunnel line, ship punches through, flash and shockwave, settle
    private static final float PUNCH = 0.3F;
    private static final float EXIT = 0.45F;

    private static void place(PoseStack pose, Ship entry, float arrived, float time, float distance) {
        float angle = angleOf(entry, time);
        // 0 to 1 while the ship tears out of warp; it brakes very hard at the end
        float q = Mth.clamp((arrived - PUNCH) / (EXIT - PUNCH), 0, 1);
        float left = (1 - q) * (1 - q) * (1 - q);
        float settle = arrived > EXIT ? Mth.sin((arrived - EXIT) * 22) * (1 - arrived) * (1 - arrived) * 0.3F : 0;
        float size = distance / 140.0F * entry.size() * 7.0F;

        moveTo(pose, entry, angle, distance);
        float back = left * distance * 1.6F;
        pose.translate(Mth.sin(angle) * back, 0, -Mth.cos(angle) * back);
        pose.mulPose(Axis.YP.rotation(Mth.PI - angle));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.01F + entry.angle()) * 4));
        float thin = size * (0.12F + 0.88F * q * q);
        pose.scale(-thin, -thin, size * (1 + left * 22 - settle));
    }

    private static void warpEffects(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, Ship entry,
                                    float arrived, float time, float distance) {
        float angle = angleOf(entry, time);
        float elevation = entry.elevation() * Mth.DEG_TO_RAD;
        Vector3f end = new Vector3f(Mth.cos(angle) * Mth.cos(elevation), Mth.sin(elevation),
                Mth.sin(angle) * Mth.cos(elevation)).mul(distance * 0.97F);
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());

        // the warp line: it shoots out along the flight path, then collapses behind the ship
        if (arrived < EXIT + 0.15F) {
            Vector3f start = new Vector3f(end).add(Mth.sin(angle) * distance * 1.6F, 0, -Mth.cos(angle) * distance * 1.6F);
            float head = Mth.clamp(arrived / PUNCH, 0, 1);
            float tail = Mth.clamp((arrived - PUNCH) / (EXIT + 0.15F - PUNCH), 0, 1);
            Vector3f from = new Vector3f(start).lerp(end, tail);
            Vector3f to = new Vector3f(start).lerp(end, head);
            float width = distance * 0.012F * entry.size() * (arrived > PUNCH ? 2.2F : 1);
            beam(out, pose.last().pose(), from, to, width * 3, 70, 150, 255, 90);
            beam(out, pose.last().pose(), from, to, width, 225, 245, 255, 230);
        }

        if (arrived >= EXIT - 0.04F) {
            float t = Mth.clamp((arrived - EXIT + 0.04F) / (1.04F - EXIT), 0, 1);
            float fade = (1 - t) * (1 - t);
            pose.pushPose();
            pose.translate(end.x, end.y, end.z);
            pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
            Matrix4f matrix = pose.last().pose();
            float flare = distance * 0.3F * entry.size() * (1 + t);
            // white-hot core with a long horizontal lens streak
            ray(out, matrix, flare * 2.4F, flare * 0.05F, fade);
            ray(out, matrix, flare * 0.6F, flare * 0.6F, fade);
            // expanding shockwave ring
            ring(out, matrix, distance * 0.42F * entry.size() * (float) Math.sqrt(t), distance * 0.02F * entry.size(), fade);
            pose.popPose();
        }
    }

    static void beam(VertexConsumer out, Matrix4f matrix, Vector3f from, Vector3f to, float width,
                             int r, int g, int b, int a) {
        Vector3f side = new Vector3f(to).sub(from).cross(to);
        if (side.lengthSquared() < 1.0E-6F) return;
        side.normalize().mul(width);
        quad(out, matrix, new Vector3f(from).add(side), new Vector3f(to).add(side),
                new Vector3f(to).sub(side), new Vector3f(from).sub(side), r, g, b, a);
    }

    /** Drawn with both windings so it cannot be culled. */
    static void quad(VertexConsumer out, Matrix4f matrix, Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                             int red, int green, int blue, int alpha) {
        for (Vector3f v : new Vector3f[]{a, b, c, d, d, c, b, a}) {
            out.addVertex(matrix, v.x, v.y, v.z).setColor(red, green, blue, alpha);
        }
    }

    private static void ray(VertexConsumer out, Matrix4f matrix, float width, float height, float strength) {
        quad(out, matrix, new Vector3f(-width, 0, 0), new Vector3f(0, -height, 0), new Vector3f(width, 0, 0),
                new Vector3f(0, height, 0), 200, 230, 255, (int) (Mth.clamp(strength, 0, 1) * 220));
    }

    private static void ring(VertexConsumer out, Matrix4f matrix, float radius, float thickness, float strength) {
        int alpha = (int) (Mth.clamp(strength, 0, 1) * 180);
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24;
            float b = (i + 1) * Mth.TWO_PI / 24;
            quad(out, matrix, new Vector3f(Mth.cos(a) * radius, Mth.sin(a) * radius, 0),
                    new Vector3f(Mth.cos(b) * radius, Mth.sin(b) * radius, 0),
                    new Vector3f(Mth.cos(b) * (radius + thickness), Mth.sin(b) * (radius + thickness), 0),
                    new Vector3f(Mth.cos(a) * (radius + thickness), Mth.sin(a) * (radius + thickness), 0),
                    110, 180, 255, alpha);
        }
    }
}

