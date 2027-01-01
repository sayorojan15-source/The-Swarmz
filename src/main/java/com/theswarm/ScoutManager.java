package com.theswarm;

import com.theswarm.entity.DropPod;
import com.theswarm.entity.GenestealerHybrid;
import com.theswarm.entity.Infiltrator;
import com.theswarm.entity.Veilstalker;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Runs everything the fleet does before it arrives: the asteroid, the brood cult and the stalker's spying. */
public final class ScoutManager {
    private ScoutManager() {}

    /** How long before the fleet the asteroid falls: five days. */
    public static final long LEAD = 5 * 24000L;
    /** Data wave 3 is the fourth wave. */
    private static final int CULT_WAVE = 3;
    private static final String HYBRID = "theswarm_hybrid";
    private static final int MAX_WEAK_POINTS = 24;

    public static boolean isHybrid(Entity entity) {
        return entity.getPersistentData().getBoolean(HYBRID);
    }

    /** Only villagers and pillagers can be taken, and never children. */
    public static boolean canAssimilate(Entity entity) {
        if (isHybrid(entity) || !entity.isAlive()) return false;
        if (entity instanceof Villager villager) return !villager.isBaby();
        return entity instanceof Pillager;
    }

    public static void assimilate(Mob victim) {
        victim.getPersistentData().putBoolean(HYBRID, true);
        victim.setPersistenceRequired();
    }

    /** Called once a second from the invasion tick. */
    public static void tick(ServerLevel level, InvasionData data, long now) {
        if (!data.scoutsSent && data.phase == InvasionData.CALM && data.nextTime >= 0 && now >= data.nextTime - LEAD) {
            launchAsteroid(level, data);
        }
        if (!data.cultAwake && data.phase == InvasionData.INVASION && data.wave >= CULT_WAVE) wakeCult(level, data);

        // an infiltrator that left the loaded world reappears at its village once somebody is near
        if (data.infiltratorAway && now >= data.villageArrival && data.village != null
                && level.isPositionEntityTicking(data.village)) {
            Infiltrator infiltrator = Registry.INFILTRATOR.get().create(level);
            if (infiltrator != null) {
                place(level, infiltrator, data.village.getX(), data.village.getZ());
                infiltrator.setOfficial();
                if (level.addFreshEntity(infiltrator)) {
                    data.infiltrator = infiltrator.getUUID();
                    data.infiltratorAway = false;
                    data.setDirty();
                }
            }
        }
        followUpStalker(level, data);
    }

    /** The stalker shadows the players, so if it has been left behind it catches up. */
    private static void followUpStalker(ServerLevel level, InvasionData data) {
        if (data.stalker == null || data.phase == InvasionData.INVASION) return;
        if (level.getEntity(data.stalker) != null) {
            data.stalkerMissing = 0;
            return;
        }
        if (++data.stalkerMissing < 60) return;
        BlockPos pos = around(level, 40, 56);
        Veilstalker stalker = pos == null ? null : Registry.VEILSTALKER.get().create(level);
        if (stalker == null) return;
        place(level, stalker, pos.getX(), pos.getZ());
        stalker.setOfficial();
        if (level.addFreshEntity(stalker)) {
            data.stalker = stalker.getUUID();
            data.stalkerMissing = 0;
            data.setDirty();
        }
    }

    private static void place(ServerLevel level, Mob mob, int x, int z) {
        mob.moveTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5,
                level.random.nextFloat() * 360, 0);
    }

    /** A loaded spot between min and max blocks from a random player, or null. */
    private static BlockPos around(ServerLevel level, double min, double max) {
        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) return null;
        ServerPlayer player = players.get(level.random.nextInt(players.size()));
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            // come closer in if the far spots are not loaded
            double dist = (min + level.random.nextDouble() * (max - min)) * (attempt < 8 ? 1 : 0.6);
            BlockPos pos = BlockPos.containing(player.getX() + Math.cos(angle) * dist, player.getY(),
                    player.getZ() + Math.sin(angle) * dist);
            if (level.isPositionEntityTicking(pos)) return pos;
        }
        return null;
    }

    public static boolean launchAsteroid(ServerLevel level, InvasionData data) {
        BlockPos pos = around(level, 64, 100);
        DropPod pod = pos == null ? null : Registry.DROP_POD.get().create(level);
        if (pod == null) return false;
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        pod.moveTo(pos.getX() + 0.5, ground + 110, pos.getZ() + 0.5, 0, 0);
        pod.setAsteroid(true);
        if (!level.addFreshEntity(pod)) return false;
        data.scoutsSent = true;
        data.setDirty();
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.literal("A falling star burns across the sky...")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            player.playNotifySound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.AMBIENT, 1.0F, 0.5F);
        }
        return true;
    }

    /** The two passengers climb out of the crater. */
    public static void release(ServerLevel level, BlockPos crater) {
        InvasionData data = InvasionData.get(level);
        Infiltrator infiltrator = Registry.INFILTRATOR.get().create(level);
        if (infiltrator != null) {
            infiltrator.moveTo(crater.getX() + 1.5, crater.getY() + 1, crater.getZ() + 0.5, 0, 0);
            infiltrator.setOfficial();
            if (level.addFreshEntity(infiltrator)) data.infiltrator = infiltrator.getUUID();
        }
        Veilstalker stalker = Registry.VEILSTALKER.get().create(level);
        if (stalker != null) {
            stalker.moveTo(crater.getX() - 0.5, crater.getY() + 1, crater.getZ() + 0.5, 180, 0);
            stalker.setOfficial();
            if (level.addFreshEntity(stalker)) data.stalker = stalker.getUUID();
        }
        data.infiltratorAway = false;
        data.village = null;
        data.cultStart = level.getGameTime();
        data.converted = 0;
        data.setDirty();
    }

    public static void wakeCult(ServerLevel level, InvasionData data) {
        data.cultAwake = true;
        data.setDirty();
        if (data.converted > 0) {
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(Component.literal("Your neighbours are not who they were.")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                player.playNotifySound(SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.8F, 1.4F);
            }
        }
    }

    /** Hidden hybrids drop their disguise once the brood is awake. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.tickCount % 40 != 0) return;
        if (!(mob.level() instanceof ServerLevel level) || !isHybrid(mob) || !mob.isAlive()) return;
        if (!(mob instanceof Villager || mob instanceof Pillager)) return;
        if (!InvasionData.get(level).cultAwake || level.random.nextInt(3) != 0) return;
        EntityType<GenestealerHybrid> type = mob instanceof Pillager
                ? Registry.HYBRID_PILLAGER.get() : Registry.HYBRID_VILLAGER.get();
        VillagerData job = mob instanceof Villager villager ? villager.getVillagerData() : null;
        GenestealerHybrid hybrid = mob.convertTo(type, false);
        if (hybrid != null) {
            // keeps the clothes of its old life
            if (job != null) hybrid.setVillagerData(job);
            hybrid.setPersistenceRequired();
            level.playSound(null, hybrid.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 1.0F, 0.6F);
        }
    }

    /** What the stalker has learned: where a player spends time, their bed, and soft spots in the walls. */
    public static void observe(ServerLevel level, InvasionData data, ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) return;
        long cell = ((long) (player.getBlockX() >> 4) << 32) | ((player.getBlockZ() >> 4) & 0xFFFFFFFFL);
        int visits = data.visits.merge(cell, 1, Integer::sum);
        BlockPos bed = player.getRespawnDimension() == Level.OVERWORLD ? player.getRespawnPosition() : null;
        if (bed != null) {
            data.base = bed;
        } else if (visits > data.baseVisits) {
            data.baseVisits = visits;
            data.base = player.blockPosition();
        }
        data.setDirty();
    }

    /** Looks around the base for doors, glass, gates and hatches, one horizontal slice at a time. */
    public static void probeBase(ServerLevel level, InvasionData data, int slice) {
        if (data.base == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int y = data.base.getY() - 2 + slice;
        for (int x = -14; x <= 14; x++) {
            for (int z = -14; z <= 14; z++) {
                pos.set(data.base.getX() + x, y, data.base.getZ() + z);
                if (data.weakPoints.size() >= MAX_WEAK_POINTS || !level.isLoaded(pos)) continue;
                if (!isWeak(level.getBlockState(pos))) continue;
                // spread the points out so one big window does not fill the whole list
                if (data.weakPoints.stream().noneMatch(known -> known.distSqr(pos) < 9)) {
                    data.weakPoints.add(pos.immutable());
                    data.setDirty();
                }
            }
        }
    }

    public static boolean isWeak(BlockState state) {
        return state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
                || state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES);
    }

    /** A dead scout takes its secrets with it, unless the fleet is already here to hear them. */
    public static void stalkerDied(ServerLevel level, InvasionData data) {
        data.stalker = null;
        if (data.phase != InvasionData.INVASION) {
            data.base = null;
            data.baseVisits = 0;
            data.visits.clear();
            data.weakPoints.clear();
        }
        data.setDirty();
    }
}
