package com.theswarm;

import com.theswarm.entity.AcidGlob;
import com.theswarm.entity.Broodheart;
import com.theswarm.entity.Bulwark;
import com.theswarm.entity.Colossus;
import com.theswarm.entity.DropPod;
import com.theswarm.entity.GenestealerHybrid;
import com.theswarm.entity.Gloomwing;
import com.theswarm.entity.Infiltrator;
import com.theswarm.entity.Veilstalker;
import com.theswarm.entity.Mawlock;
import com.theswarm.entity.NewBrood;
import com.theswarm.entity.Reaver;
import com.theswarm.entity.Skitterling;
import com.theswarm.entity.Spitter;
import com.theswarm.entity.Sunderwyrm;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Registry {
    private Registry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheSwarm.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheSwarm.ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, TheSwarm.ID);

    public static final DeferredBlock<Block> HIVE_FLESH = BLOCKS.registerSimpleBlock("hive_flesh",
            BlockBehaviour.Properties.of().strength(0.8F).sound(SoundType.SLIME_BLOCK).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredItem<BlockItem> HIVE_FLESH_ITEM = ITEMS.registerSimpleBlockItem(HIVE_FLESH);

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Harrower>> HARROWER = ENTITIES.register("harrower",
            () -> EntityType.Builder.<NewBrood.Harrower>of(NewBrood.Harrower::new, MobCategory.MONSTER).sized(2.2F, 1.1F).clientTrackingRange(8).build("harrower"));
    public static final DeferredItem<DeferredSpawnEggItem> HARROWER_EGG = ITEMS.register("harrower_spawn_egg",
            () -> new DeferredSpawnEggItem(HARROWER, 0x2E0D11, 0x6EB428, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Needlewing>> NEEDLEWING = ENTITIES.register("needlewing",
            () -> EntityType.Builder.<NewBrood.Needlewing>of(NewBrood.Needlewing::new, MobCategory.MONSTER).sized(0.8F, 0.8F).clientTrackingRange(8).build("needlewing"));
    public static final DeferredItem<DeferredSpawnEggItem> NEEDLEWING_EGG = ITEMS.register("needlewing_spawn_egg",
            () -> new DeferredSpawnEggItem(NEEDLEWING, 0x5A2430, 0xFFE08C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Howler>> HOWLER = ENTITIES.register("howler",
            () -> EntityType.Builder.<NewBrood.Howler>of(NewBrood.Howler::new, MobCategory.MONSTER).sized(1.2F, 1.6F).clientTrackingRange(8).build("howler"));
    public static final DeferredItem<DeferredSpawnEggItem> HOWLER_EGG = ITEMS.register("howler_spawn_egg",
            () -> new DeferredSpawnEggItem(HOWLER, 0x5A2430, 0xFFFFFF, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Lasher>> LASHER = ENTITIES.register("lasher",
            () -> EntityType.Builder.<NewBrood.Lasher>of(NewBrood.Lasher::new, MobCategory.MONSTER).sized(1.5F, 1.0F).clientTrackingRange(8).build("lasher"));
    public static final DeferredItem<DeferredSpawnEggItem> LASHER_EGG = ITEMS.register("lasher_spawn_egg",
            () -> new DeferredSpawnEggItem(LASHER, 0x2E0D11, 0x9E3848, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Corroder>> CORRODER = ENTITIES.register("corroder",
            () -> EntityType.Builder.<NewBrood.Corroder>of(NewBrood.Corroder::new, MobCategory.MONSTER).sized(1.5F, 1.3F).clientTrackingRange(8).build("corroder"));
    public static final DeferredItem<DeferredSpawnEggItem> CORRODER_EGG = ITEMS.register("corroder_spawn_egg",
            () -> new DeferredSpawnEggItem(CORRODER, 0x421622, 0x6EB428, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Broodmother>> BROODMOTHER = ENTITIES.register("broodmother",
            () -> EntityType.Builder.<NewBrood.Broodmother>of(NewBrood.Broodmother::new, MobCategory.MONSTER).sized(1.8F, 1.5F).clientTrackingRange(8).build("broodmother"));
    public static final DeferredItem<DeferredSpawnEggItem> BROODMOTHER_EGG = ITEMS.register("broodmother_spawn_egg",
            () -> new DeferredSpawnEggItem(BROODMOTHER, 0x7A3442, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Razorwing>> RAZORWING = ENTITIES.register("razorwing",
            () -> EntityType.Builder.<NewBrood.Razorwing>of(NewBrood.Razorwing::new, MobCategory.MONSTER).sized(1.1F, 0.8F).clientTrackingRange(8).build("razorwing"));
    public static final DeferredItem<DeferredSpawnEggItem> RAZORWING_EGG = ITEMS.register("razorwing_spawn_egg",
            () -> new DeferredSpawnEggItem(RAZORWING, 0x2E0D11, 0xD6C8A4, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Shieldback>> SHIELDBACK = ENTITIES.register("shieldback",
            () -> EntityType.Builder.<NewBrood.Shieldback>of(NewBrood.Shieldback::new, MobCategory.MONSTER).sized(1.4F, 1.5F).clientTrackingRange(8).build("shieldback"));
    public static final DeferredItem<DeferredSpawnEggItem> SHIELDBACK_EGG = ITEMS.register("shieldback_spawn_egg",
            () -> new DeferredSpawnEggItem(SHIELDBACK, 0x421622, 0x8E6064, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Ripper>> RIPPER = ENTITIES.register("ripper",
            () -> EntityType.Builder.<NewBrood.Ripper>of(NewBrood.Ripper::new, MobCategory.MONSTER).sized(0.6F, 0.5F).clientTrackingRange(8).build("ripper"));
    public static final DeferredItem<DeferredSpawnEggItem> RIPPER_EGG = ITEMS.register("ripper_spawn_egg",
            () -> new DeferredSpawnEggItem(RIPPER, 0x421622, 0xD6C8A4, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Leaper>> LEAPER = ENTITIES.register("leaper",
            () -> EntityType.Builder.<NewBrood.Leaper>of(NewBrood.Leaper::new, MobCategory.MONSTER).sized(0.9F, 1.8F).clientTrackingRange(8).build("leaper"));
    public static final DeferredItem<DeferredSpawnEggItem> LEAPER_EGG = ITEMS.register("leaper_spawn_egg",
            () -> new DeferredSpawnEggItem(LEAPER, 0x5A2430, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Gorehorn>> GOREHORN = ENTITIES.register("gorehorn",
            () -> EntityType.Builder.<NewBrood.Gorehorn>of(NewBrood.Gorehorn::new, MobCategory.MONSTER).sized(1.8F, 1.8F).clientTrackingRange(8).build("gorehorn"));
    public static final DeferredItem<DeferredSpawnEggItem> GOREHORN_EGG = ITEMS.register("gorehorn_spawn_egg",
            () -> new DeferredSpawnEggItem(GOREHORN, 0x2E0D11, 0xD6C8A4, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Bloater>> BLOATER = ENTITIES.register("bloater",
            () -> EntityType.Builder.<NewBrood.Bloater>of(NewBrood.Bloater::new, MobCategory.MONSTER).sized(1.2F, 1.3F).clientTrackingRange(8).build("bloater"));
    public static final DeferredItem<DeferredSpawnEggItem> BLOATER_EGG = ITEMS.register("bloater_spawn_egg",
            () -> new DeferredSpawnEggItem(BLOATER, 0x7A3442, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Tunnelmaw>> TUNNELMAW = ENTITIES.register("tunnelmaw",
            () -> EntityType.Builder.<NewBrood.Tunnelmaw>of(NewBrood.Tunnelmaw::new, MobCategory.MONSTER).sized(1.4F, 1.1F).clientTrackingRange(8).build("tunnelmaw"));
    public static final DeferredItem<DeferredSpawnEggItem> TUNNELMAW_EGG = ITEMS.register("tunnelmaw_spawn_egg",
            () -> new DeferredSpawnEggItem(TUNNELMAW, 0x421622, 0x22080A, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Overmind>> OVERMIND = ENTITIES.register("overmind",
            () -> EntityType.Builder.<NewBrood.Overmind>of(NewBrood.Overmind::new, MobCategory.MONSTER).sized(1.1F, 2.3F).clientTrackingRange(8).build("overmind"));
    public static final DeferredItem<DeferredSpawnEggItem> OVERMIND_EGG = ITEMS.register("overmind_spawn_egg",
            () -> new DeferredSpawnEggItem(OVERMIND, 0x8E6064, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.SporeDrifter>> SPORE_DRIFTER = ENTITIES.register("spore_drifter",
            () -> EntityType.Builder.<NewBrood.SporeDrifter>of(NewBrood.SporeDrifter::new, MobCategory.MONSTER).sized(0.9F, 1.3F).clientTrackingRange(8).build("spore_drifter"));
    public static final DeferredItem<DeferredSpawnEggItem> SPORE_DRIFTER_EGG = ITEMS.register("spore_drifter_spawn_egg",
            () -> new DeferredSpawnEggItem(SPORE_DRIFTER, 0x7A3442, 0xD6C8A4, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Broodtender>> BROODTENDER = ENTITIES.register("broodtender",
            () -> EntityType.Builder.<NewBrood.Broodtender>of(NewBrood.Broodtender::new, MobCategory.MONSTER).sized(1.1F, 1.1F).clientTrackingRange(8).build("broodtender"));
    public static final DeferredItem<DeferredSpawnEggItem> BROODTENDER_EGG = ITEMS.register("broodtender_spawn_egg",
            () -> new DeferredSpawnEggItem(BROODTENDER, 0x8E6064, 0x7A3442, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Snarer>> SNARER = ENTITIES.register("snarer",
            () -> EntityType.Builder.<NewBrood.Snarer>of(NewBrood.Snarer::new, MobCategory.MONSTER).sized(1.3F, 0.9F).clientTrackingRange(8).build("snarer"));
    public static final DeferredItem<DeferredSpawnEggItem> SNARER_EGG = ITEMS.register("snarer_spawn_egg",
            () -> new DeferredSpawnEggItem(SNARER, 0x421622, 0xC8C8C8, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<NewBrood.Spinecaster>> SPINECASTER = ENTITIES.register("spinecaster",
            () -> EntityType.Builder.<NewBrood.Spinecaster>of(NewBrood.Spinecaster::new, MobCategory.MONSTER).sized(1.6F, 1.5F).clientTrackingRange(8).build("spinecaster"));
    public static final DeferredItem<DeferredSpawnEggItem> SPINECASTER_EGG = ITEMS.register("spinecaster_spawn_egg",
            () -> new DeferredSpawnEggItem(SPINECASTER, 0x5A2430, 0xD6C8A4, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Skitterling>> SKITTERLING = ENTITIES.register("skitterling",
            () -> EntityType.Builder.of(Skitterling::new, MobCategory.MONSTER).sized(0.9F, 0.7F).clientTrackingRange(8).build("skitterling"));
    public static final DeferredHolder<EntityType<?>, EntityType<Reaver>> REAVER = ENTITIES.register("reaver",
            () -> EntityType.Builder.of(Reaver::new, MobCategory.MONSTER).sized(0.9F, 1.9F).clientTrackingRange(8).build("reaver"));
    public static final DeferredHolder<EntityType<?>, EntityType<Broodheart>> BROODHEART = ENTITIES.register("broodheart",
            () -> EntityType.Builder.of(Broodheart::new, MobCategory.MONSTER).sized(1.8F, 1.6F).clientTrackingRange(10).build("broodheart"));
    public static final DeferredHolder<EntityType<?>, EntityType<DropPod>> DROP_POD = ENTITIES.register("drop_pod",
            () -> EntityType.Builder.<DropPod>of(DropPod::new, MobCategory.MISC).sized(1.2F, 2.2F).clientTrackingRange(12).updateInterval(1).build("drop_pod"));

    public static final DeferredHolder<EntityType<?>, EntityType<Spitter>> SPITTER = ENTITIES.register("spitter",
            () -> EntityType.Builder.of(Spitter::new, MobCategory.MONSTER).sized(1.1F, 1.3F).clientTrackingRange(8).build("spitter"));
    public static final DeferredHolder<EntityType<?>, EntityType<Bulwark>> BULWARK = ENTITIES.register("bulwark",
            () -> EntityType.Builder.of(Bulwark::new, MobCategory.MONSTER).sized(1.9F, 2.4F).clientTrackingRange(10).build("bulwark"));
    public static final DeferredHolder<EntityType<?>, EntityType<AcidGlob>> ACID_GLOB = ENTITIES.register("acid_glob",
            () -> EntityType.Builder.<AcidGlob>of(AcidGlob::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(6).updateInterval(2).build("acid_glob"));

    public static final DeferredHolder<EntityType<?>, EntityType<Gloomwing>> GLOOMWING = ENTITIES.register("gloomwing",
            () -> EntityType.Builder.of(Gloomwing::new, MobCategory.MONSTER).sized(1.0F, 0.8F).clientTrackingRange(8).build("gloomwing"));
    public static final DeferredItem<DeferredSpawnEggItem> GLOOMWING_EGG = ITEMS.register("gloomwing_spawn_egg",
            () -> new DeferredSpawnEggItem(GLOOMWING, 0x5A2430, 0x8E6064, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Colossus>> COLOSSUS = ENTITIES.register("colossus",
            () -> EntityType.Builder.of(Colossus::new, MobCategory.MONSTER).sized(3.2F, 5.2F).clientTrackingRange(12).build("colossus"));
    public static final DeferredItem<DeferredSpawnEggItem> COLOSSUS_EGG = ITEMS.register("colossus_spawn_egg",
            () -> new DeferredSpawnEggItem(COLOSSUS, 0x1A060C, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Sunderwyrm>> SUNDERWYRM = ENTITIES.register("sunderwyrm",
            () -> EntityType.Builder.of(Sunderwyrm::new, MobCategory.MONSTER).sized(3.0F, 6.0F).clientTrackingRange(12).build("sunderwyrm"));
    public static final DeferredItem<DeferredSpawnEggItem> SUNDERWYRM_EGG = ITEMS.register("sunderwyrm_spawn_egg",
            () -> new DeferredSpawnEggItem(SUNDERWYRM, 0x2A0E16, 0x8E6064, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Mawlock>> MAWLOCK = ENTITIES.register("mawlock",
            () -> EntityType.Builder.of(Mawlock::new, MobCategory.MONSTER).sized(5.0F, 5.5F).clientTrackingRange(12).build("mawlock"));
    public static final DeferredItem<DeferredSpawnEggItem> MAWLOCK_EGG = ITEMS.register("mawlock_spawn_egg",
            () -> new DeferredSpawnEggItem(MAWLOCK, 0x3C3C42, 0x641C20, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> SPITTER_EGG = ITEMS.register("spitter_spawn_egg",
            () -> new DeferredSpawnEggItem(SPITTER, 0x8E6064, 0xAAFF3C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BULWARK_EGG = ITEMS.register("bulwark_spawn_egg",
            () -> new DeferredSpawnEggItem(BULWARK, 0x2A0E16, 0xD6C8A4, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SKITTERLING_EGG = ITEMS.register("skitterling_spawn_egg",
            () -> new DeferredSpawnEggItem(SKITTERLING, 0x421622, 0xAAFF3C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> REAVER_EGG = ITEMS.register("reaver_spawn_egg",
            () -> new DeferredSpawnEggItem(REAVER, 0x421622, 0xD6C8A4, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BROODHEART_EGG = ITEMS.register("broodheart_spawn_egg",
            () -> new DeferredSpawnEggItem(BROODHEART, 0x7A3442, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Infiltrator>> INFILTRATOR = ENTITIES.register("infiltrator",
            () -> EntityType.Builder.<Infiltrator>of(Infiltrator::new, MobCategory.MONSTER).sized(0.9F, 1.7F).clientTrackingRange(10).build("infiltrator"));
    public static final DeferredItem<DeferredSpawnEggItem> INFILTRATOR_EGG = ITEMS.register("infiltrator_spawn_egg",
            () -> new DeferredSpawnEggItem(INFILTRATOR, 0x421622, 0xA47E96, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<Veilstalker>> VEILSTALKER = ENTITIES.register("veilstalker",
            () -> EntityType.Builder.<Veilstalker>of(Veilstalker::new, MobCategory.MONSTER).sized(0.9F, 2.6F).clientTrackingRange(12).build("veilstalker"));
    public static final DeferredItem<DeferredSpawnEggItem> VEILSTALKER_EGG = ITEMS.register("veilstalker_spawn_egg",
            () -> new DeferredSpawnEggItem(VEILSTALKER, 0x2A0E16, 0xAAFF3C, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<GenestealerHybrid>> HYBRID_VILLAGER = ENTITIES.register("hybrid_villager",
            () -> EntityType.Builder.<GenestealerHybrid>of(GenestealerHybrid::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("hybrid_villager"));
    public static final DeferredItem<DeferredSpawnEggItem> HYBRID_VILLAGER_EGG = ITEMS.register("hybrid_villager_spawn_egg",
            () -> new DeferredSpawnEggItem(HYBRID_VILLAGER, 0x684832, 0xA47E96, new Item.Properties()));

    public static final DeferredHolder<EntityType<?>, EntityType<GenestealerHybrid>> HYBRID_PILLAGER = ENTITIES.register("hybrid_pillager",
            () -> EntityType.Builder.<GenestealerHybrid>of(GenestealerHybrid::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("hybrid_pillager"));
    public static final DeferredItem<DeferredSpawnEggItem> HYBRID_PILLAGER_EGG = ITEMS.register("hybrid_pillager_spawn_egg",
            () -> new DeferredSpawnEggItem(HYBRID_PILLAGER, 0x484C54, 0xA47E96, new Item.Properties()));
}
