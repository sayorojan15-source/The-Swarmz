package com.theswarm.client;

import com.theswarm.entity.Mawlock;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Hand-animated six-legged rig. Left is +x, forward is -z, and y points down. */
public class MawlockModel extends HierarchicalModel<Mawlock> {
    private static final String[] SIDES = {"left", "right"};
    private static final String[] PAIRS = {"front", "mid", "rear"};

    private final ModelPart root;
    private final List<ModelPart> all;
    private final ModelPart body, neck, neck2, head;
    private final ModelPart[] tail = new ModelPart[5];
    private final ModelPart[] jaw = new ModelPart[2];
    private final ModelPart[] mandible = new ModelPart[2];
    private final ModelPart[] mandibleTip = new ModelPart[2];
    // [pair][side]
    private final ModelPart[][] leg = new ModelPart[3][2];
    private final ModelPart[][] femur = new ModelPart[3][2];
    private final ModelPart[][] tibia = new ModelPart[3][2];
    private final ModelPart[][] tarsus = new ModelPart[3][2];
    private final ModelPart[] scythe = new ModelPart[2];

    public MawlockModel(ModelPart root) {
        this.root = root;
        this.all = root.getAllParts().toList();
        body = root.getChild("body");
        neck = body.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        ModelPart link = body;
        for (int i = 0; i < 5; i++) {
            link = link.getChild("tail" + i);
            tail[i] = link;
        }
        for (int s = 0; s < 2; s++) {
            jaw[s] = head.getChild("jaw_" + SIDES[s]);
            mandible[s] = head.getChild("mandible_" + SIDES[s]);
            mandibleTip[s] = mandible[s].getChild("mandtip_" + SIDES[s]);
            for (int p = 0; p < 3; p++) {
                String id = PAIRS[p] + "_" + SIDES[s];
                leg[p][s] = root.getChild("leg_" + id);
                femur[p][s] = leg[p][s].getChild("femur_" + id);
                tibia[p][s] = femur[p][s].getChild("tibia_" + id);
                tarsus[p][s] = tibia[p][s].getChild("tarsus_" + id);
            }
            scythe[s] = tibia[0][s].getChild("scythe_front_" + SIDES[s]);
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 0 to 1 over the wind-up, snaps to -0.6 at the hit, then eases back to 0. */
    private static float swingCurve(float t, float wind, float hit, float end) {
        if (t < wind) return ease(t / wind);
        if (t < hit) return Mth.lerp((t - wind) / (hit - wind), 1.0F, -0.6F);
        return Mth.lerp(ease((t - hit - 4) / (end - hit - 4)), -0.6F, 0.0F);
    }

    /** Raises a leg by the given angle, mirrored for the right side. */
    private void raise(int pair, int side, float angle) {
        leg[pair][side].zRot -= angle * (side == 0 ? 1 : -1);
    }

    /** Swings a leg forward around the vertical axis. */
    private void sweep(int pair, int side, float angle) {
        leg[pair][side].yRot += angle * (side == 0 ? 1 : -1);
    }

    private void bend(int pair, int side, float angle) {
        tibia[pair][side].zRot += angle * (side == 0 ? 1 : -1);
    }

    @Override
    public void setupAnim(Mawlock mob, float swing, float amount, float age, float headYaw, float headPitch) {
        for (ModelPart part : all) part.resetPose();
        float partial = age - mob.tickCount;
        amount = Math.min(1, amount);

        idle(age, 1 - amount);
        walk(swing, amount, mob.isSprinting());
        float turn = Math.min(1, Math.abs(Mth.wrapDegrees(mob.yBodyRot - mob.yBodyRotO)) / 3.0F);
        if (turn > 0.05F) turn(age, turn * (1 - amount * 0.7F));

        head.yRot += headYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.4F;

        float t = mob.actionTime(partial);
        switch (mob.action()) {
            case Mawlock.CLAW_LEFT -> claw(t, 0);
            case Mawlock.CLAW_RIGHT -> claw(t, 1);
            case Mawlock.BITE -> bite(t);
            case Mawlock.TAIL -> tailSwing(t);
            case Mawlock.STOMP -> stomp(t);
            default -> { }
        }
        if (mob.deathTime > 0) death(mob.deathTime + partial);
    }

    private void idle(float age, float calm) {
        float breathe = Mth.sin(age * 0.06F);
        body.xScale = 1 + breathe * 0.015F;
        body.yScale = 1 + breathe * 0.025F;
        body.y += breathe * 0.7F;
        neck.xRot += Mth.sin(age * 0.045F) * 0.05F;
        neck.yRot += Mth.sin(age * 0.027F) * 0.12F * calm;
        head.zRot += Mth.sin(age * 0.033F) * 0.07F;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1 : -1;
            float chew = Mth.sin(age * 0.17F + s) * 0.08F + Math.max(0, Mth.sin(age * 0.05F)) * 0.1F;
            mandible[s].yRot += chew * side;
            mandibleTip[s].yRot -= chew * side * 0.5F;
            jaw[s].yRot -= Math.max(0, Mth.sin(age * 0.08F)) * 0.07F * side;
            // now and then one leg shifts its footing
            for (int p = 0; p < 3; p++) {
                float cycle = (age + (p * 2 + s) * 41) % 250;
                if (cycle < 20) raise(p, s, Mth.sin(cycle / 20 * Mth.PI) * 0.09F * calm);
            }
        }
        for (int i = 0; i < 5; i++) tail[i].yRot += Mth.sin(age * 0.05F - i * 0.7F) * 0.06F;
    }

    private void walk(float swing, float amount, boolean running) {
        if (amount < 0.01F) return;
        float pace = swing * (running ? 0.55F : 0.4F);
        float reach = (running ? 0.36F : 0.24F) * amount;
        float height = (running ? 0.3F : 0.2F) * amount;
        for (int p = 0; p < 3; p++) {
            for (int s = 0; s < 2; s++) {
                // tripod gait: front and rear of one side move with the middle of the other
                float phase = pace + ((p + s) % 2) * Mth.PI;
                float lift = Math.max(0, -Mth.sin(phase));
                sweep(p, s, Mth.cos(phase) * reach);
                raise(p, s, lift * height);
                bend(p, s, lift * height * 0.8F);
                tarsus[p][s].xRot += lift * height * 0.5F;
            }
        }
        body.y += Math.abs(Mth.cos(pace)) * amount * (running ? 2.6F : 1.4F);
        body.zRot += Mth.sin(pace) * amount * (running ? 0.05F : 0.03F);
        body.yRot += Mth.cos(pace) * amount * 0.035F;
        neck.xRot += Mth.cos(pace * 2) * amount * 0.05F;
        if (running) {
            body.xRot += 0.07F * amount;
            neck.xRot += 0.18F * amount;
        }
        for (int i = 0; i < 5; i++) tail[i].yRot += Mth.sin(pace - i * 0.8F) * amount * 0.12F;
    }

    private void turn(float age, float strength) {
        for (int p = 0; p < 3; p++) {
            for (int s = 0; s < 2; s++) {
                float phase = age * 0.55F + ((p + s) % 2) * Mth.PI;
                float lift = Math.max(0, Mth.sin(phase));
                raise(p, s, lift * 0.2F * strength);
                sweep(p, s, Mth.cos(phase) * 0.12F * strength * (s == 0 ? 1 : -1));
            }
        }
        for (int i = 0; i < 5; i++) tail[i].yRot += Mth.sin(age * 0.2F - i * 0.6F) * 0.1F * strength;
    }

    private void claw(float t, int s) {
        float c = swingCurve(t, 13, 17, 32);
        float up = Math.max(0, c);
        float down = Math.max(0, -c);
        float side = s == 0 ? 1 : -1;
        leg[0][s].xRot -= up * 0.75F - down * 0.22F;
        raise(0, s, up * 0.35F);
        sweep(0, s, -up * 0.45F + down * 0.75F);
        scythe[s].xRot -= up * 0.6F - down * 0.5F;
        bend(0, s, up * 0.3F);
        body.zRot += up * 0.09F * side;
        body.yRot += (up * 0.14F - down * 0.2F) * side;
        body.xRot -= up * 0.07F;
        neck.yRot -= down * 0.25F * side;
    }

    private void bite(float t) {
        float wind = t < 11 ? ease(t / 11) : t < 14 ? 1 - (t - 11) / 3 : 0;
        float lunge = t < 11 ? 0 : t < 14 ? (t - 11) / 3 : 1 - ease((t - 17) / 9);
        float gape = t < 14 ? ease(t / 9) : 1 - ease((t - 14) / 3);
        neck.xRot += -wind * 0.4F + lunge * 0.42F;
        neck2.xRot += -wind * 0.15F + lunge * 0.2F;
        head.xRot -= lunge * 0.35F;
        neck.z += wind * 3 - lunge * 7;
        body.z += wind * 2 - lunge * 5;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1 : -1;
            jaw[s].yRot -= gape * 0.6F * side;
            mandible[s].yRot -= gape * 0.7F * side - (t > 14 && t < 20 ? 0.35F * side : 0);
        }
    }

    private void tailSwing(float t) {
        float c = swingCurve(t, 14, 19, 34);
        for (int i = 0; i < 5; i++) {
            tail[i].yRot += c * (0.34F + i * 0.05F);
            tail[i].xRot += Math.max(0, c) * 0.06F;
        }
        body.yRot -= c * 0.18F;
        neck.yRot += c * 0.3F;
    }

    private void stomp(float t) {
        float up = t < 16 ? ease(t / 16) : t < 19 ? 1 - (t - 16) / 3 : 0;
        float shock = t >= 19 ? Math.max(0, 1 - (t - 19) / 10) : 0;
        // rears onto the back four legs, then drives both forelimbs into the ground
        for (int s = 0; s < 2; s++) {
            leg[0][s].xRot -= up * 0.6F;
            raise(0, s, up * 0.5F);
            bend(0, s, up * 0.25F);
            scythe[s].xRot -= up * 0.35F;
            raise(1, s, -shock * 0.08F);
        }
        body.xRot -= up * 0.16F;
        body.y += -up * 4 + shock * 5;
        neck.xRot += -up * 0.2F + shock * 0.3F;
        for (int i = 0; i < 5; i++) tail[i].xRot -= up * 0.05F;
    }

    private void death(float t) {
        // staggers, then the legs give way and it rolls onto the ground
        float stagger = t < 30 ? Mth.sin(t * 0.45F) * (t / 30) : Math.max(0, 1 - (t - 30) / 12) * Mth.sin(t * 0.45F);
        float fall = ease((t - 24) / 36);
        float drop = fall * fall * 40;
        body.zRot += stagger * 0.12F + fall * 0.24F;
        body.xRot += fall * 0.1F;
        body.y += drop;
        for (int p = 0; p < 3; p++) {
            for (int s = 0; s < 2; s++) {
                leg[p][s].y += drop;
                // one side buckles first
                float give = ease((t - 24 - s * 7 - p * 3) / 34);
                raise(p, s, give * 0.72F);
                bend(p, s, give * 0.12F);
                sweep(p, s, stagger * 0.12F + give * (p - 1) * 0.15F);
            }
        }
        neck.xRot += ease((t - 40) / 25) * 0.65F + stagger * 0.2F;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1 : -1;
            jaw[s].yRot -= ease((t - 35) / 30) * 0.35F * side;
        }
        for (int i = 0; i < 5; i++) tail[i].xRot -= ease((t - 30 - i * 3) / 30) * 0.1F;
    }
}
