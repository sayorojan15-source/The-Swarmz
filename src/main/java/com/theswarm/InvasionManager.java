package com.theswarm;

import com.theswarm.entity.DropPod;
import com.theswarm.entity.Mawlock;
import com.theswarm.entity.Sunderwyrm;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class InvasionManager {
    private InvasionManager() {}

    private static final int OMEN_TICKS = 1200;

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 20 != 0 || level.getDifficulty() == Difficulty.PEACEFUL || level.players().isEmpty()) return;
        InvasionData data = InvasionData.get(level);
        long now = level.getGameTime();
        ScoutManager.tick(level, data, now);
        switch (data.phase) {
            case InvasionData.CALM -> {
                if (data.nextTime < 0) {
                    int min = Math.max(6, SwarmConfig.FIRST_DAY_MIN.get());
                    int max = Math.max(min, SwarmConfig.FIRST_DAY_MAX.get());
                    data.nextTime = min * 24000L + (long) (level.random.nextDouble() * ((max - min) * 24000L + 1));
                    data.setDirty();
                } else if (now >= data.nextTime) {
                    startOmen(level, data);
                }
            }
            case InvasionData.OMEN -> {
                if (now >= data.nextTime) {
                    data.podsLaunched = 0;
                    data.nextTime = now;
                    setPhase(level, data, InvasionData.INVASION);
                    announce(level, "The hive fleet is overhead. Pods incoming!", SoundEvents.ENDER_DRAGON_GROWL);
                } else if (now % 100 == 0) {
                    sound(level, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.6F);
                }
            }
            case InvasionData.INVASION -> tickInvasion(level, data, now);
            case InvasionData.REPRIEVE -> {
                if (now >= data.nextTime) startOmen(level, data);
            }
        }
    }

    public static final int MAX_SHIPS = 24;

    /** The fleet grows with every pod launched and every wave survived. */
    public static int shipCount(InvasionData data) {
        if (data.phase != InvasionData.INVASION) return 0;
        return Math.max(0, Math.min(MAX_SHIPS, 3 + data.wave * 5 + data.podsLaunched / 2) - data.shipsDown);
    }

    /** Called after a sky lance hits: the fleet shrinks, and once all of it is gone the war is won. */
    public static void shipsHit(ServerLevel level, InvasionData data) {
        if (data.shipsDown < MAX_SHIPS) {
            announce(level, "Hive ships destroyed: " + data.shipsDown + " of " + MAX_SHIPS, SoundEvents.ENDER_DRAGON_HURT);
            sync(level);
            return;
        }
        data.shipsDown = 0;
        data.wave = 0;
        data.pods.clear();
        data.hearts.clear();
        setPhase(level, data, REPRIEVE_PHASE);
        data.nextTime = level.getGameTime() + 40 * 24000L;
        announce(level, "THE HIVE FLEET IS BROKEN. The Overworld has won.", SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
    }

    private static final int REPRIEVE_PHASE = InvasionData.REPRIEVE;

    private static PhasePayload state(InvasionData data) {
        return new PhasePayload(data.phase, shipCount(data));
    }

    public static int podsThisWave(InvasionData data) {
        return SwarmConfig.FIRST_WAVE_PODS.get() + data.wave * 3;
    }

    private static void tickInvasion(ServerLevel level, InvasionData data, long now) {
        if (data.podsLaunched < podsThisWave(data)) {
            if (now >= data.nextTime && launchPod(level, data)) {
                data.nextTime = now + SwarmConfig.POD_INTERVAL.get();
                data.setDirty();
                sync(level);
            }
        } else if (data.pods.isEmpty() && data.hearts.isEmpty()) {
            data.wave++;
            data.nextTime = now + SwarmConfig.REPRIEVE_DAYS.get() * 24000L;
            setPhase(level, data, InvasionData.REPRIEVE);
            announce(level, "Every Broodheart is dead. The fleet withdraws... for now.", SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        }
    }

    private static boolean launchPod(ServerLevel level, InvasionData data) {
        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) return false;
        RandomSource random = level.random;
        ServerPlayer player = players.get(random.nextInt(players.size()));
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 32 + random.nextDouble() * 40;
            double cx = player.getX();
            double cz = player.getZ();
            if (data.base != null && data.podsLaunched % 2 == 1 && attempt < 4) {
                cx = data.base.getX();
                cz = data.base.getZ();
            }
            BlockPos pos = BlockPos.containing(cx + Math.cos(angle) * dist, 0, cz + Math.sin(angle) * dist);
            if (!level.isPositionEntityTicking(pos)) continue;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
            DropPod pod = Registry.DROP_POD.get().create(level);
            if (pod == null) return false;
            pod.moveTo(pos.getX() + 0.5, ground + 90, pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            // every third pod, starting with the first, carries a nest
            pod.setCarriesHeart(data.podsLaunched % 3 == 0);
            // from the third wave on, the final pod brings a titan
            pod.setTitan(data.wave >= 2 && data.podsLaunched == podsThisWave(data) - 1);
            if (!level.addFreshEntity(pod)) return false;
            data.pods.add(pod.getUUID());
            data.podsLaunched++;
            // from the fourth wave, a Sunderwyrm also tunnels in with the last pod
            if (data.wave >= 3 && data.podsLaunched == podsThisWave(data)) summonWyrm(level, pos.getX() + 8, pos.getZ() + 8);
            // and from the fifth wave, Mawlock walks in from behind it
            if (data.wave >= 4 && data.podsLaunched == podsThisWave(data)) summonMawlock(level, pos.getX() - 12, pos.getZ() - 12);
            data.setDirty();
            return true;
        }
        return false;
    }

    public static boolean summonWyrm(ServerLevel level, int x, int z) {
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return false;
        Sunderwyrm wyrm = Registry.SUNDERWYRM.get().create(level);
        if (wyrm == null) return false;
        wyrm.moveTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0, 0);
        wyrm.arrive();
        if (!level.addFreshEntity(wyrm)) return false;
        announce(level, "The ground is moving... a SUNDERWYRM is tunneling in!", SoundEvents.ENDER_DRAGON_GROWL);
        return true;
    }

    public static boolean summonMawlock(ServerLevel level, int x, int z) {
        if (!level.isPositionEntityTicking(new BlockPos(x, 0, z))) return false;
        Mawlock titan = Registry.MAWLOCK.get().create(level);
        if (titan == null) return false;
        titan.moveTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0, 0);
        if (!level.addFreshEntity(titan)) return false;
        announce(level, "The earth shakes. MAWLOCK has arrived.", SoundEvents.ENDER_DRAGON_GROWL);
        return true;
    }

    public static void startOmen(ServerLevel level, InvasionData data) {
        data.nextTime = level.getGameTime() + OMEN_TICKS;
        setPhase(level, data, InvasionData.OMEN);
        announce(level, "Something enormous is moving beyond the sky...", SoundEvents.ELDER_GUARDIAN_CURSE);
    }

    public static void setPhase(ServerLevel level, InvasionData data, int phase) {
        if (phase == InvasionData.INVASION && data.phase != InvasionData.INVASION) {
            announce(level, "THE OVERWORLD AGREEMENT: old enemies stand with you until the swarm is beaten.", SoundEvents.RAID_HORN.value());
        } else if (phase != InvasionData.INVASION && data.phase == InvasionData.INVASION) {
            announce(level, "The Overworld Agreement is over. The night is hostile again.", SoundEvents.BELL_BLOCK);
        }
        data.phase = phase;
        data.setDirty();
        sync(level.getServer().overworld());
    }

    private static void sync(ServerLevel overworld) {
        PacketDistributor.sendToPlayersInDimension(overworld, state(InvasionData.get(overworld)));
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) send(player);
    }

    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) send(player);
    }

    private static void send(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, state(InvasionData.get(player.serverLevel())));
    }

    private static void announce(ServerLevel level, String text, SoundEvent sound) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        sound(level, sound, 1.0F, 0.6F);
    }

    private static void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer player : level.players()) {
            player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
        }
    }
}
