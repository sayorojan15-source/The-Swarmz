package com.theswarm;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerBossEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A bar across the top of the screen showing how the invasion stands. */
public final class InvasionBar {
    private InvasionBar() {}

    private static final ServerBossEvent BAR = new ServerBossEvent(Component.literal("The Great Devourer"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 20 != 7) return;
        InvasionData data = InvasionData.get(level);
        boolean shown = data.phase == InvasionData.OMEN || data.phase == InvasionData.INVASION;
        List<ServerPlayer> here = level.players();
        // drops players who left, changed dimension or respawned
        for (ServerPlayer player : List.copyOf(BAR.getPlayers())) {
            if (!shown || !here.contains(player)) BAR.removePlayer(player);
        }
        if (!shown) return;
        if (data.phase == InvasionData.OMEN) {
            BAR.setName(Component.literal("Something is approaching..."));
            BAR.setProgress(Mth.clamp((data.nextTime - level.getGameTime()) / 1200.0F, 0, 1));
        } else {
            int pods = InvasionManager.podsThisWave(data);
            BAR.setName(Component.literal("Wave " + (data.wave + 1) + "  |  Pods " + data.podsLaunched + "/" + pods
                    + "  |  Broodhearts " + data.hearts.size() + "  |  Ships destroyed " + data.shipsDown + "/"
                    + InvasionManager.MAX_SHIPS));
            // the bar is what is left of the fleet as a whole
            BAR.setProgress(Mth.clamp(1 - data.shipsDown / (float) InvasionManager.MAX_SHIPS, 0, 1));
        }
        here.forEach(BAR::addPlayer);
    }
}
