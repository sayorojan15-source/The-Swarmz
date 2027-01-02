package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Walks to wherever the horde has told this creature to be, finding a way round when the direct one fails. */
public class HordeGoal extends Goal {
    private static final double HOP = 18;
    private final SwarmMob mob;
    private int repath;

    public HordeGoal(SwarmMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Vec3 order = mob.order();
        return order != null && mob.position().distanceToSqr(order) > 4;
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 order = mob.order();
        if (order == null || (--repath > 0 && !mob.getNavigation().isDone())) return;
        // staggered, so a large horde does not search for paths all on one tick
        repath = 15 + mob.getRandom().nextInt(15);
        PathNavigation navigation = mob.getNavigation();
        Vec3 to = order.subtract(mob.position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        Vec3 next = flat <= HOP ? order : mob.position().add(to.x / flat * HOP, to.y * HOP / flat, to.z / flat * HOP);
        Path path = navigation.createPath(next.x, next.y, next.z, 1);
        if (mob.stuck() > 0 && (path == null || !path.canReach())) {
            // try either side of the obstacle and keep whichever route ends up closest
            double best = path == null ? Double.MAX_VALUE : gap(path, order);
            double heading = Math.atan2(to.z, to.x);
            for (double turn : new double[]{0.9, -0.9, 1.8, -1.8}) {
                Path other = navigation.createPath(mob.getX() + Math.cos(heading + turn) * 10, mob.getY(),
                        mob.getZ() + Math.sin(heading + turn) * 10, 1);
                if (other != null && other.canReach() && gap(other, order) < best) {
                    best = gap(other, order);
                    path = other;
                }
            }
        }
        if (path != null) navigation.moveTo(path, mob.orderSpeed());
    }

    private static double gap(Path path, Vec3 goal) {
        return path.getEndNode() == null ? Double.MAX_VALUE
                : Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()).distanceToSqr(goal);
    }
}
