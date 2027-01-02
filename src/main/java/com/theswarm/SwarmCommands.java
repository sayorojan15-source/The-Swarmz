package com.theswarm;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.theswarm.entity.DropPod;
import net.minecraft.world.phys.Vec3;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class SwarmCommands {
    private SwarmCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("swarm")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    InvasionManager.startOmen(level, InvasionData.get(level));
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    InvasionData data = InvasionData.get(level);
                    data.pods.clear();
                    data.hearts.clear();
                    data.nextTime = -1;
                    data.wave = 0;
                    data.shipsDown = 0;
                    InvasionManager.setPhase(level, data, InvasionData.CALM);
                    // push the next arrival out so it does not restart at once
                    data.nextTime = level.getGameTime() + SwarmConfig.REPRIEVE_DAYS.get() * 24000L;
                    say(c.getSource(), "Invasion stopped.");
                    return 1;
                }))
                .then(Commands.literal("scouts").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    InvasionData data = InvasionData.get(level);
                    data.cultAwake = false;
                    if (!ScoutManager.launchAsteroid(level, data)) return 0;
                    say(c.getSource(), "Asteroid inbound.");
                    return 1;
                }))
                .then(Commands.literal("cult").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    ScoutManager.wakeCult(level, InvasionData.get(level));
                    say(c.getSource(), "The brood is awake.");
                    return 1;
                }))
                .then(Commands.literal("titan").executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    Vec3 at = c.getSource().getPosition();
                    DropPod pod = Registry.DROP_POD.get().create(level);
                    if (pod == null) return 0;
                    pod.moveTo(at.x + 20, at.y + 80, at.z, 0, 0);
                    pod.setTitan(true);
                    level.addFreshEntity(pod);
                    say(c.getSource(), "Titan pod inbound.");
                    return 1;
                }))
                .then(Commands.literal("wyrm").executes(c -> {
                    Vec3 at = c.getSource().getPosition();
                    if (!InvasionManager.summonWyrm(c.getSource().getLevel(), (int) Math.floor(at.x) + 20, (int) Math.floor(at.z))) return 0;
                    return 1;
                }))
                .then(Commands.literal("mawlock").executes(c -> {
                    Vec3 at = c.getSource().getPosition();
                    return InvasionManager.summonMawlock(c.getSource().getLevel(), (int) Math.floor(at.x) + 24, (int) Math.floor(at.z)) ? 1 : 0;
                }))
                .then(Commands.literal("brood").executes(c -> {
                    ServerLevel level = c.getSource().getLevel();
                    Vec3 at = c.getSource().getPosition();
                    int i = 0;
                    for (var type : java.util.List.of(Registry.HARROWER.get(), Registry.NEEDLEWING.get(), Registry.HOWLER.get(), Registry.LASHER.get(), Registry.CORRODER.get(), Registry.BROODMOTHER.get(), Registry.RAZORWING.get(), Registry.SHIELDBACK.get(), Registry.RIPPER.get(), Registry.LEAPER.get(), Registry.GOREHORN.get(), Registry.BLOATER.get(), Registry.TUNNELMAW.get(), Registry.OVERMIND.get(), Registry.SPORE_DRIFTER.get(), Registry.BROODTENDER.get(), Registry.SNARER.get(), Registry.SPINECASTER.get())) {
                        type.spawn(level, net.minecraft.core.BlockPos.containing(at.x + 10 + (i % 2) * 4, at.y + 1, at.z + (i - 5) * 2.5),
                                net.minecraft.world.entity.MobSpawnType.COMMAND);
                        i++;
                    }
                    return 1;
                }))
                .then(Commands.literal("wave").then(Commands.argument("number", IntegerArgumentType.integer(1, 20)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    InvasionData data = InvasionData.get(level);
                    data.wave = IntegerArgumentType.getInteger(c, "number") - 1;
                    InvasionManager.setPhase(level, data, data.phase);
                    say(c.getSource(), "Wave set to " + (data.wave + 1) + ".");
                    return 1;
                })))
                .then(Commands.literal("status").executes(c -> {
                    InvasionData d = InvasionData.get(c.getSource().getServer().overworld());
                    String[] names = {"calm", "omen", "invasion", "reprieve"};
                    say(c.getSource(), "Phase: " + names[d.phase] + ", wave " + (d.wave + 1) + ", pods "
                            + d.podsLaunched + "/" + InvasionManager.podsThisWave(d) + ", Broodhearts alive: " + d.hearts.size()
                            + ", brood hybrids: " + d.converted + (d.cultAwake ? " (awake)" : "")
                            + ", weak points found: " + d.weakPoints.size());
                    return 1;
                })));
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
