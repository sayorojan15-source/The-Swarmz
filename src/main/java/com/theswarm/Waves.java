package com.theswarm;

import com.theswarm.entity.SwarmMob;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * A wave is a handful of surges, each dropping from one side in quick succession, with a breather in between.
 * Every wave after the first follows a doctrine that decides which strains the pods favour.
 */
public final class Waves {
    private Waves() {}

    /** Ticks between the pods of one surge. */
    private static final int SURGE_SPACING = 50;
    private static final int LULL = 900;
    private static final String[] NAMES = {"The First Tide", "The Devouring Tide", "Wings of Ruin", "Acid Storm",
            "Siege Brood", "Night Terrors"};
    private static final String[] WARNINGS = {"They are testing you.", "A carpet of teeth is on the way.",
            "Watch the sky.", "Keep your distance from the ground they poison.", "Your walls will not hold.",
            "Something out there is screaming."};
    private static final String[] COMPASS = {"east", "south-east", "south", "south-west", "west", "north-west",
            "north", "north-east"};

    static void reset(InvasionData data) {
        data.doctrine = -1;
        data.surge = 0;
        data.lullUntil = 0;
    }

    public static int surges(InvasionData data) {
        return Math.min(4, 2 + data.wave / 2);
    }

    public static String name(InvasionData data) {
        return data.doctrine < 0 ? "" : NAMES[data.doctrine];
    }

    /** How many pods will have fallen by the end of the current surge. */
    private static int surgeEnd(InvasionData data) {
        return (int) Math.ceil(InvasionManager.podsThisWave(data) * (data.surge + 1) / (double) surges(data));
    }

    static void tick(ServerLevel level, InvasionData data, long now) {
        if (data.doctrine < 0) begin(level, data);
        if (data.lullUntil > 0) {
            // the next surge comes early if the last one has already been cut down
            boolean cleared = now - data.lullStart > 200 && living(level) <= 4;
            if (now < data.lullUntil && !cleared) return;
            data.lullUntil = 0;
            data.surge++;
            warn(level, data);
        }
        if (data.podsLaunched < InvasionManager.podsThisWave(data)) {
            if (now >= data.nextTime && InvasionManager.launchPod(level, data)) {
                data.nextTime = now + Math.min(SURGE_SPACING, SwarmConfig.POD_INTERVAL.get());
                if (data.surge < surges(data) - 1 && data.podsLaunched >= surgeEnd(data)) {
                    data.lullStart = now;
                    data.lullUntil = now + LULL;
                    say(level, "The sky goes quiet. Rearm while you can.", ChatFormatting.GRAY);
                }
                data.setDirty();
                InvasionManager.sync(level);
            }
        } else if (data.pods.isEmpty() && data.hearts.isEmpty()) {
            win(level, data, now);
        }
    }

    private static void begin(ServerLevel level, InvasionData data) {
        RandomSource random = level.random;
        data.defenders = (int) Math.max(1, level.players().stream().filter(p -> !p.isSpectator()).count());
        if (data.wave == 0) {
            data.doctrine = 0;
        } else {
            data.doctrine = 1 + random.nextInt(NAMES.length - 1);
            if (data.doctrine == data.lastDoctrine) data.doctrine = 1 + data.doctrine % (NAMES.length - 1);
        }
        data.lastDoctrine = data.doctrine;
        data.surge = 0;
        data.lullUntil = 0;
        data.setDirty();
        InvasionManager.announce(level, "Wave " + (data.wave + 1) + ": " + NAMES[data.doctrine] + ". " + WARNINGS[data.doctrine],
                SoundEvents.ENDER_DRAGON_GROWL);
        warn(level, data);
    }

    /** Picks the side the next surge lands on and tells everyone. */
    private static void warn(ServerLevel level, InvasionData data) {
        data.surgeAngle = level.random.nextDouble() * Math.PI * 2;
        data.setDirty();
        int point = (int) Math.round(data.surgeAngle / (Math.PI / 4)) % 8;
        boolean last = data.surge == surges(data) - 1;
        String text = (last ? "FINAL SURGE" : "Surge " + (data.surge + 1) + " of " + surges(data)) + " - from the " + COMPASS[point];
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 16.0F, last ? 0.6F : 0.9F);
        }
    }

    private static void win(ServerLevel level, InvasionData data, long now) {
        int cores = 2 + data.wave;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            player.giveExperienceLevels(Math.min(10, 2 + data.wave));
            ItemStack spoils = new ItemStack(Arsenal.BIO_CORE.get(), cores);
            if (!player.getInventory().add(spoils)) player.drop(spoils, false);
        }
        data.wave++;
        reset(data);
        data.nextTime = now + SwarmConfig.REPRIEVE_DAYS.get() * 24000L;
        InvasionManager.setPhase(level, data, InvasionData.REPRIEVE);
        InvasionManager.announce(level, "Wave survived. You salvage " + cores + " bio cores. The fleet withdraws... for now.",
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
    }

    private static int living(ServerLevel level) {
        return level.getEntities(EntityTypeTest.forClass(SwarmMob.class), Entity::isAlive).size();
    }

    private static void say(ServerLevel level, String text, ChatFormatting colour) {
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(Component.literal(text).withStyle(colour, ChatFormatting.ITALIC));
        }
    }

    /** The doctrine's own creatures, on top of what every pod carries. */
    public static void reinforce(ServerLevel level, BlockPos at, InvasionData data) {
        if (data.doctrine <= 0 || living(level) >= SwarmConfig.MAX_CREATURES.get()) return;
        int wave = data.wave;
        List<EntityType<? extends Mob>> pool = new ArrayList<>();
        switch (data.doctrine) {
            case 1 -> {
                pool.add(Registry.RIPPER.get());
                pool.add(Registry.SKITTERLING.get());
                pool.add(Registry.LEAPER.get());
            }
            case 2 -> {
                pool.add(Registry.GLOOMWING.get());
                pool.add(Registry.NEEDLEWING.get());
                if (wave >= 2) pool.add(Registry.RAZORWING.get());
                if (wave >= 3) pool.add(Registry.HARROWER.get());
            }
            case 3 -> {
                pool.add(Registry.SPITTER.get());
                pool.add(Registry.CORRODER.get());
                if (wave >= 2) pool.add(Registry.BLOATER.get());
                if (wave >= 3) pool.add(Registry.SPINECASTER.get());
            }
            case 4 -> {
                pool.add(Registry.BULWARK.get());
                if (wave >= 2) pool.add(Registry.SHIELDBACK.get());
                if (wave >= 3) {
                    pool.add(Registry.GOREHORN.get());
                    pool.add(Registry.TUNNELMAW.get());
                }
            }
            default -> {
                pool.add(Registry.LEAPER.get());
                if (wave >= 2) {
                    pool.add(Registry.LASHER.get());
                    pool.add(Registry.SNARER.get());
                }
                if (wave >= 3) pool.add(Registry.HOWLER.get());
                if (wave >= 4) pool.add(Registry.OVERMIND.get());
            }
        }
        EntityType<? extends Mob> type = pool.get(level.random.nextInt(pool.size()));
        int count = data.doctrine == 1 ? 3 : data.doctrine == 4 ? 1 : 2;
        for (int i = 0; i < count; i++) type.spawn(level, at.above(), MobSpawnType.EVENT);
    }
}
