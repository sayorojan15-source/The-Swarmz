package com.theswarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theswarm.InvasionData;
import com.theswarm.PhasePayload;
import com.theswarm.TheSwarm;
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

    private static SwarmModel<Entity> ship;
    // compass angle, elevation (degrees), size
    private static final float[][] FLEET = {{20, 48, 1.0F}, {150, 32, 0.6F}, {265, 62, 0.75F}};

    private static boolean active(Level level) {
        int phase = PhasePayload.clientPhase;
        return level != null && level.dimension() == Level.OVERWORLD
                && (phase == InvasionData.OMEN || phase == InvasionData.INVASION);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        PhasePayload.clientPhase = InvasionData.CALM;
        ship = null;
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
        if (ship == null) ship = new SwarmModel<>(mc.getEntityModels().bakeLayer(SwarmRenderers.layer("hive_ship")));

        float time = (mc.level.getGameTime() % 72000) + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // keep the ships inside the view distance and scale them to match
        float distance = Math.min(140, mc.options.getEffectiveRenderDistance() * 16 * 0.7F);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType body = RenderType.entityCutoutNoCull(SwarmRenderers.texture("hive_ship"));
        RenderType glow = RenderType.eyes(SwarmRenderers.texture("hive_ship_glow"));
        ship.root().getAllParts().forEach(p -> p.resetPose());
        for (int i = 0; i < 6; i++) {
            ship.root().getChild("tent" + i).xRot += Mth.sin(time * 0.03F + i) * 0.15F;
        }

        for (float[] s : FLEET) {
            float angle = (s[0] + time * 0.01F) * Mth.DEG_TO_RAD;
            float elevation = s[1] * Mth.DEG_TO_RAD;
            float scale = distance / 140.0F * s[2] * 8.0F;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * Mth.cos(elevation) * distance, Mth.sin(elevation) * distance,
                    Mth.sin(angle) * Mth.cos(elevation) * distance);
            pose.mulPose(Axis.YP.rotation(-angle));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.01F + s[0]) * 4));
            pose.scale(-scale, -scale, scale);
            ship.renderToBuffer(pose, buffers.getBuffer(body), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            ship.renderToBuffer(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch(body);
        buffers.endBatch(glow);
    }
}
