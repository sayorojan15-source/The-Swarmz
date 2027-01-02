package com.theswarm.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Points on each creature's body, generated from the models: mouth, claws, feet, wing tips and lights. */
public final class Anchors {
    private Anchors() {}

    private static final Map<String, Map<String, float[]>> TABLE = new HashMap<>();

    private static void add(String creature, String kind, float... values) {
        TABLE.computeIfAbsent(creature, c -> new HashMap<>()).put(kind, values);
    }

    static {
        add("skitterling", "mouth", 0.00F, 19.38F, -11.53F);
        add("skitterling", "core", 0.00F, 17.18F, -0.50F);
        add("skitterling", "tail", 0.00F, 11.98F, 9.62F);
        add("skitterling", "claw", 5.12F, 14.82F, -13.24F, -5.12F, 14.82F, -13.24F);
        add("skitterling", "feet", 9.81F, 23.60F, -2.10F, -9.81F, 23.60F, -2.10F, 9.72F, 23.68F, 4.30F, -9.72F, 23.68F, 4.30F);
        add("skitterling", "eye", -2.60F, 17.13F, -7.98F, 2.60F, 17.13F, -7.98F);
        add("spitter", "mouth", 0.00F, 6.58F, -21.25F);
        add("spitter", "core", 0.00F, 10.45F, 0.47F);
        add("spitter", "tail", 0.00F, 9.87F, 13.84F);
        add("spitter", "feet", 13.14F, 23.61F, -4.05F, -13.14F, 23.61F, -4.05F, 13.05F, 23.69F, 5.24F, -13.05F, 23.69F, 5.24F);
        add("spitter", "glow", 0.00F, 6.58F, -21.00F);
        add("spitter", "eye", -3.50F, 5.08F, -7.50F, 3.50F, 5.08F, -7.50F);
        add("bulwark", "mouth", 0.00F, -4.50F, -27.00F);
        add("bulwark", "core", 0.00F, -6.30F, 0.87F);
        add("bulwark", "tail", 0.00F, 5.06F, 31.72F);
        add("bulwark", "claw", 15.12F, 18.57F, -14.93F, -15.12F, 18.57F, -14.93F);
        add("bulwark", "feet", 7.00F, 24.00F, 5.00F, -7.00F, 24.00F, 5.00F);
        add("bulwark", "eye", -5.50F, 4.00F, -16.50F, 5.50F, 4.00F, -16.50F);
        add("reaver", "mouth", -0.00F, -7.09F, -14.61F);
        add("reaver", "core", 0.00F, -0.83F, -4.50F);
        add("reaver", "tail", 0.00F, 4.39F, 26.57F);
        add("reaver", "claw", 14.96F, 15.87F, -21.89F, -14.96F, 15.87F, -21.89F);
        add("reaver", "feet", 3.50F, 24.03F, 0.07F, -3.50F, 24.03F, 0.07F);
        add("reaver", "eye", -3.10F, -6.74F, -12.50F, 3.10F, -6.74F, -12.50F);
        add("broodheart", "mouth", -3.94F, 23.00F, -21.92F);
        add("broodheart", "core", 0.06F, 13.94F, 0.11F);
        add("broodheart", "tail", 3.94F, 23.00F, 21.92F);
        add("broodheart", "glow", -5.99F, 11.50F, 2.53F, 5.99F, 11.50F, -2.53F, -2.53F, 11.50F, -5.99F, 2.53F, 11.50F, 5.99F);
        add("gloomwing", "mouth", 0.00F, 11.54F, -13.49F);
        add("gloomwing", "core", 0.00F, 11.00F, 0.00F);
        add("gloomwing", "tail", 0.00F, 20.74F, 19.33F);
        add("gloomwing", "claw", 3.31F, 24.67F, -4.21F, -3.31F, 24.67F, -4.21F);
        add("gloomwing", "wing", 32.31F, 11.67F, 1.77F, -32.31F, 11.67F, 1.77F);
        add("gloomwing", "eye", -3.00F, 11.50F, -11.00F, 3.00F, 11.50F, -11.00F);
        add("colossus", "mouth", 0.00F, -43.47F, -50.00F);
        add("colossus", "core", 0.00F, -49.99F, 5.50F);
        add("colossus", "tail", 0.00F, -4.31F, 85.62F);
        add("colossus", "claw", 41.26F, -27.28F, -86.56F, -40.32F, -27.04F, -86.81F);
        add("colossus", "feet", 19.18F, 24.00F, -17.25F, -18.43F, 24.00F, -17.25F, 19.18F, 24.00F, 9.75F, -18.43F, 24.00F, 9.75F);
        add("colossus", "gun", 12.75F, -49.84F, -23.84F, -12.75F, -49.84F, -23.84F);
        add("colossus", "eye", -8.50F, -30.97F, -28.50F, 8.50F, -30.97F, -28.50F);
        add("sunderwyrm", "mouth", 0.00F, -66.25F, -7.96F);
        add("sunderwyrm", "core", -0.43F, -21.19F, 15.40F);
        add("sunderwyrm", "tail", 0.00F, -21.05F, 45.00F);
        add("sunderwyrm", "glow", 0.00F, -23.97F, 15.49F);
        add("sunderwyrm", "eye", -9.50F, -43.70F, 13.50F, 9.50F, -43.70F, 13.50F);
        add("mawlock", "mouth", 0.00F, -39.46F, -88.66F);
        add("mawlock", "core", 0.00F, -45.65F, 2.40F);
        add("mawlock", "tail", -3.67F, -37.35F, 129.88F);
        add("mawlock", "feet", 29.02F, 23.60F, -55.95F, -29.02F, 23.60F, -55.95F, 45.00F, 23.94F, 7.00F, -45.00F, 23.94F, 7.00F, 30.99F, 23.76F, 45.02F, -30.99F, 23.76F, 45.02F);
        add("infiltrator", "mouth", -0.00F, -5.39F, -13.51F);
        add("infiltrator", "core", 0.00F, -4.80F, -0.89F);
        add("infiltrator", "tail", 0.00F, 1.98F, 4.02F);
        add("infiltrator", "claw", 4.45F, 7.10F, -15.08F, -4.45F, 7.10F, -15.08F);
        add("infiltrator", "feet", 4.60F, 23.84F, 0.80F, -4.60F, 23.84F, 0.80F);
        add("infiltrator", "eye", -2.06F, -6.18F, -12.92F, 2.06F, -6.18F, -12.92F);
        add("veilstalker", "mouth", 0.00F, -18.65F, -15.89F);
        add("veilstalker", "core", 0.00F, -14.15F, -2.32F);
        add("veilstalker", "tail", 0.00F, 6.33F, 29.96F);
        add("veilstalker", "claw", 9.04F, -21.30F, -14.29F, -9.04F, -21.30F, -14.29F);
        add("veilstalker", "feet", 5.19F, 23.84F, 1.91F, -5.19F, 23.84F, 1.91F);
        add("veilstalker", "eye", -3.40F, -19.62F, -13.13F, 3.40F, -19.62F, -13.13F);
        add("harrower", "mouth", 0.00F, 15.37F, -18.02F);
        add("harrower", "core", -0.03F, 10.83F, 0.81F);
        add("harrower", "tail", 0.00F, 14.30F, 30.89F);
        add("harrower", "wing", 33.75F, 10.64F, 1.48F, -33.75F, 10.64F, 1.48F);
        add("harrower", "glow", -2.00F, 20.50F, -2.00F, 2.00F, 21.50F, 1.00F);
        add("harrower", "eye", -4.00F, 12.10F, -12.03F, 4.00F, 12.10F, -12.03F);
        add("needlewing", "mouth", 0.00F, 13.40F, -12.91F);
        add("needlewing", "core", 0.00F, 12.12F, -0.38F);
        add("needlewing", "tail", 0.00F, 24.45F, 14.70F);
        add("needlewing", "claw", 1.50F, 15.00F, -1.00F, -1.50F, 15.00F, -1.00F);
        add("needlewing", "wing", 14.43F, 5.46F, 2.20F, -14.43F, 5.46F, 2.20F);
        add("needlewing", "glow", 0.00F, 18.66F, 6.22F);
        add("needlewing", "eye", -3.46F, 11.28F, -8.70F, 3.46F, 11.28F, -8.70F);
        add("howler", "mouth", 0.00F, 13.39F, -12.33F);
        add("howler", "core", 0.00F, 10.19F, 0.27F);
        add("howler", "tail", 0.00F, 17.69F, 23.39F);
        add("howler", "feet", 13.24F, 23.59F, -4.23F, -13.24F, 23.59F, -4.23F, 13.14F, 23.68F, 4.44F, -13.14F, 23.68F, 4.44F);
        add("howler", "glow", 0.00F, 17.46F, -10.00F);
        add("howler", "eye", -4.00F, 6.80F, -7.29F, 4.00F, 6.80F, -7.29F);
        add("lasher", "mouth", 0.00F, 17.76F, -20.62F);
        add("lasher", "core", 0.00F, 12.59F, 1.61F);
        add("lasher", "tail", 0.00F, 19.80F, 18.79F);
        add("lasher", "feet", 14.49F, 23.54F, -5.88F, -14.49F, 23.54F, -5.88F, 14.34F, 23.68F, 5.22F, -14.34F, 23.68F, 5.22F);
        add("lasher", "eye", -4.46F, 11.91F, -10.83F, 4.46F, 11.91F, -10.83F);
        add("corroder", "mouth", 0.00F, 21.65F, -16.63F);
        add("corroder", "core", 0.28F, 10.66F, -1.36F);
        add("corroder", "tail", 0.00F, 11.05F, 20.82F);
        add("corroder", "feet", 14.85F, 23.03F, -5.40F, -14.85F, 23.03F, -5.40F, 14.73F, 23.13F, 6.65F, -14.73F, 23.13F, 6.65F);
        add("corroder", "glow", -3.00F, 8.00F, -3.00F, 3.50F, 7.00F, -0.50F, -1.50F, 6.50F, 4.50F, 4.00F, 8.00F, 6.00F, -0.50F, 8.50F, -5.50F, 0.00F, 22.91F, -12.79F, 0.00F, 11.83F, 19.54F);
        add("corroder", "eye", -4.00F, 17.31F, -9.06F, 4.00F, 17.31F, -9.06F);
        add("broodmother", "mouth", 0.00F, 16.76F, -20.95F);
        add("broodmother", "core", 0.00F, 4.77F, -1.42F);
        add("broodmother", "tail", 0.00F, 6.07F, 36.73F);
        add("broodmother", "claw", 11.91F, 15.55F, -26.10F, -11.91F, 15.55F, -26.10F);
        add("broodmother", "feet", 19.75F, 23.54F, -7.95F, -19.75F, 23.54F, -7.95F, 19.59F, 23.68F, 6.30F, -19.59F, 23.68F, 6.30F);
        add("broodmother", "glow", -10.00F, 10.71F, 9.78F, 10.00F, 10.71F, 9.78F, 0.00F, 0.26F, 13.76F);
        add("broodmother", "eye", -5.00F, 12.71F, -13.10F, 5.00F, 12.71F, -13.10F);
        add("razorwing", "mouth", 0.00F, 14.10F, -16.95F);
        add("razorwing", "core", 0.00F, 10.61F, 0.33F);
        add("razorwing", "tail", 0.00F, 18.55F, 26.45F);
        add("razorwing", "claw", 2.64F, 19.13F, -12.42F, -2.64F, 19.13F, -12.42F);
        add("razorwing", "wing", 28.03F, 11.26F, 6.71F, -28.03F, 11.26F, 6.71F);
        add("razorwing", "glow", 0.00F, 16.50F, -1.00F);
        add("razorwing", "eye", -3.00F, 12.80F, -9.03F, 3.00F, 12.80F, -9.03F);
        add("shieldback", "mouth", 0.00F, 19.48F, -15.92F);
        add("shieldback", "core", 0.00F, 6.20F, 0.66F);
        add("shieldback", "tail", 0.00F, 14.01F, 24.82F);
        add("shieldback", "claw", 7.94F, 15.80F, -14.69F, -7.94F, 15.80F, -14.69F);
        add("shieldback", "feet", 13.81F, 23.42F, -5.10F, -13.81F, 23.42F, -5.10F, 13.72F, 23.50F, 5.30F, -13.72F, 23.50F, 5.30F);
        add("shieldback", "eye", -4.00F, 15.91F, -10.06F, 4.00F, 15.91F, -10.06F);
        add("ripper", "mouth", -0.00F, 21.18F, -7.94F);
        add("ripper", "core", 0.00F, 20.43F, -0.38F);
        add("ripper", "tail", 0.00F, 22.98F, 16.00F);
        add("ripper", "claw", 3.76F, 22.51F, -8.70F, -3.76F, 22.51F, -8.70F);
        add("ripper", "eye", -2.96F, 20.17F, -7.17F, 2.96F, 20.17F, -7.17F);
        add("leaper", "mouth", 0.00F, 5.78F, -14.12F);
        add("leaper", "core", 0.00F, -3.95F, -2.11F);
        add("leaper", "tail", 0.00F, 4.72F, 24.66F);
        add("leaper", "claw", 10.44F, 6.37F, -25.40F, -10.44F, 6.37F, -25.40F);
        add("leaper", "feet", 5.72F, 23.84F, 0.51F, -5.72F, 23.84F, 0.51F);
        add("leaper", "eye", -4.00F, 1.10F, -9.38F, 4.00F, 1.10F, -9.38F);
        add("gorehorn", "mouth", 0.00F, -2.04F, -29.20F);
        add("gorehorn", "core", 0.00F, 0.45F, 2.62F);
        add("gorehorn", "tail", 0.00F, 8.00F, 29.01F);
        add("gorehorn", "claw", 11.12F, 20.05F, -18.31F, -11.12F, 20.05F, -18.31F);
        add("gorehorn", "feet", 6.00F, 24.00F, 2.83F, -6.00F, 24.00F, 2.83F);
        add("gorehorn", "eye", -6.00F, 8.75F, -16.56F, 6.00F, 8.75F, -16.56F);
        add("bloater", "mouth", 0.00F, 20.33F, -14.86F);
        add("bloater", "core", 0.00F, 9.08F, 1.05F);
        add("bloater", "tail", 0.00F, 13.20F, 10.25F);
        add("bloater", "feet", 12.02F, 23.57F, -5.46F, -12.02F, 23.57F, -5.46F, 11.90F, 23.68F, 5.72F, -11.90F, 23.68F, 5.72F);
        add("bloater", "glow", -9.00F, 14.45F, -0.50F, 9.00F, 14.45F, -0.50F, 0.00F, 3.45F, 2.00F, 0.00F, 13.45F, 10.00F);
        add("bloater", "eye", -3.46F, 17.30F, -11.14F, 3.46F, 17.30F, -11.14F);
        add("tunnelmaw", "mouth", -0.00F, 14.85F, -19.12F);
        add("tunnelmaw", "core", 0.00F, 5.89F, -0.13F);
        add("tunnelmaw", "tail", 0.00F, 11.70F, 27.84F);
        add("tunnelmaw", "claw", 14.32F, 10.86F, -25.00F, -14.32F, 10.86F, -25.00F);
        add("tunnelmaw", "feet", 5.80F, 23.84F, 2.65F, -5.80F, 23.84F, 2.65F);
        add("tunnelmaw", "eye", -6.00F, 9.80F, -12.23F, 6.00F, 9.80F, -12.23F);
        add("overmind", "mouth", 0.00F, 5.61F, -14.26F);
        add("overmind", "core", 0.00F, -10.95F, 3.91F);
        add("overmind", "tail", 0.00F, 18.64F, 17.17F);
        add("overmind", "claw", 6.30F, 5.56F, -15.31F, -6.30F, 5.56F, -15.31F);
        add("overmind", "glow", 0.00F, -16.00F, 1.50F, 0.00F, 0.70F, -11.88F);
        add("overmind", "eye", -2.96F, 2.58F, -12.01F, 2.96F, 2.58F, -12.01F);
        add("spore_drifter", "mouth", 0.00F, 11.00F, -12.00F);
        add("spore_drifter", "core", 0.00F, 7.86F, -0.39F);
        add("spore_drifter", "tail", 0.00F, 11.00F, 12.00F);
        add("spore_drifter", "glow", 0.00F, 11.00F, -7.00F, -4.00F, 4.50F, 3.00F, 4.00F, 4.50F, -3.00F);
        add("broodtender", "mouth", 0.00F, 14.81F, -14.43F);
        add("broodtender", "core", 0.00F, 10.72F, 0.34F);
        add("broodtender", "tail", 0.00F, 11.01F, 20.22F);
        add("broodtender", "claw", 7.99F, 15.38F, -17.91F, -7.99F, 15.38F, -17.91F);
        add("broodtender", "feet", 12.85F, 23.58F, -3.40F, -12.85F, 23.58F, -3.40F, 12.73F, 23.68F, 5.65F, -12.73F, 23.68F, 5.65F);
        add("broodtender", "glow", 0.00F, 4.85F, 2.00F, 0.00F, 10.64F, 12.55F);
        add("broodtender", "eye", -3.50F, 10.82F, -9.19F, 3.50F, 10.82F, -9.19F);
        add("snarer", "mouth", 0.00F, 19.17F, -16.17F);
        add("snarer", "core", 0.00F, 12.31F, -1.57F);
        add("snarer", "tail", 0.00F, 9.78F, 19.26F);
        add("snarer", "feet", 15.32F, 23.54F, -4.83F, -15.32F, 23.54F, -4.83F, 15.17F, 23.68F, 5.16F, -15.17F, 23.68F, 5.16F);
        add("snarer", "glow", 0.00F, 19.55F, -13.21F);
        add("snarer", "eye", -1.96F, 15.28F, -12.64F, 1.96F, 15.28F, -12.64F, -3.96F, 15.14F, -11.24F, 3.96F, 15.14F, -11.24F, -2.96F, 13.15F, -11.44F, 2.96F, 13.15F, -11.44F);
        add("spinecaster", "mouth", 0.00F, 17.79F, -17.95F);
        add("spinecaster", "core", 0.00F, 7.22F, 1.97F);
        add("spinecaster", "tail", 0.00F, 17.33F, 25.77F);
        add("spinecaster", "feet", 16.28F, 23.57F, -6.53F, -16.28F, 23.57F, -6.53F, 16.16F, 23.68F, 6.80F, -16.16F, 23.68F, 6.80F);
        add("spinecaster", "gun", 6.82F, 0.14F, -16.51F, -6.82F, 0.14F, -16.51F);
        add("spinecaster", "glow", 6.84F, -0.07F, -16.15F, -6.84F, -0.07F, -16.15F);
        add("spinecaster", "eye", -4.00F, 14.18F, -13.25F, 4.00F, 14.18F, -13.25F);
    }

    /** Every point of one kind, in the world, turned to face the way the creature's body does. */
    public static List<Vec3> points(LivingEntity mob, String kind) {
        Map<String, float[]> creature = TABLE.get(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath());
        float[] values = creature == null ? null : creature.get(kind);
        if (values == null) return List.of();
        double scale = (mob instanceof Mawlock ? Mawlock.RENDER_SCALE : 1.0) / 16.0;
        double turn = Math.toRadians(180 - mob.yBodyRot);
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        List<Vec3> out = new ArrayList<>(values.length / 3);
        for (int i = 0; i + 2 < values.length; i += 3) {
            // models are built upside down and facing backwards, in sixteenths of a block
            double x = -values[i] * scale;
            double y = (24.016 - values[i + 1]) * scale;
            double z = values[i + 2] * scale;
            out.add(new Vec3(mob.getX() + x * cos + z * sin, mob.getY() + y, mob.getZ() - x * sin + z * cos));
        }
        return out;
    }

    /** Where a shot leaves from: the named point, unless a wall stands between it and the body. */
    public static Vec3 muzzle(LivingEntity mob, Vec3 point) {
        Vec3 from = mob.position().add(0, mob.getBbHeight() * 0.6, 0);
        var hit = mob.level().clip(new net.minecraft.world.level.ClipContext(from, point,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, mob));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? point : from;
    }

    /** The first point of a kind, or the middle of the creature if it has none. */
    public static Vec3 first(LivingEntity mob, String kind) {
        List<Vec3> found = points(mob, kind);
        return found.isEmpty() ? mob.position().add(0, mob.getBbHeight() * 0.5, 0) : found.get(0);
    }
}
