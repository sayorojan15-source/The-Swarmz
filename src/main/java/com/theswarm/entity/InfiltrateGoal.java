package com.theswarm.entity;

import com.theswarm.InvasionData;
import com.theswarm.ScoutManager;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

/** Travel to a village, then take its people one at a time, slowly and unseen. */
public class InfiltrateGoal extends Goal {
    /** Ticks per conversion: four minutes. */
    private static final int INTERVAL = 4800;
    private static final int GRAB_TICKS = 60;
    private final Infiltrator mob;
    private Mob victim;
    private int grab;
    private int think;
    private long nextSearch;

    public InfiltrateGoal(Infiltrator mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && mob.level() instanceof ServerLevel level && !InvasionData.get(level).cultAwake;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        victim = null;
        grab = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) mob.level();
        InvasionData data = InvasionData.get(level);
        if (victim != null && grab > 0) {
            grab(level, data);
            return;
        }
        if (--think > 0) return;
        think = 10;

        // anyone within reach of the brood comes first
        boolean due = data.converted < (level.getGameTime() - data.cultStart) / INTERVAL + 1;
        List<Mob> near = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(40, 12, 40),
                ScoutManager::canAssimilate);
        Mob closest = null;
        for (Mob other : near) {
            if (closest == null || mob.distanceToSqr(other) < mob.distanceToSqr(closest)) closest = other;
        }
        if (closest != null) {
            if (!due || watched(level)) {
                // lurk at a distance until the time is right
                if (mob.distanceToSqr(closest) < 12 * 12) mob.getNavigation().stop();
                else mob.getNavigation().moveTo(closest, 0.7);
            } else if (mob.distanceToSqr(closest) < 2.5 * 2.5) {
                victim = closest;
                grab = GRAB_TICKS;
                mob.getNavigation().stop();
            } else {
                mob.getNavigation().moveTo(closest, 0.9);
            }
            return;
        }
        travel(level, data);
    }

    /** True if a player is close enough to notice what it is doing. */
    private boolean watched(ServerLevel level) {
        Player player = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 16, true);
        return player != null && player.hasLineOfSight(mob);
    }

    private void grab(ServerLevel level, InvasionData data) {
        if (!ScoutManager.canAssimilate(victim) || mob.distanceToSqr(victim) > 4 * 4 || watched(level)) {
            victim = null;
            grab = 0;
            return;
        }
        victim.getNavigation().stop();
        mob.getLookControl().setLookAt(victim, 30, 30);
        if (--grab == 0) {
            mob.animateAttack();
            ScoutManager.assimilate(victim);
            level.sendParticles(ParticleTypes.WITCH, victim.getX(), victim.getY() + 1.4, victim.getZ(), 4, 0.2, 0.2, 0.2, 0);
            data.converted++;
            data.setDirty();
            victim = null;
        }
    }

    private void travel(ServerLevel level, InvasionData data) {
        if (!mob.isOfficial()) return;
        if (data.village == null) {
            if (level.getGameTime() < nextSearch) return;
            nextSearch = level.getGameTime() + 6000;   // the structure search is expensive
            BlockPos found = level.findNearestMapStructure(StructureTags.VILLAGE, mob.blockPosition(), 64, false);
            if (found == null) return;
            data.village = found;
            data.setDirty();
        }
        double dx = data.village.getX() - mob.getX();
        double dz = data.village.getZ() - mob.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 32) return;
        if (level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 96, false) == null) {
            // nobody to see it: make the journey off-screen
            data.infiltratorAway = true;
            data.villageArrival = level.getGameTime() + (long) (d * 5);
            data.infiltrator = null;
            data.setDirty();
            mob.discard();
            return;
        }
        double x = mob.getX() + dx / d * 20;
        double z = mob.getZ() + dz / d * 20;
        double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        mob.getNavigation().moveTo(x, y, z, 0.9);
    }
}
