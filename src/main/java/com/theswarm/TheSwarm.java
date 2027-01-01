package com.theswarm;

import com.theswarm.entity.Broodheart;
import com.theswarm.entity.Bulwark;
import com.theswarm.entity.Colossus;
import com.theswarm.entity.GenestealerHybrid;
import com.theswarm.entity.Gloomwing;
import com.theswarm.entity.Infiltrator;
import com.theswarm.entity.Veilstalker;
import com.theswarm.entity.Mawlock;
import com.theswarm.entity.Reaver;
import com.theswarm.entity.Skitterling;
import com.theswarm.entity.Spitter;
import com.theswarm.entity.Sunderwyrm;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(TheSwarm.ID)
public class TheSwarm {
    public static final String ID = "theswarm";

    public TheSwarm(IEventBus bus, ModContainer container) {
        Registry.BLOCKS.register(bus);
        Registry.ITEMS.register(bus);
        Registry.ENTITIES.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::creativeTab);
        bus.addListener(this::payloads);
        container.registerConfig(ModConfig.Type.COMMON, SwarmConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(InvasionManager::onLevelTick);
        NeoForge.EVENT_BUS.addListener(InvasionManager::onLogin);
        NeoForge.EVENT_BUS.addListener(InvasionManager::onDimensionChange);
        NeoForge.EVENT_BUS.addListener(SwarmCommands::register);
        NeoForge.EVENT_BUS.addListener(ScoutManager::onEntityTick);
        NeoForge.EVENT_BUS.addListener(OverworldAgreement::onEntityTick);
        NeoForge.EVENT_BUS.addListener(OverworldAgreement::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(OverworldAgreement::onDamage);
        NeoForge.EVENT_BUS.addListener(OverworldAgreement::onExplosion);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(Registry.SKITTERLING.get(), Skitterling.attributes().build());
        event.put(Registry.REAVER.get(), Reaver.attributes().build());
        event.put(Registry.BROODHEART.get(), Broodheart.attributes().build());
        event.put(Registry.SPITTER.get(), Spitter.attributes().build());
        event.put(Registry.BULWARK.get(), Bulwark.attributes().build());
        event.put(Registry.GLOOMWING.get(), Gloomwing.attributes().build());
        event.put(Registry.COLOSSUS.get(), Colossus.attributes().build());
        event.put(Registry.MAWLOCK.get(), Mawlock.attributes().build());
        event.put(Registry.SUNDERWYRM.get(), Sunderwyrm.attributes().build());
        event.put(Registry.INFILTRATOR.get(), Infiltrator.attributes().build());
        event.put(Registry.VEILSTALKER.get(), Veilstalker.attributes().build());
        event.put(Registry.HYBRID_VILLAGER.get(), GenestealerHybrid.attributes().build());
        event.put(Registry.HYBRID_PILLAGER.get(), GenestealerHybrid.attributes().build());
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(Registry.SKITTERLING_EGG.get());
            event.accept(Registry.REAVER_EGG.get());
            event.accept(Registry.SPITTER_EGG.get());
            event.accept(Registry.BULWARK_EGG.get());
            event.accept(Registry.GLOOMWING_EGG.get());
            event.accept(Registry.COLOSSUS_EGG.get());
            event.accept(Registry.MAWLOCK_EGG.get());
            event.accept(Registry.SUNDERWYRM_EGG.get());
            event.accept(Registry.BROODHEART_EGG.get());
            event.accept(Registry.INFILTRATOR_EGG.get());
            event.accept(Registry.VEILSTALKER_EGG.get());
            event.accept(Registry.HYBRID_VILLAGER_EGG.get());
            event.accept(Registry.HYBRID_PILLAGER_EGG.get());
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(Registry.HIVE_FLESH_ITEM.get());
        }
    }

    private void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(PhasePayload.TYPE, PhasePayload.CODEC,
                (payload, context) -> {
                    PhasePayload.clientPhase = payload.phase();
                    PhasePayload.clientShips = payload.ships();
                });
    }
}
