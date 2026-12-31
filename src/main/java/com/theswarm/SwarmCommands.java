package com.theswarm;

import com.mojang.brigadier.arguments.IntegerArgumentType;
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
                    InvasionManager.setPhase(level, data, InvasionData.CALM);
                    // push the next arrival out so it does not restart at once
                    data.nextTime = level.getGameTime() + SwarmConfig.REPRIEVE_DAYS.get() * 24000L;
                    say(c.getSource(), "Invasion stopped.");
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
                            + d.podsLaunched + "/" + InvasionManager.podsThisWave(d) + ", Broodhearts alive: " + d.hearts.size());
                    return 1;
                })));
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
