package com.theswarm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class InvasionData extends SavedData {
    public static final int CALM = 0, OMEN = 1, INVASION = 2, REPRIEVE = 3;

    public int phase = CALM;
    public int wave = 0;
    // the shape of the wave in progress
    public int doctrine = -1;
    public int lastDoctrine = -1;
    public int surge;
    public int defenders = 1;
    public long lullUntil;
    public long lullStart;
    public double surgeAngle;
    /** Ships shot down by sky lances; bringing down a whole fleet wins. */
    public int shipsDown;
    public long lanceReady;
    public int podsLaunched = 0;
    /** Game time of the next phase change or pod launch. -1 = not yet rolled. */
    public long nextTime = -1;
    public final Set<UUID> pods = new HashSet<>();
    public final Set<UUID> hearts = new HashSet<>();

    // the advance scouts
    public boolean scoutsSent;
    public boolean cultAwake;
    public boolean infiltratorAway;
    public UUID infiltrator;
    public UUID stalker;
    public BlockPos village;
    public BlockPos base;
    public long villageArrival;
    public long cultStart;
    public int converted;
    public int baseVisits;
    public int stalkerMissing;
    public final Map<Long, Integer> visits = new HashMap<>();
    public final List<BlockPos> weakPoints = new ArrayList<>();

    public static InvasionData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(InvasionData::new, InvasionData::load, null), "theswarm_invasion");
    }

    private static InvasionData load(CompoundTag tag, HolderLookup.Provider registries) {
        InvasionData d = new InvasionData();
        d.phase = tag.getInt("phase");
        d.wave = tag.getInt("wave");
        d.doctrine = tag.contains("doctrine") ? tag.getInt("doctrine") : -1;
        d.lastDoctrine = tag.contains("lastDoctrine") ? tag.getInt("lastDoctrine") : -1;
        d.surge = tag.getInt("surge");
        d.defenders = Math.max(1, tag.getInt("defenders"));
        d.lullUntil = tag.getLong("lullUntil");
        d.lullStart = tag.getLong("lullStart");
        d.surgeAngle = tag.getDouble("surgeAngle");
        d.shipsDown = tag.getInt("shipsDown");
        d.lanceReady = tag.getLong("lanceReady");
        d.podsLaunched = tag.getInt("podsLaunched");
        d.nextTime = tag.getLong("nextTime");
        for (Tag t : tag.getList("pods", Tag.TAG_INT_ARRAY)) d.pods.add(NbtUtils.loadUUID(t));
        for (Tag t : tag.getList("hearts", Tag.TAG_INT_ARRAY)) d.hearts.add(NbtUtils.loadUUID(t));
        d.scoutsSent = tag.getBoolean("scoutsSent");
        d.cultAwake = tag.getBoolean("cultAwake");
        d.infiltratorAway = tag.getBoolean("infiltratorAway");
        if (tag.hasUUID("infiltrator")) d.infiltrator = tag.getUUID("infiltrator");
        if (tag.hasUUID("stalker")) d.stalker = tag.getUUID("stalker");
        if (tag.contains("village")) d.village = BlockPos.of(tag.getLong("village"));
        if (tag.contains("base")) d.base = BlockPos.of(tag.getLong("base"));
        d.villageArrival = tag.getLong("villageArrival");
        d.cultStart = tag.getLong("cultStart");
        d.converted = tag.getInt("converted");
        d.baseVisits = tag.getInt("baseVisits");
        long[] cells = tag.getLongArray("visitCells");
        int[] counts = tag.getIntArray("visitCounts");
        for (int i = 0; i < Math.min(cells.length, counts.length); i++) d.visits.put(cells[i], counts[i]);
        for (long point : tag.getLongArray("weakPoints")) d.weakPoints.add(BlockPos.of(point));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("phase", phase);
        tag.putInt("wave", wave);
        tag.putInt("doctrine", doctrine);
        tag.putInt("lastDoctrine", lastDoctrine);
        tag.putInt("surge", surge);
        tag.putInt("defenders", defenders);
        tag.putLong("lullUntil", lullUntil);
        tag.putLong("lullStart", lullStart);
        tag.putDouble("surgeAngle", surgeAngle);
        tag.putInt("shipsDown", shipsDown);
        tag.putLong("lanceReady", lanceReady);
        tag.putInt("podsLaunched", podsLaunched);
        tag.putLong("nextTime", nextTime);
        ListTag p = new ListTag();
        pods.forEach(u -> p.add(NbtUtils.createUUID(u)));
        tag.put("pods", p);
        ListTag h = new ListTag();
        hearts.forEach(u -> h.add(NbtUtils.createUUID(u)));
        tag.put("hearts", h);
        tag.putBoolean("scoutsSent", scoutsSent);
        tag.putBoolean("cultAwake", cultAwake);
        tag.putBoolean("infiltratorAway", infiltratorAway);
        if (infiltrator != null) tag.putUUID("infiltrator", infiltrator);
        if (stalker != null) tag.putUUID("stalker", stalker);
        if (village != null) tag.putLong("village", village.asLong());
        if (base != null) tag.putLong("base", base.asLong());
        tag.putLong("villageArrival", villageArrival);
        tag.putLong("cultStart", cultStart);
        tag.putInt("converted", converted);
        tag.putInt("baseVisits", baseVisits);
        tag.putLongArray("visitCells", visits.keySet().stream().mapToLong(Long::longValue).toArray());
        tag.putIntArray("visitCounts", visits.values().stream().mapToInt(Integer::intValue).toArray());
        tag.putLongArray("weakPoints", weakPoints.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }
}
