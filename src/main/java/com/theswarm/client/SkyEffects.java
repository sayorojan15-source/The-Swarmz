package com.theswarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theswarm.InvasionData;
import com.theswarm.PhasePayload;
import com.theswarm.TheSwarm;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Red-violet haze during the omen and invasion, and the ships in orbit. */
@EventBusSubscriber(modid = TheSwarm.ID, value = Dist.CLIENT)
public final class SkyEffects {
    private SkyEffects() {}

    private static final Map<String, SwarmModel<Entity>> SHIPS = new HashMap<>();

    private record Ship(String model, float angle, float elevation, float size, float drift) {}

    private static final List<Ship> FLEET = List.of(
            new Ship("hive_ship", 20, 48, 1.0F, 0.010F),
            new Ship("maw_ship", 95, 58, 0.9F, 0.006F),
            new Ship("spine_ship", 150, 30, 0.7F, 0.016F),
            new Ship("brood_ship", 215, 44, 0.8F, 0.008F),
            new Ship("hive_ship", 265, 66, 0.55F, 0.012F),
            new Ship("spine_ship", 320, 38, 0.45F, 0.018F));

    private static boolean active(Level level) {
        int phase = PhasePayload.clientPhase;
        return level != null && level.dimension() == Level.OVERWORLD
                && (phase == InvasionData.OMEN || phase == InvasionData.INVASION);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        PhasePayload.clientPhase = InvasionData.CALM;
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
        if (!active(mc.level) || PhasePayload.clientPhase != InvasionData.INVASION) return;
        float time = (mc.level.getGameTime() % 72000) + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // keep the ships inside the view distance and scale them to match
        float distance = Math.min(140, mc.options.getEffectiveRenderDistance() * 16 * 0.7F);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Ship entry : FLEET) {
            SwarmModel<Entity> ship = SHIPS.computeIfAbsent(entry.model(),
                    n -> new SwarmModel<>(mc.getEntityModels().bakeLayer(SwarmRenderers.layer(n))));
            // still entity, only the idle tentacle motion applies
            ship.setupAnim(null, 0, 0, time * 0.7F + entry.angle(), 0, 0);
            RenderType body = RenderType.entitySolid(SwarmRenderers.texture(entry.model()));
            RenderType glow = RenderType.eyes(SwarmRenderers.texture(entry.model() + "_glow"));

            float angle = (entry.angle() + time * entry.drift()) * Mth.DEG_TO_RAD;
            float elevation = entry.elevation() * Mth.DEG_TO_RAD;
            float scale = distance / 140.0F * entry.size() * 7.0F;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * Mth.cos(elevation) * distance, Mth.sin(elevation) * distance,
                    Mth.sin(angle) * Mth.cos(elevation) * distance);
            pose.mulPose(Axis.YP.rotation(-angle));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.01F + entry.angle()) * 4));
            pose.scale(-scale, -scale, scale);
            ship.renderToBuffer(pose, buffers.getBuffer(body), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            ship.renderToBuffer(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            buffers.endBatch(body);
            buffers.endBatch(glow);
        }
    }
}
