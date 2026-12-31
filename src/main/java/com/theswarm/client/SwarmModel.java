package com.theswarm.client;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** One animated model class; parts are animated according to their names. */
public class SwarmModel<T extends Entity> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final List<Animated> legs = new ArrayList<>();
    private final List<Animated> arms = new ArrayList<>();

    private record Animated(ModelPart part, float phase, float side) {}

    public SwarmModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 2; i++) {
            find("leg_" + i + "_left", legs, i * Mth.PI, 1);
            find("leg_" + i + "_right", legs, i * Mth.PI + Mth.PI, -1);
        }
        find("arm_left", arms, 0, 1);
        find("body/arm_left", arms, 0, 1);
        find("arm_right", arms, 0, -1);
        find("body/arm_right", arms, 0, -1);
    }

    private void find(String path, List<Animated> list, float phase, float side) {
        ModelPart part = root;
        for (String name : path.split("/")) {
            part = child(part, name);
            if (part == null) return;
        }
        list.add(new Animated(part, phase, side));
    }

    private void flap(float age, String name, float side) {
        ModelPart wing = child(root, "wing_" + name);
        if (wing == null) return;
        wing.zRot += Mth.sin(age * 0.9F) * 0.55F * side;
        ModelPart tip = child(wing, "wingtip_" + name);
        if (tip != null) tip.zRot += Mth.sin(age * 0.9F - 0.9F) * 0.45F * side;
    }

    private static ModelPart child(ModelPart parent, String name) {
        try {
            return parent.getChild(name);
        } catch (NoSuchElementException e) {
            return null;
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (Animated leg : legs) {
            float wave = Mth.cos(swing * 0.9F + leg.phase) * amount;
            if (child(root, "head") != null) {
                // insect legs sweep and lift
                leg.part.yRot += wave * 0.6F * leg.side;
                leg.part.zRot -= Math.max(0, Mth.sin(swing * 0.9F + leg.phase)) * amount * 0.4F * leg.side;
            } else {
                leg.part.xRot += wave * 0.9F;
            }
        }
        for (Animated arm : arms) {
            arm.part.xRot += Mth.sin(age * 0.08F) * 0.06F;
            if (attackTime > 0) arm.part.xRot -= Mth.sin(attackTime * Mth.PI) * 1.4F;
        }
        ModelPart head = child(root, "head");
        ModelPart body = child(root, "body");
        if (head == null && body != null) head = child(body, "head");
        if (head != null) {
            head.yRot += headYaw * Mth.DEG_TO_RAD * 0.8F;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        }
        ModelPart tail = child(root, "tail");
        if (tail != null) {
            tail.yRot += Mth.sin(age * 0.1F) * 0.25F;
            tail.getChild("tail2").yRot += Mth.sin(age * 0.1F - 1) * 0.3F;
        }
        ModelPart heart = child(root, "heart");
        if (heart != null) {
            float beat = 1 + Math.max(0, Mth.sin(age * 0.21F)) * 0.12F;
            heart.xScale = beat;
            heart.yScale = beat;
            heart.zScale = beat;
        }
        for (int i = 0; i < 6; i++) {
            ModelPart tent = child(root, "tent" + i);
            if (tent != null) tent.xRot += Mth.sin(age * 0.04F + i) * 0.15F;
        }
        flap(age, "left", 1);
        flap(age, "right", -1);
    }
}
