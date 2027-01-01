package com.theswarm.client;

import com.theswarm.entity.GenestealerHybrid;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.VillagerHeadModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** The vanilla villager or pillager shape, moving a little wrongly. */
public class HybridModel extends HierarchicalModel<GenestealerHybrid> implements VillagerHeadModel {
    private final ModelPart root;
    private final List<ModelPart> all;
    final ModelPart head;
    final ModelPart body;
    private final ModelPart arms, rightLeg, leftLeg, rightArm, leftArm;

    public HybridModel(ModelPart root, boolean pillager) {
        this.root = root;
        this.all = root.getAllParts().toList();
        head = root.getChild("head");
        body = root.getChild("body");
        arms = root.getChild("arms");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        rightArm = pillager ? root.getChild("right_arm") : null;
        leftArm = pillager ? root.getChild("left_arm") : null;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void hatVisible(boolean visible) {
        head.visible = visible;
        head.getChild("hat").visible = visible;
    }

    @Override
    public void setupAnim(GenestealerHybrid mob, float swing, float amount, float age, float headYaw, float headPitch) {
        for (ModelPart part : all) part.resetPose();
        amount = Math.min(1, amount);
        float strike = Mth.sin(mob.attackProgress(age - mob.tickCount) * Mth.PI);

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // the tell: every few seconds the head snaps sideways and back
        float cycle = (age + mob.getId() * 13) % 110;
        if (cycle < 8) head.zRot += Mth.sin(cycle / 8 * Mth.PI) * 0.35F;

        rightLeg.xRot = Mth.cos(swing * 0.6662F) * 0.8F * amount;
        leftLeg.xRot = Mth.cos(swing * 0.6662F + Mth.PI) * 0.8F * amount;
        body.y += Mth.abs(Mth.sin(swing * 0.6662F)) * amount * 0.5F;

        if (rightArm != null) {
            // pillagers fight with their arms unfolded
            arms.visible = false;
            head.getChild("hat").visible = false;
            float idle = Mth.sin(age * 0.07F) * 0.05F;
            rightArm.xRot = Mth.cos(swing * 0.6662F + Mth.PI) * amount - strike * 1.9F + idle;
            leftArm.xRot = Mth.cos(swing * 0.6662F) * amount - strike * 1.1F - idle;
        } else {
            arms.xRot += Mth.sin(age * 0.07F) * 0.04F - strike * 1.1F;
        }
    }
}
