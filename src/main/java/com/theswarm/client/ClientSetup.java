package com.theswarm.client;

import com.theswarm.Registry;
import com.theswarm.TheSwarm;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = TheSwarm.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SwarmRenderers.layer("skitterling"), Geometry::skitterling);
        event.registerLayerDefinition(SwarmRenderers.layer("reaver"), Geometry::reaver);
        event.registerLayerDefinition(SwarmRenderers.layer("spitter"), Geometry::spitter);
        event.registerLayerDefinition(SwarmRenderers.layer("bulwark"), Geometry::bulwark);
        event.registerLayerDefinition(SwarmRenderers.layer("broodheart"), Geometry::broodheart);
        event.registerLayerDefinition(SwarmRenderers.layer("drop_pod"), Geometry::drop_pod);
        event.registerLayerDefinition(SwarmRenderers.layer("maw_ship"), Geometry::maw_ship);
        event.registerLayerDefinition(SwarmRenderers.layer("spine_ship"), Geometry::spine_ship);
        event.registerLayerDefinition(SwarmRenderers.layer("brood_ship"), Geometry::brood_ship);
        event.registerLayerDefinition(SwarmRenderers.layer("gloomwing"), Geometry::gloomwing);
        event.registerLayerDefinition(SwarmRenderers.layer("colossus"), Geometry::colossus);
        event.registerLayerDefinition(SwarmRenderers.layer("sunderwyrm"), Geometry::sunderwyrm);
        event.registerLayerDefinition(SwarmRenderers.layer("mawlock"), Geometry::mawlock);
        event.registerLayerDefinition(SwarmRenderers.layer("hive_ship"), Geometry::hive_ship);
        event.registerLayerDefinition(SwarmRenderers.layer("infiltrator"), Geometry::infiltrator);
        event.registerLayerDefinition(SwarmRenderers.layer("veilstalker"), Geometry::veilstalker);
        event.registerLayerDefinition(SwarmRenderers.layer("hybrid_growths"), Geometry::hybrid_growths);
        event.registerLayerDefinition(SwarmRenderers.layer("meteor"), Geometry::meteor);
        event.registerLayerDefinition(SwarmRenderers.layer("harrower"), Geometry::harrower);
        event.registerLayerDefinition(SwarmRenderers.layer("needlewing"), Geometry::needlewing);
        event.registerLayerDefinition(SwarmRenderers.layer("howler"), Geometry::howler);
        event.registerLayerDefinition(SwarmRenderers.layer("lasher"), Geometry::lasher);
        event.registerLayerDefinition(SwarmRenderers.layer("corroder"), Geometry::corroder);
        event.registerLayerDefinition(SwarmRenderers.layer("broodmother"), Geometry::broodmother);
        event.registerLayerDefinition(SwarmRenderers.layer("razorwing"), Geometry::razorwing);
        event.registerLayerDefinition(SwarmRenderers.layer("shieldback"), Geometry::shieldback);
        event.registerLayerDefinition(SwarmRenderers.layer("ripper"), Geometry::ripper);
        event.registerLayerDefinition(SwarmRenderers.layer("leaper"), Geometry::leaper);
        event.registerLayerDefinition(SwarmRenderers.layer("gorehorn"), Geometry::gorehorn);
        event.registerLayerDefinition(SwarmRenderers.layer("bloater"), Geometry::bloater);
        event.registerLayerDefinition(SwarmRenderers.layer("tunnelmaw"), Geometry::tunnelmaw);
        event.registerLayerDefinition(SwarmRenderers.layer("overmind"), Geometry::overmind);
        event.registerLayerDefinition(SwarmRenderers.layer("spore_drifter"), Geometry::spore_drifter);
        event.registerLayerDefinition(SwarmRenderers.layer("broodtender"), Geometry::broodtender);
        event.registerLayerDefinition(SwarmRenderers.layer("snarer"), Geometry::snarer);
        event.registerLayerDefinition(SwarmRenderers.layer("spinecaster"), Geometry::spinecaster);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Registry.HARROWER.get(), c -> new SwarmRenderers.Creature<>(c, "harrower", 1.3F));
        event.registerEntityRenderer(Registry.NEEDLEWING.get(), c -> new SwarmRenderers.Creature<>(c, "needlewing", 0.4F));
        event.registerEntityRenderer(Registry.HOWLER.get(), c -> new SwarmRenderers.Creature<>(c, "howler", 0.8F));
        event.registerEntityRenderer(Registry.LASHER.get(), c -> new SwarmRenderers.Creature<>(c, "lasher", 0.9F));
        event.registerEntityRenderer(Registry.CORRODER.get(), c -> new SwarmRenderers.Creature<>(c, "corroder", 1.0F));
        event.registerEntityRenderer(Registry.BROODMOTHER.get(), c -> new SwarmRenderers.Creature<>(c, "broodmother", 1.3F));
        event.registerEntityRenderer(Registry.RAZORWING.get(), c -> new SwarmRenderers.Creature<>(c, "razorwing", 0.5F));
        event.registerEntityRenderer(Registry.SHIELDBACK.get(), c -> new SwarmRenderers.Creature<>(c, "shieldback", 1.0F));
        event.registerEntityRenderer(Registry.RIPPER.get(), c -> new SwarmRenderers.Creature<>(c, "ripper", 0.35F));
        event.registerEntityRenderer(Registry.LEAPER.get(), c -> new SwarmRenderers.Creature<>(c, "leaper", 0.6F));
        event.registerEntityRenderer(Registry.GOREHORN.get(), c -> new SwarmRenderers.Creature<>(c, "gorehorn", 1.3F));
        event.registerEntityRenderer(Registry.BLOATER.get(), c -> new SwarmRenderers.Creature<>(c, "bloater", 0.8F));
        event.registerEntityRenderer(Registry.TUNNELMAW.get(), c -> new SwarmRenderers.Creature<>(c, "tunnelmaw", 1.0F));
        event.registerEntityRenderer(Registry.OVERMIND.get(), c -> new SwarmRenderers.Creature<>(c, "overmind", 0.7F));
        event.registerEntityRenderer(Registry.SPORE_DRIFTER.get(), c -> new SwarmRenderers.Creature<>(c, "spore_drifter", 0.4F));
        event.registerEntityRenderer(Registry.BROODTENDER.get(), c -> new SwarmRenderers.Creature<>(c, "broodtender", 0.7F));
        event.registerEntityRenderer(Registry.SNARER.get(), c -> new SwarmRenderers.Creature<>(c, "snarer", 0.7F));
        event.registerEntityRenderer(Registry.SPINECASTER.get(), c -> new SwarmRenderers.Creature<>(c, "spinecaster", 1.0F));
        event.registerEntityRenderer(Registry.SKITTERLING.get(), c -> new SwarmRenderers.Creature<>(c, "skitterling", 0.5F));
        event.registerEntityRenderer(Registry.REAVER.get(), c -> new SwarmRenderers.Creature<>(c, "reaver", 0.7F));
        event.registerEntityRenderer(Registry.BROODHEART.get(), c -> new SwarmRenderers.Creature<>(c, "broodheart", 1.3F));
        event.registerEntityRenderer(Registry.DROP_POD.get(), SwarmRenderers.Pod::new);
        event.registerEntityRenderer(Registry.SPITTER.get(), c -> new SwarmRenderers.Creature<>(c, "spitter", 0.7F));
        event.registerEntityRenderer(Registry.BULWARK.get(), c -> new SwarmRenderers.Creature<>(c, "bulwark", 1.4F));
        event.registerEntityRenderer(Registry.ACID_GLOB.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Registry.MAWLOCK.get(), SwarmRenderers.Titan::new);
        event.registerEntityRenderer(Registry.SUNDERWYRM.get(), SwarmRenderers.Wyrm::new);
        event.registerEntityRenderer(Registry.COLOSSUS.get(), c -> new SwarmRenderers.Creature<>(c, "colossus", 2.4F));
        event.registerEntityRenderer(Registry.INFILTRATOR.get(), c -> new SwarmRenderers.Creature<>(c, "infiltrator", 0.5F));
        event.registerEntityRenderer(Registry.VEILSTALKER.get(), SwarmRenderers.Cloaked::new);
        event.registerEntityRenderer(Registry.HYBRID_VILLAGER.get(), c -> new SwarmRenderers.Hybrid(c, false));
        event.registerEntityRenderer(Registry.HYBRID_PILLAGER.get(), c -> new SwarmRenderers.Hybrid(c, true));
        event.registerEntityRenderer(Registry.GLOOMWING.get(), c -> new SwarmRenderers.Creature<>(c, "gloomwing", 0.5F));
    }
}
