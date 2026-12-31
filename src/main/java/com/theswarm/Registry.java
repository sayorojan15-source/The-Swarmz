package com.theswarm;

import com.theswarm.entity.Broodheart;
import com.theswarm.entity.DropPod;
import com.theswarm.entity.Reaver;
import com.theswarm.entity.Skitterling;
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

    public static final DeferredItem<DeferredSpawnEggItem> SKITTERLING_EGG = ITEMS.register("skitterling_spawn_egg",
            () -> new DeferredSpawnEggItem(SKITTERLING, 0x421622, 0xAAFF3C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> REAVER_EGG = ITEMS.register("reaver_spawn_egg",
            () -> new DeferredSpawnEggItem(REAVER, 0x421622, 0xD6C8A4, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BROODHEART_EGG = ITEMS.register("broodheart_spawn_egg",
            () -> new DeferredSpawnEggItem(BROODHEART, 0x7A3442, 0xAAFF3C, new Item.Properties()));
}
