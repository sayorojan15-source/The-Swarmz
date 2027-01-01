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
        event.registerLayerDefinition(SwarmRenderers.layer("hybrid_villager"), Geometry::hybrid_villager);
        event.registerLayerDefinition(SwarmRenderers.layer("hybrid_pillager"), Geometry::hybrid_pillager);
        event.registerLayerDefinition(SwarmRenderers.layer("meteor"), Geometry::meteor);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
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
        event.registerEntityRenderer(Registry.HYBRID_VILLAGER.get(), c -> new SwarmRenderers.Creature<>(c, "hybrid_villager", 0.5F));
        event.registerEntityRenderer(Registry.HYBRID_PILLAGER.get(), c -> new SwarmRenderers.Creature<>(c, "hybrid_pillager", 0.5F));
        event.registerEntityRenderer(Registry.GLOOMWING.get(), c -> new SwarmRenderers.Creature<>(c, "gloomwing", 0.5F));
    }
}
