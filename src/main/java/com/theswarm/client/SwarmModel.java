package com.theswarm.client;

import com.theswarm.entity.Bulwark;
import com.theswarm.entity.Colossus;
import com.theswarm.entity.Skitterling;
import com.theswarm.entity.Spitter;
import com.theswarm.entity.Sunderwyrm;
import com.theswarm.entity.SwarmMob;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** One animated model class; parts are animated according to their names. */
public class SwarmModel<T extends Entity> extends HierarchicalModel<T> {
    private static final String[] SIDES = {"left", "right"};
    private final ModelPart root;
    /** Colour multiplied over the whole model; white leaves it unchanged. */
    public int tint = -1;

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer,
            int light, int overlay, int color) {
        super.renderToBuffer(pose, buffer, light, overlay, tint == -1 ? color : tint);
    }

    private final List<ModelPart> allParts;
    // lookups are remembered so a missing part is only searched for once
    private final Map<ModelPart, Map<String, ModelPart>> children = new IdentityHashMap<>();

    public SwarmModel(ModelPart root) {
        this.root = root;
        this.allParts = root.getAllParts().toList();
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Looks up a part by a path such as "body/head"; null if this creature has no such part. */
    private ModelPart find(String path) {
        ModelPart part = root;
        int start = 0;
        while (part != null) {
            int slash = path.indexOf('/', start);
            if (slash < 0) return child(part, path.substring(start));
            part = child(part, path.substring(start, slash));
            start = slash + 1;
        }
        return null;
    }

    private ModelPart child(ModelPart parent, String name) {
        Map<String, ModelPart> known = children.computeIfAbsent(parent, p -> new HashMap<>());
        if (known.containsKey(name)) return known.get(name);
        ModelPart found = null;
        try {
            found = parent.getChild(name);
        } catch (NoSuchElementException e) {
            // this creature simply has no such part
        }
        known.put(name, found);
        return found;
    }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
        for (ModelPart part : allParts) part.resetPose();
        float attack = entity instanceof SwarmMob mob ? mob.attackProgress(age - mob.tickCount) : 0;
        float flinch = entity instanceof LivingEntity living && living.hurtTime > 0
                ? Mth.sin(living.hurtTime / 10.0F * Mth.PI) : 0;
        boolean heavy = entity instanceof Bulwark || entity instanceof Colossus
                || entity instanceof com.theswarm.entity.NewBrood.Heavy;
        boolean airborne = entity instanceof SwarmMob mob && !mob.onGround();
        amount = Math.min(1, amount);

        // wind up (negative), snap through (positive), then settle
        float strike = 0;
        if (attack > 0) {
            if (attack < 0.4F) strike = -Mth.sin(attack / 0.4F * Mth.HALF_PI);
            else if (attack < 0.6F) strike = Mth.lerp((attack - 0.4F) / 0.2F, -1.0F, 0.7F);
            else strike = Mth.lerp((attack - 0.6F) / 0.4F, 0.7F, 0.0F);
        }

        float pace = swing * (heavy ? 0.45F : 0.9F);
        ModelPart head = find("body/head");
        boolean insect = entity instanceof Skitterling || entity instanceof Spitter
                || entity instanceof com.theswarm.entity.NewBrood.Insect;

        legs(pace, amount, insect, heavy, airborne);
        body(pace, amount, age, strike, heavy);
        arms(entity, pace, amount, age, strike, heavy);

        if (head != null) {
            head.yRot += headYaw * Mth.DEG_TO_RAD * 0.8F;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
            // idle twitching, lunge with the strike, jerk back when hurt
            head.zRot += Mth.sin(age * 0.07F) * Mth.sin(age * 0.023F) * 0.12F;
            head.xRot += strike * 0.35F - flinch * 0.5F;
            head.z -= Math.max(0, strike) * 1.2F;
            float gape = Math.max(0, Mth.sin(age * 0.11F)) * 0.08F + (attack > 0 ? Mth.sin(attack * Mth.PI) * 0.7F : 0);
            ModelPart jaw = child(head, "jaw");
            if (jaw != null) jaw.xRot += gape;
            for (int i = 0; i < 2; i++) {
                ModelPart mandible = child(head, "jaw_" + SIDES[i]);
                if (mandible != null) mandible.yRot += (i == 0 ? -1 : 1) * (gape + Mth.sin(age * 0.9F) * 0.05F);
            }
        }

        tail(age, swing, amount, strike);
        if (entity instanceof Spitter && attack > 0) {
            // the acid sacs squeeze as it fires, and the neck recoils
            ModelPart sacs = find("body/tail");
            float squeeze = Mth.sin(attack * Mth.PI);
            if (sacs != null) {
                sacs.xScale *= 1 + squeeze * 0.25F;
                sacs.yScale *= 1 + squeeze * 0.25F;
            }
            if (head != null) head.xRot -= squeeze * 0.5F;
        }
        wings(age, amount, strike);
        nest(age, flinch);
        if (entity instanceof Sunderwyrm wyrm) wyrm(wyrm, age, flinch);
        for (int i = 0; i < 2; i++) {
            ModelPart cannon = find("body/cannon_" + SIDES[i]);
            if (cannon != null) cannon.xRot += Mth.sin(age * 0.06F + i) * 0.04F - Math.max(0, strike) * 0.3F;
        }
        podAndShip(age);
        if (entity instanceof com.theswarm.entity.NewBrood.Ripper) slither(age, swing, amount, strike);
        if (entity instanceof com.theswarm.entity.NewBrood.Bloater bloater) {
            ModelPart sac = find("body");
            if (sac != null) {
                // swells and shudders before it bursts
                float grow = 1 + bloater.swell() * (0.35F + Mth.sin(age * 2.5F) * 0.05F);
                sac.xScale *= grow;
                sac.yScale *= grow;
                sac.zScale *= grow;
            }
        }
        if (entity instanceof SwarmMob mob && !(entity instanceof Sunderwyrm)) {
            life(mob, pace, amount, age, strike, heavy);
            flourish(mob, amount, age, strike, attack, heavy);
        }
    }

    private void legs(float pace, float amount, boolean insect, boolean heavy, boolean airborne) {
        for (int pair = 0; pair < 2; pair++) {
            for (int i = 0; i < 2; i++) {
                ModelPart leg = find("leg_" + pair + "_" + SIDES[i]);
                if (leg == null) continue;
                float side = i == 0 ? 1 : -1;
                // diagonal pairs move together
                float phase = pace + (pair + i) % 2 * Mth.PI;
                float stride = Mth.cos(phase) * amount;
                float lift = Math.max(0, -Mth.sin(phase)) * amount;
                ModelPart shin = child(leg, "shin_" + pair + "_" + SIDES[i]);
                if (insect && !heavy) {
                    leg.yRot += stride * 0.6F * side;
                    leg.zRot -= lift * 0.45F * side;
                    if (shin != null) shin.zRot += lift * 0.3F * side;
                    if (airborne) leg.zRot += 0.3F * side;
                } else {
                    leg.xRot += stride * (heavy ? 0.45F : 0.8F);
                    if (shin != null) shin.xRot += lift * (heavy ? 0.35F : 0.7F);
                    ModelPart foot = shin == null ? null : child(shin, "foot_" + SIDES[i]);
                    if (foot != null) foot.xRot -= lift * 0.6F - stride * 0.2F;
                    if (airborne && !heavy) {
                        leg.xRot -= 0.5F;
                        if (shin != null) shin.xRot += 0.6F;
                    }
                }
            }
        }
    }

    private void body(float pace, float amount, float age, float strike, boolean heavy) {
        ModelPart body = find("body");
        if (body == null) return;
        float breathe = Mth.sin(age * 0.09F);
        body.xScale = 1 + breathe * 0.025F;
        body.yScale = 1 + breathe * 0.025F;
        body.y += Math.abs(Mth.sin(pace)) * amount * (heavy ? 0.8F : 0.5F);
        body.zRot += Mth.cos(pace) * amount * (heavy ? 0.09F : 0.04F);
        body.xRot += strike * (heavy ? 0.25F : 0.15F);
    }

    private void arms(T entity, float pace, float amount, float age, float strike, boolean heavy) {
        for (int i = 0; i < 2; i++) {
            ModelPart arm = find("body/arm_" + SIDES[i]);
            if (arm == null) continue;
            float side = i == 0 ? 1 : -1;
            float idle = Mth.sin(age * 0.08F + i * 1.7F);
            // light creatures cut with one arm, then the other
            float cut = heavy || !(entity instanceof SwarmMob mob) || mob.attackCount() % 2 == i ? strike : strike * 0.25F;
            if (heavy) {
                // knuckle walk: each arm moves opposite the hind leg on its side, then both slam
                arm.xRot += Mth.cos(pace + (i + 1) % 2 * Mth.PI) * amount * 0.5F + strike * 1.5F + idle * 0.03F;
            } else {
                arm.xRot += idle * 0.07F + Mth.cos(pace + i * Mth.PI) * amount * 0.35F + cut * 1.6F;
                arm.yRot += side * cut * 0.45F;
            }
            arm.zRot -= side * Math.max(0, -cut) * 0.4F;
            ModelPart fore = child(arm, "forearm_" + SIDES[i]);
            if (fore == null) fore = child(arm, "fore_" + SIDES[i]);
            ModelPart blade = child(fore != null ? fore : arm, "blade_" + SIDES[i]);
            // blades fold back on the wind-up and whip out on the cut
            if (fore != null) fore.xRot += idle * 0.04F + cut * (heavy ? 0.3F : 0.7F);
            if (blade != null) blade.xRot += cut * 0.9F;
        }
        for (int i = 0; i < 2; i++) {
            ModelPart claw = find("body/claw_" + SIDES[i]);
            if (claw != null) claw.xRot += Mth.sin(age * 0.2F + i) * 0.15F + amount * 0.5F + strike * 1.2F;
        }
    }

    /** Weight, breathing and character on top of the basic gait. */
    private void life(SwarmMob mob, float pace, float amount, float age, float strike, boolean heavy) {
        ModelPart body = find("body");
        if (body == null) return;
        ModelPart head = find("body/head");
        ModelPart tail = find("tail") != null ? find("tail") : find("body/tail");
        float partial = age - mob.tickCount;
        float calm = 1 - amount;
        float turn = Mth.clamp(Mth.wrapDegrees(mob.yBodyRot - mob.yBodyRotO), -10, 10);

        // lean into runs and corners, with the tail swinging out behind
        body.xRot += amount * amount * (heavy ? 0.05F : 0.14F);
        body.zRot += turn * 0.008F;
        body.yRot += Mth.sin(pace) * amount * (heavy ? 0.04F : 0.09F);
        if (tail != null) tail.yRot -= turn * 0.045F;
        if (head != null) {
            head.yRot -= Mth.sin(pace) * amount * 0.07F;
            head.xRot -= amount * amount * 0.12F - Mth.cos(pace * 2) * amount * 0.05F;
            // looks about when it has nothing better to do
            head.yRot += Mth.sin(age * 0.031F) * Mth.sin(age * 0.013F) * 0.55F * calm;
        }
        body.zRot += Mth.sin(age * 0.037F) * 0.025F * calm;

        if (mob instanceof com.theswarm.entity.Infiltrator) {
            body.y += calm * 1.3F;
            body.xRot += calm * 0.14F;
            if (head != null) head.xRot -= calm * 0.18F;
        }
        if (mob instanceof com.theswarm.entity.Veilstalker) {
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1 : -1;
                ModelPart feeler = head == null ? null : child(head, "jaw_" + SIDES[i]);
                if (feeler != null) {
                    feeler.xRot += Mth.sin(age * 0.19F + i * 2) * 0.22F - Math.max(0, strike) * 0.9F;
                    feeler.zRot += Mth.sin(age * 0.13F + i) * 0.18F;
                }
                ModelPart scythe = find("body/arm_" + SIDES[i]);
                if (scythe != null) scythe.zRot += Mth.sin(age * 0.045F + i * 3) * 0.09F * side;
                for (int v = 0; v < 3; v++) {
                    ModelPart vent = find("body/vent" + v + (i == 0 ? "l" : "r"));
                    if (vent != null) vent.zRot += Mth.sin(age * 0.09F - v * 0.8F) * 0.12F * side;
                }
            }
        }
        for (int i = 0; i < 2; i++) {
            ModelPart claw = find("body/claw_" + SIDES[i]);
            ModelPart lower = claw == null ? null : child(claw, "lower_" + SIDES[i]);
            if (lower != null) lower.xRot += Mth.sin(age * 0.14F + i * 2.2F) * 0.18F + strike * 0.5F;
        }

        // unfolds itself when it first appears
        if (mob.tickCount < 20) {
            float curled = 1 - ease((mob.tickCount + partial) / 20);
            body.y += curled * 5;
            curl(curled, head, tail);
        }
        // and draws its limbs in as it dies
        if (mob.deathTime > 0) {
            float gone = ease((mob.deathTime + partial) / 16);
            body.y += gone * 3;
            body.xRot += Mth.sin(age * 2.4F) * 0.12F * (1 - gone);
            curl(gone, head, tail);
            for (int pair = 0; pair < 2; pair++) {
                for (int i = 0; i < 2; i++) {
                    ModelPart leg = find("leg_" + pair + "_" + SIDES[i]);
                    if (leg == null) continue;
                    leg.zRot += (i == 0 ? 1 : -1) * gone * 0.5F;
                    ModelPart shin = child(leg, "shin_" + pair + "_" + SIDES[i]);
                    if (shin != null) shin.xRot += gone * 0.7F + Mth.sin(age * 1.9F + i + pair) * 0.25F * (1 - gone);
                }
            }
        }
    }

    /** Weight behind each blow, recoil, fidgets, and the habits particular to each strain. */
    private void flourish(SwarmMob mob, float amount, float age, float strike, float attack, boolean heavy) {
        ModelPart body = find("body");
        if (body == null || mob.deathTime > 0) return;
        ModelPart head = find("body/head");
        ModelPart jaw = head == null ? null : child(head, "jaw");
        ModelPart tail = find("tail") != null ? find("tail") : find("body/tail");
        float calm = 1 - amount;
        float burst = attack > 0 ? Mth.sin(attack * Mth.PI) : 0;
        float flinch = mob.hurtTime > 0 ? Mth.sin(mob.hurtTime / 10.0F * Mth.PI) : 0;

        // coils back on the wind-up, then throws its whole weight into the blow
        body.z -= strike * (heavy ? 1.6F : 2.6F);
        body.y += Math.max(0, -strike) * 1.4F;
        // knocked back when hit
        body.z += flinch * 2.0F;
        body.zRot += Mth.sin(age * 2.2F) * flinch * 0.12F;
        if (tail != null) tail.xRot -= flinch * 0.35F - Math.max(0, -strike) * 0.3F;
        // shifts its weight while waiting, and now and then shakes itself
        body.x += Mth.sin(age * 0.045F + mob.getId()) * 0.6F * calm;
        float fidget = (age + mob.getId() * 37) % 170;
        if (fidget < 16 && attack == 0) {
            float s = Mth.sin(fidget / 16 * Mth.PI) * calm;
            body.zRot += Mth.sin(fidget * 2.1F) * 0.08F * s;
            if (head != null) head.zRot += Mth.sin(fidget * 2.1F + 1.6F) * 0.22F * s;
            if (jaw != null) jaw.xRot += 0.4F * s;
        } else if (fidget > 90 && fidget < 110) {
            ModelPart leg = find("leg_0_left");
            if (leg != null) leg.zRot -= Math.abs(Mth.sin((fidget - 90) * 0.47F)) * 0.25F * calm;
        }

        if (mob instanceof com.theswarm.entity.NewBrood.Howler && head != null) {
            // head thrown back, jaws as wide as they go
            head.xRot -= burst * 0.9F;
            head.zRot += Mth.sin(age * 3) * burst * 0.08F;
            if (jaw != null) jaw.xRot += burst * 1.1F;
        } else if (mob instanceof com.theswarm.entity.NewBrood.Lasher && head != null) {
            head.z -= burst * 4;
            if (jaw != null) jaw.xRot += burst * 0.9F;
        } else if (mob instanceof com.theswarm.entity.NewBrood.Gorehorn && head != null) {
            // lowers its horns as it picks up speed
            head.xRot += amount * 0.45F;
        } else if (mob instanceof com.theswarm.entity.NewBrood.Leaper && !mob.onGround()) {
            body.xRot += 0.45F;
            for (int i = 0; i < 2; i++) {
                ModelPart arm = find("body/arm_" + SIDES[i]);
                if (arm != null) arm.xRot -= 1.3F;
            }
        } else if (mob instanceof com.theswarm.entity.Veilstalker stalker && stalker.isCloaked()) {
            // prowls low to the ground
            body.y += 1.8F;
            body.xRot += 0.16F;
            if (head != null) head.xRot -= 0.16F;
        }

        if (mob instanceof com.theswarm.entity.NewBrood.Floater || mob instanceof com.theswarm.entity.Gloomwing) {
            body.y += Mth.sin(age * 0.11F + mob.getId()) * 1.3F;
            body.xRot += amount * 0.2F;
            // nothing to stand on, so the limbs hang and sway
            for (int i = 0; i < 2; i++) {
                for (int pair = 0; pair < 2; pair++) {
                    ModelPart leg = find("leg_" + pair + "_" + SIDES[i]);
                    if (leg != null) {
                        leg.resetPose();
                        leg.xRot += 0.3F + Mth.sin(age * 0.13F + pair * 2 + i) * 0.22F + amount * 0.5F;
                    }
                }
                ModelPart claw = find("body/claw_" + SIDES[i]);
                if (claw != null) claw.zRot += Mth.sin(age * 0.17F + i * 3) * 0.18F;
            }
        }
        if (mob instanceof com.theswarm.entity.NewBrood.Needlewing) {
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1 : -1;
                ModelPart wing = find("body/wing_" + SIDES[i]);
                if (wing != null) wing.zRot += Mth.sin(age * 2.3F) * 0.55F * side;
                ModelPart rear = find("body/hindwing_" + SIDES[i]);
                if (rear != null) rear.zRot += Mth.sin(age * 2.3F + 1.8F) * 0.75F * side;
            }
            // the abdomen curls under to fire
            if (tail != null) tail.xRot -= burst * 0.7F;
        } else if (mob instanceof com.theswarm.entity.NewBrood.Harrower) {
            // long, slow strokes, not the flutter of the small ones
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? 1 : -1;
                ModelPart wing = find("body/wing_" + SIDES[i]);
                if (wing == null) continue;
                wing.resetPose();
                wing.zRot += Mth.sin(age * 0.2F) * 0.38F * side;
                ModelPart tip = child(wing, "wingtip_" + SIDES[i]);
                if (tip != null) {
                    tip.resetPose();
                    tip.zRot += Mth.sin(age * 0.2F - 1.1F) * 0.4F * side;
                }
            }
            body.y += Mth.cos(age * 0.2F) * 1.5F;
        }
    }

    private void curl(float amount, ModelPart head, ModelPart tail) {
        for (int i = 0; i < 2; i++) {
            ModelPart arm = find("body/arm_" + SIDES[i]);
            if (arm != null) arm.xRot += amount * 1.1F;
            ModelPart claw = find("body/claw_" + SIDES[i]);
            if (claw != null) claw.xRot += amount * 0.9F;
        }
        if (head != null) head.xRot += amount * 0.7F;
        if (tail != null) tail.xRot -= amount * 0.5F;
    }

    private void tail(float age, float swing, float amount, float strike) {
        ModelPart part = find("tail");
        if (part == null) part = find("body/tail");
        if (part == null) return;
        String[] next = {"tail2", "sting"};
        float wag = age * 0.1F + swing * 0.5F;
        part.yRot += Mth.sin(wag) * (0.18F + amount * 0.15F);
        part.xRot += Mth.sin(age * 0.06F) * 0.06F;
        for (int i = 0; i < next.length; i++) {
            part = child(part, next[i]);
            if (part == null) return;
            part.yRot += Mth.sin(wag - (i + 1) * 0.9F) * 0.3F;
            part.xRot += strike * 0.4F;
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** A wave running from head to sting, quicker and wider the faster it goes. */
    private void slither(float age, float swing, float amount, float strike) {
        float phase = swing * 1.3F + age * 0.09F;
        float size = 0.25F + amount * 0.45F;
        ModelPart body = find("body");
        if (body != null) {
            body.yRot = Mth.sin(phase) * size * 0.5F;
            body.x += Mth.cos(phase) * size * 1.5F;
            // rears back, then lunges
            body.z -= Math.max(0, strike) * 2.5F;
        }
        String[] chain = {"tail", "tail/tail2", "tail/tail2/sting"};
        for (int i = 0; i < chain.length; i++) {
            ModelPart segment = find(chain[i]);
            if (segment == null) return;
            segment.resetPose();
            segment.yRot = Mth.sin(phase - (i + 1) * 1.25F) * size * (i == 0 ? 1.1F : 2.0F);
            if (i == 0) segment.x += Mth.cos(phase) * size * 1.5F;
        }
    }

    private void wyrm(Sunderwyrm wyrm, float age, float flinch) {
        ModelPart base = find("seg0");
        if (base == null) return;
        ModelPart[] spine = {base, find("seg0/seg1"), find("seg0/seg1/seg2"), find("seg0/seg1/seg2/seg3"),
                find("seg0/seg1/seg2/seg3/head")};
        float t = wyrm.actionTime(age - wyrm.tickCount);
        int action = wyrm.action();

        float bend = 0;      // extra forward curl, shared along the spine
        float sink = 0;      // pixels below ground
        float twist = 0;
        float spread = 0;    // how far the hooks flare open
        float glow = 1;
        if (action == Sunderwyrm.SLAM) {
            // rear back, hang, crash down, haul itself up again
            if (t < 14) bend = -0.22F * ease(t / 14);
            else if (t < 19) bend = Mth.lerp((t - 14) / 5, -0.22F, 0.48F);
            else bend = Mth.lerp(ease((t - 23) / 11), 0.48F, 0);
            spread = t < 18 ? ease(t / 12) : 1 - ease((t - 18) / 6) * 1.6F;
            if (t > 26) spread *= 1 - ease((t - 26) / 8);
        } else if (action == Sunderwyrm.SPRAY) {
            float charge = ease(t / 14) * (1 - ease((t - 34) / 10));
            bend = -0.12F * charge + (t > 14 && t < 34 ? Mth.sin(t * 2.1F) * 0.03F : 0);
            twist = Mth.sin((t - 14) * 0.3F) * 0.14F * charge;
            spread = charge * 0.7F;
            glow = 1 + charge * (0.5F + Mth.sin(t) * 0.15F);
        } else if (action == Sunderwyrm.DIVE) {
            bend = 0.3F * ease(t / 10);
            sink = ease((t - 6) / 18) * 120;
            twist = t * 0.05F;
        } else if (action == Sunderwyrm.UNDER) {
            sink = 120;
        } else if (action == Sunderwyrm.ERUPT) {
            sink = (1 - ease(t / 7)) * 120;
            bend = t < 8 ? -0.2F : Mth.sin((t - 8) * 0.45F) * 0.14F * (1 - ease((t - 8) / 16));
            spread = 1 - ease((t - 8) / 14);
        }

        base.y += sink;
        for (int i = 0; i < spine.length; i++) {
            ModelPart part = spine[i];
            if (part == null) continue;
            // a slow wave travels up the body
            part.xRot += bend + Mth.sin(age * 0.07F - i * 0.8F) * 0.035F - flinch * 0.05F;
            part.zRot += Mth.sin(age * 0.05F - i * 0.9F) * 0.05F;
            part.yRot += twist;
        }
        ModelPart core = find("seg0/seg1/seg2/core");
        if (core != null) {
            core.xScale = glow;
            core.yScale = glow;
        }
        String[] mounts = {"seg0/seg1/seg2/", "seg0/seg1/seg2/seg3/"};
        for (int pair = 0; pair < 2; pair++) {
            for (int i = 0; i < 2; i++) {
                ModelPart hook = find(mounts[pair] + "hook" + (pair + 2) + "_" + SIDES[i]);
                if (hook == null) continue;
                float side = i == 0 ? 1 : -1;
                float twitch = Mth.sin(age * 0.11F + pair * 2 + i) * 0.09F;
                hook.zRot += (spread * 0.6F + twitch) * side;
                hook.xRot -= spread * 0.7F;
                ModelPart barb = child(hook, "barb" + (pair + 2) + "_" + SIDES[i]);
                if (barb != null) barb.xRot += spread * -0.6F + twitch;
            }
        }
    }

    private void wings(float age, float amount, float strike) {
        float beat = age * 0.7F;
        ModelPart body = find("body");
        for (int i = 0; i < 2; i++) {
            ModelPart wing = find("body/wing_" + SIDES[i]);
            if (wing == null) continue;
            float side = i == 0 ? 1 : -1;
            // the outer wing trails the inner one, which gives a smooth whip
            wing.zRot += (Mth.sin(beat) * 0.6F + 0.05F) * side;
            ModelPart tip = child(wing, "wingtip_" + SIDES[i]);
            if (tip != null) tip.zRot += Mth.sin(beat - 1.2F) * 0.55F * side;
            if (i == 0 && body != null) {
                body.y += Mth.cos(beat) * 1.2F;
                body.xRot += amount * 0.35F + strike * 0.5F;
            }
        }
    }

    private void nest(float age, float flinch) {
        ModelPart heart = find("heart");
        if (heart == null) return;
        // a double "lub-dub" beat
        float cycle = age % 30;
        float beat = cycle < 5 ? Mth.sin(cycle / 5 * Mth.PI)
                : cycle > 7 && cycle < 12 ? Mth.sin((cycle - 7) / 5 * Mth.PI) * 0.6F : 0;
        float size = 1 + beat * 0.14F + flinch * 0.1F;
        heart.xScale = size;
        heart.yScale = size;
        heart.zScale = size;
        for (int i = 0; i < 6; i++) {
            ModelPart rib = find("rib" + i + "/ribA" + i);
            if (rib != null) {
                float open = Mth.sin(age * 0.05F + i) * 0.06F + beat * 0.08F - flinch * 0.25F;
                rib.xRot -= open;
                ModelPart mid = child(rib, "ribB" + i);
                if (mid != null) mid.xRot += open * 0.6F;
            }
            ModelPart sac = find("sac" + i);
            if (sac != null) {
                float swell = 1 + Mth.sin(age * 0.13F + i * 2) * 0.1F;
                sac.xScale = swell;
                sac.yScale = swell;
                sac.zScale = swell;
            }
        }
    }

    private void podAndShip(float age) {
        for (int i = 0; i < 4; i++) {
            ModelPart fin = find("fin" + i + "/finA" + i);
            if (fin != null) fin.xRot += 0.15F + Mth.sin(age * 0.8F + i) * 0.1F;
        }
        for (int i = 0; i < 6; i++) {
            ModelPart tentacle = find("tent" + i);
            if (tentacle == null) continue;
            tentacle.xRot += Mth.sin(age * 0.04F + i) * 0.14F;
            tentacle.yRot += Mth.cos(age * 0.03F + i * 2) * 0.12F;
            ModelPart mid = child(tentacle, "tip" + i);
            if (mid == null) continue;
            mid.xRot += Mth.sin(age * 0.04F + i - 1.2F) * 0.22F;
            ModelPart end = child(mid, "end" + i);
            if (end == null) end = child(mid, "tipb" + i);
            if (end != null) end.xRot += Mth.sin(age * 0.04F + i - 2.4F) * 0.3F;
        }
    }
}
