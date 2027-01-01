package com.theswarm.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** While cloaked: shadow the nearest player from afar, freeze when looked at, back off when approached. */
public class StalkPreyGoal extends Goal {
    private final Veilstalker mob;
    private int think;

    public StalkPreyGoal(Veilstalker mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.isCloaked();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        mob.setTarget(null);
        Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 160, true);
        if (player == null) return;
        mob.getLookControl().setLookAt(player, 10, 30);
        if (--think > 0) return;
        think = 10;
        double d = Math.sqrt(mob.distanceToSqr(player));
        Vec3 toMe = mob.getEyePosition().subtract(player.getEyePosition()).normalize();
        boolean seen = player.getViewVector(1).dot(toMe) > 0.95 && player.hasLineOfSight(mob);
        if (d < 20) {
            // too close: melt back
            Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, player.position());
            if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
        } else if (seen) {
            mob.getNavigation().stop();
        } else if (d > 40) {
            double x = mob.getX() + (player.getX() - mob.getX()) / d * 16;
            double z = mob.getZ() + (player.getZ() - mob.getZ()) / d * 16;
            double y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            mob.getNavigation().moveTo(x, y, z, d > 64 ? 1.3 : 0.8);
        } else if (mob.getNavigation().isDone() && mob.getRandom().nextInt(6) == 0) {
            // circle for a better view
            Vec3 side = new Vec3(player.getZ() - mob.getZ(), 0, mob.getX() - player.getX()).normalize().scale(10);
            if (mob.getRandom().nextBoolean()) side = side.scale(-1);
            mob.getNavigation().moveTo(mob.getX() + side.x, mob.getY(), mob.getZ() + side.z, 0.6);
        }
    }
}
