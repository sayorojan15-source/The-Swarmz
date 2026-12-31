package com.theswarm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class Infection {
    private Infection() {}

    public static final TagKey<Block> INFECTABLE =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "infectable"));

    public static boolean canConsume(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(Registry.HIVE_FLESH.get()) || state.hasBlockEntity()) return false;
        if (state.getDestroySpeed(level, pos) < 0) return false;
        if (SwarmConfig.INFECT_EVERYTHING.get()) return state.isSolidRender(level, pos);
        return state.is(INFECTABLE);
    }

    public static void infect(ServerLevel level, BlockPos pos) {
        if (canConsume(level, pos)) level.setBlockAndUpdate(pos, Registry.HIVE_FLESH.get().defaultBlockState());
    }
}
