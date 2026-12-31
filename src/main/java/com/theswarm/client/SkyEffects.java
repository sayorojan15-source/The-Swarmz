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
                        mc.player.playSound(SoundEvents.END_PORTAL_SPAWN, 0.12F, 1.6F);
                    }
                }
                ARRIVAL[i] = Math.min(1, ARRIVAL[i] + 0.028F);
            } else {
                ARRIVAL[i] = Math.max(0, ARRIVAL[i] - 0.035F);
            }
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
                    if (ARRIVAL[i] <= 0 || !entry.model().equals(model)) continue;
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
            float p = ARRIVAL[i];
            if (p > 0.4F && p < 0.95F) flash(mc, pose, buffers, FLEET.get(i), p, time, distance);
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

    private static void place(PoseStack pose, Ship entry, float arrived, float time, float distance) {
        float angle = angleOf(entry, time);
        // 1 at the start of the jump, 0 once the ship has dropped out of warp
        float warp = arrived < 0.6F ? 1 - arrived / 0.6F : 0;
        warp *= warp;
        // a short recoil as it brakes
        float settle = arrived >= 0.6F ? Mth.sin((arrived - 0.6F) / 0.4F * Mth.PI * 2) * (1 - arrived) * 0.5F : 0;
        float size = distance / 140.0F * entry.size() * 7.0F;

        moveTo(pose, entry, angle, distance);
        // streak in from behind, along the direction of travel
        float back = warp * distance * 0.9F;
        pose.translate(Mth.sin(angle) * back, 0, -Mth.cos(angle) * back);
        pose.mulPose(Axis.YP.rotation(Mth.PI - angle));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.01F + entry.angle()) * 4));
        float thin = size * (1 - warp * 0.88F);
        pose.scale(-thin, -thin, size * (1 + warp * 14 - settle));
    }

    /** A bright burst facing the camera at the point where a ship leaves warp. */
    private static void flash(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, Ship entry,
                              float arrived, float time, float distance) {
        float strength = Mth.sin((arrived - 0.4F) / 0.55F * Mth.PI);
        float radius = distance * 0.16F * entry.size() * (0.4F + strength);
        pose.pushPose();
        moveTo(pose, entry, angleOf(entry, time), distance * 0.96F);
        pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        ray(out, matrix, radius * 2.2F, radius * 0.12F, strength);
        ray(out, matrix, radius * 0.12F, radius * 1.4F, strength);
        ray(out, matrix, radius * 0.55F, radius * 0.55F, strength * 0.8F);
        pose.popPose();
    }

    /** A diamond, drawn with both windings so it cannot be culled. */
    private static void ray(VertexConsumer out, Matrix4f matrix, float width, float height, float alpha) {
        int a = (int) (Mth.clamp(alpha, 0, 1) * 200);
        float[][] corners = {{-width, 0}, {0, -height}, {width, 0}, {0, height}};
        for (int i = 0; i < 4; i++) out.addVertex(matrix, corners[i][0], corners[i][1], 0).setColor(190, 255, 140, a);
        for (int i = 3; i >= 0; i--) out.addVertex(matrix, corners[i][0], corners[i][1], 0).setColor(190, 255, 140, a);
    }
}

