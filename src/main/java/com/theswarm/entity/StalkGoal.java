package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;

/** Walks the titan to its prey, breaking into a run over distance and turning to face it up close. */
public class StalkGoal extends Goal {
    private final Mawlock mob;
    private int repath;

    public StalkGoal(Mawlock mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && mob.action() == Mawlock.IDLE;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        mob.setSprinting(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 10, 30);
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        mob.setSprinting(d > 18);
        if (d < 7) {
            mob.getNavigation().stop();
            mob.turnToward(target, 5);
            return;
        }
        if (--repath > 0 && !mob.getNavigation().isDone()) return;
        repath = 20;
        if (d <= 28) {
            mob.getNavigation().moveTo(target, 1.0);
        } else {
            // long distances are covered in cheap short hops
            double x = mob.getX() + dx / d * 20;
            double z = mob.getZ() + dz / d * 20;
            double y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            mob.getNavigation().moveTo(x, y, z, 1.0);
        }
    }
}
