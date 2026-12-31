package com.theswarm;

import com.theswarm.entity.AcidGlob;
import com.theswarm.entity.Broodheart;
import com.theswarm.entity.Bulwark;
import com.theswarm.entity.Colossus;
import com.theswarm.entity.DropPod;
import com.theswarm.entity.Gloomwing;
import com.theswarm.entity.Mawlock;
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
}
