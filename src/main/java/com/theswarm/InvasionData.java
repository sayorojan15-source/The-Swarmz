package com.theswarm;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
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
    public int podsLaunched = 0;
    /** Game time of the next phase change or pod launch. -1 = not yet rolled. */
    public long nextTime = -1;
    public final Set<UUID> pods = new HashSet<>();
    public final Set<UUID> hearts = new HashSet<>();

    public static InvasionData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(InvasionData::new, InvasionData::load, null), "theswarm_invasion");
    }

    private static InvasionData load(CompoundTag tag, HolderLookup.Provider registries) {
        InvasionData d = new InvasionData();
        d.phase = tag.getInt("phase");
        d.wave = tag.getInt("wave");
        d.podsLaunched = tag.getInt("podsLaunched");
        d.nextTime = tag.getLong("nextTime");
        for (Tag t : tag.getList("pods", Tag.TAG_INT_ARRAY)) d.pods.add(NbtUtils.loadUUID(t));
        for (Tag t : tag.getList("hearts", Tag.TAG_INT_ARRAY)) d.hearts.add(NbtUtils.loadUUID(t));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("phase", phase);
        tag.putInt("wave", wave);
        tag.putInt("podsLaunched", podsLaunched);
        tag.putLong("nextTime", nextTime);
        ListTag p = new ListTag();
        pods.forEach(u -> p.add(NbtUtils.createUUID(u)));
        tag.put("pods", p);
        ListTag h = new ListTag();
        hearts.forEach(u -> h.add(NbtUtils.createUUID(u)));
        tag.put("hearts", h);
        return tag;
    }
}
