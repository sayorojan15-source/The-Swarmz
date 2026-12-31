package com.theswarm;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SwarmConfig {
    private SwarmConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue FIRST_DAY_MIN, FIRST_DAY_MAX, POD_INTERVAL, FIRST_WAVE_PODS, REPRIEVE_DAYS;
    public static final ModConfigSpec.BooleanValue INFECT_EVERYTHING, BULWARK_BREAKS_BLOCKS;
    public static final ModConfigSpec.IntValue MAX_CREATURES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FIRST_DAY_MIN = b.comment("Earliest day the fleet can arrive").defineInRange("firstDayMin", 5, 0, 1000);
        FIRST_DAY_MAX = b.comment("Latest day the fleet can arrive").defineInRange("firstDayMax", 15, 0, 1000);
        POD_INTERVAL = b.comment("Ticks between drop pods").defineInRange("podIntervalTicks", 300, 40, 24000);
        FIRST_WAVE_PODS = b.comment("Pods in the first wave; each later wave adds 3").defineInRange("firstWavePods", 9, 1, 100);
        REPRIEVE_DAYS = b.comment("Quiet days after you beat a wave").defineInRange("reprieveDays", 10, 1, 1000);
        INFECT_EVERYTHING = b.comment("false: only natural block types are infected. true: any breakable solid block")
                .define("infectEverything", false);
        BULWARK_BREAKS_BLOCKS = b.comment("Bulwarks smash weak blocks in their way (also needs the mobGriefing game rule)")
                .define("bulwarkBreaksBlocks", true);
        MAX_CREATURES = b.comment("Nests stop hatching above this many loaded creatures (lower it if you lag)")
                .defineInRange("maxCreatures", 70, 10, 500);
        SPEC = b.build();
    }
}
