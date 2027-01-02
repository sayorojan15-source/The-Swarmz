package com.theswarm.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The shared mind. Creatures hunting the same player form one horde: it gathers out of reach,
 * then attacks all at once with every strain in its own place.
 */
public final class HordeDirector {
    private HordeDirector() {}

    private static final double JOIN_RANGE = 96;
    private static final double RALLY_DISTANCE = 26;
    private static final int MIN_HORDE = 5;
    private static final int MUSTER_LIMIT = 500;   // ticks
    private static final int ASSAULT_LIMIT = 900;

    private static final class Horde {
        boolean assaulting;
        long since = -1;
        double bearing;
        Vec3 rally;
    }

    private static final Map<UUID, Horde> HORDES = new HashMap<>();

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 10 != 3) return;
        List<ServerPlayer> players = level.players().stream()
                .filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()).toList();
        if (players.isEmpty()) {
            HORDES.clear();
            return;
        }
        Map<ServerPlayer, List<SwarmMob>> members = new HashMap<>();
        for (SwarmMob mob : level.getEntities(EntityTypeTest.forClass(SwarmMob.class), Entity::isAlive)) {
            if (!follows(mob)) continue;
            ServerPlayer nearest = null;
            double best = JOIN_RANGE * JOIN_RANGE;
            for (ServerPlayer player : players) {
                double d = mob.distanceToSqr(player);
                if (d < best) {
                    best = d;
                    nearest = player;
                }
            }
            if (nearest != null) members.computeIfAbsent(nearest, p -> new ArrayList<>()).add(mob);
        }
        HORDES.keySet().removeIf(id -> members.keySet().stream().noneMatch(p -> p.getUUID().equals(id)));
        members.forEach((player, mobs) -> command(level, player,
                HORDES.computeIfAbsent(player.getUUID(), id -> new Horde()), mobs));
    }

    /** Titans and the advance scouts act on their own. */
    private static boolean follows(SwarmMob mob) {
        return !(mob instanceof Mawlock || mob instanceof Sunderwyrm || mob instanceof Colossus
                || mob instanceof Veilstalker || mob instanceof Infiltrator);
    }

    private static void command(ServerLevel level, ServerPlayer player, Horde horde, List<SwarmMob> mobs) {
        long now = level.getGameTime();
        Vec3 prey = player.position();
        boolean hidden = player.getY() < surface(level, prey.x, prey.z) - 8;
        if (horde.since < 0) begin(level, player, horde, mobs, now);

        if (!horde.assaulting) {
            long gathered = mobs.stream().filter(m -> m.position().distanceToSqr(horde.rally) < 12 * 12).count();
            boolean provoked = mobs.stream().anyMatch(m -> m.getLastHurtByMob() == player || m.distanceToSqr(player) < 14 * 14);
            if (provoked || hidden || now - horde.since > MUSTER_LIMIT
                    || (mobs.size() >= MIN_HORDE && gathered >= Math.max(MIN_HORDE, mobs.size() * 0.65))) {
                horde.assaulting = true;
                horde.since = now;
                if (mobs.size() >= MIN_HORDE) {
                    player.displayClientMessage(Component.literal("The swarm surges!")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
                    player.playNotifySound(SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.6F);
                }
            }
        } else if (now - horde.since > ASSAULT_LIMIT
                && mobs.stream().noneMatch(m -> m.distanceToSqr(player) < 16 * 16)) {
            // the attack has stalled: fall back together and try from somewhere else
            begin(level, player, horde, mobs, now);
            horde.bearing += Math.PI * (0.5 + level.random.nextDouble());
            horde.rally = at(level, prey, horde.bearing, RALLY_DISTANCE);
        }

        // a stable order, so that nobody keeps swapping places
        mobs.sort(Comparator.comparingInt(Entity::getId));
        int place = 0;
        for (SwarmMob mob : mobs) {
            // one pair of eyes is enough for the whole horde
            if (mob.getTarget() == null || (mob.getTarget() != player && mob.distanceToSqr(mob.getTarget()) > 36)) {
                mob.setTarget(player);
            }
            int slot = place++;
            if (horde.assaulting) {
                assault(level, mob, player, horde, slot);
            } else {
                double angle = slot * 2.4;
                double spread = 1.5 + Math.sqrt(slot) * 1.5;
                Vec3 spot = horde.rally.add(Math.cos(angle) * spread, 0, Math.sin(angle) * spread);
                mob.order(spot, 1.15, true);
            }
        }
    }

    private static void begin(ServerLevel level, ServerPlayer player, Horde horde, List<SwarmMob> mobs, long now) {
        Vec3 centre = Vec3.ZERO;
        for (SwarmMob mob : mobs) centre = centre.add(mob.position());
        centre = centre.scale(1.0 / mobs.size());
        horde.assaulting = false;
        horde.since = now;
        // gather on the side most of them are already coming from
        horde.bearing = Math.atan2(centre.z - player.getZ(), centre.x - player.getX());
        horde.rally = at(level, player.position(), horde.bearing, RALLY_DISTANCE);
    }

    private static void assault(ServerLevel level, SwarmMob mob, ServerPlayer player, Horde horde, int slot) {
        Vec3 prey = player.position();
        double distance = mob.distanceTo(player);
        double side = slot % 2 == 0 ? 1 : -1;
        double fan = side * ((slot / 2) % 5) * 0.28;
        if (mob instanceof NewBrood.Harrower || mob instanceof NewBrood.Needlewing) {
            // flyers fight their own way once they are close
            mob.order(distance > 18 ? at(level, prey, horde.bearing + fan, 8) : null, 1.2, false);
        } else if (mob instanceof NewBrood.Lasher) {
            // holds at tongue's length
            mob.order(distance > 13 ? at(level, prey, horde.bearing + fan, 10) : null, 1.15, false);
        } else if (mob instanceof Spitter) {
            // artillery holds a line behind the front
            if (distance > 18 || !mob.getSensing().hasLineOfSight(player)) {
                mob.order(at(level, prey, horde.bearing + fan, 14), 1.1, false);
            } else {
                mob.order(null, 0, false);
            }
        } else if (mob instanceof NewBrood.Broodtender || mob instanceof NewBrood.Overmind
                || mob instanceof NewBrood.Broodmother || mob instanceof NewBrood.Howler) {
            mob.order(distance > 20 ? at(level, prey, horde.bearing + fan, 17) : null, 1.0, false);
        } else if (mob instanceof Skitterling || mob instanceof Reaver || mob instanceof NewBrood.Ripper
                || mob instanceof NewBrood.Leaper) {
            // the quick ones swing wide and come in from the sides
            mob.order(distance > 12 ? at(level, prey, horde.bearing + side * (1.7 + (slot % 3) * 0.4), 9) : null, 1.35, false);
        } else {
            // everything else forms the ring
            mob.order(distance > 7 ? at(level, prey, horde.bearing + fan * 1.6, 3) : null, 1.2, false);
        }
    }

    private static Vec3 at(ServerLevel level, Vec3 prey, double angle, double radius) {
        double x = prey.x + Math.cos(angle) * radius;
        double z = prey.z + Math.sin(angle) * radius;
        double ground = surface(level, x, z);
        // below ground, or under a roof, aim at the prey's own height instead
        double y = prey.y < ground - 6 ? prey.y : ground;
        return new Vec3(x, y, z);
    }

    private static int surface(ServerLevel level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
    }
}
