package com.theswarm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theswarm.TheSwarm;
import com.theswarm.entity.DropPod;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theswarm.entity.GenestealerHybrid;
import com.theswarm.entity.Mawlock;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.util.Mth;
import com.theswarm.entity.Sunderwyrm;
import com.theswarm.entity.Veilstalker;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

public final class SwarmRenderers {
    private SwarmRenderers() {}

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "textures/entity/" + name + ".png");
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, name), "main");
    }

    public static class Creature<T extends Mob> extends MobRenderer<T, SwarmModel<T>> {
        private final ResourceLocation texture;

        public Creature(EntityRendererProvider.Context context, String name, float shadow) {
            super(context, new SwarmModel<>(context.bakeLayer(layer(name))), shadow);
            this.texture = texture(name);
            addLayer(new Glow<>(this, texture(name + "_glow")));
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }

    private static class Glow<T extends Mob> extends EyesLayer<T, SwarmModel<T>> {
        private final RenderType type;

        Glow(RenderLayerParent<T, SwarmModel<T>> parent, ResourceLocation texture) {
            super(parent);
            this.type = RenderType.eyes(texture);
        }

        @Override
        public RenderType renderType() {
            return type;
        }

        /** The lights breathe, each creature out of step with the next, and flare when it strikes or is hit. */
        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float swing, float amount,
                float partial, float age, float headYaw, float headPitch) {
            if (mob.isInvisible()) return;
            float level = 0.86F + 0.14F * Mth.sin(age * 0.13F + mob.getId());
            if (mob.hurtTime > 0 || mob instanceof com.theswarm.entity.SwarmMob swarm && swarm.attackProgress(partial) > 0) {
                level = 1;
            }
            // and gutter out as it dies
            if (mob.deathTime > 0) level *= Math.max(0, 1 - mob.deathTime / 16.0F) * (mob.deathTime % 4 < 2 ? 1 : 0.4F);
            int shade = (int) (255 * level);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(type), 15728640, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | shade << 16 | shade << 8 | shade);
        }
    }

    /** While cloaked only a faint shimmer and the eyes can be seen. */
    public static class Cloaked extends MobRenderer<Veilstalker, SwarmModel<Veilstalker>> {
        private static final int SHIMMER = 0x2CC8E0FF;

        public Cloaked(EntityRendererProvider.Context context) {
            super(context, new SwarmModel<>(context.bakeLayer(layer("veilstalker"))), 0.6F);
            RenderType eyes = RenderType.eyes(texture("veilstalker_glow"));
            addLayer(new EyesLayer<Veilstalker, SwarmModel<Veilstalker>>(this) {
                @Override
                public RenderType renderType() {
                    return eyes;
                }

                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Veilstalker mob, float swing,
                        float amount, float partial, float age, float headYaw, float headPitch) {
                    // the eyes stay solid however faint the body is
                    int tint = getParentModel().tint;
                    getParentModel().tint = -1;
                    super.render(pose, buffers, light, mob, swing, amount, partial, age, headYaw, headPitch);
                    getParentModel().tint = tint;
                }
            });
        }

        @Override
        public void render(Veilstalker mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            model.tint = mob.isCloaked() ? SHIMMER : -1;
            shadowRadius = mob.isCloaked() ? 0 : 0.6F;
            super.render(mob, yaw, partial, pose, buffers, light);
        }

        @Override
        protected RenderType getRenderType(Veilstalker mob, boolean visible, boolean translucent, boolean glowing) {
            return mob.isCloaked() ? RenderType.entityTranslucent(getTextureLocation(mob))
                    : super.getRenderType(mob, visible, translucent, glowing);
        }

        @Override
        public ResourceLocation getTextureLocation(Veilstalker mob) {
            return texture("veilstalker");
        }
    }

    /** A vanilla villager or pillager, with the brood's changes added over the top. */
    public static class Hybrid extends MobRenderer<GenestealerHybrid, HybridModel> {
        private final ResourceLocation texture;

        public Hybrid(EntityRendererProvider.Context context, boolean pillager) {
            super(context, new HybridModel(context.bakeLayer(pillager ? ModelLayers.PILLAGER : ModelLayers.VILLAGER), pillager), 0.5F);
            texture = ResourceLocation.withDefaultNamespace(pillager
                    ? "textures/entity/illager/pillager.png" : "textures/entity/villager/villager.png");
            if (!pillager) addLayer(new VillagerProfessionLayer<>(this, context.getResourceManager(), "villager"));
            addLayer(new Growths(this, context.bakeLayer(layer("hybrid_growths"))));
        }

        @Override
        protected void scale(GenestealerHybrid mob, PoseStack pose, float partial) {
            pose.scale(0.9375F, 0.9375F, 0.9375F);
        }

        @Override
        public ResourceLocation getTextureLocation(GenestealerHybrid mob) {
            return texture;
        }
    }

    private static class Growths extends RenderLayer<GenestealerHybrid, HybridModel> {
        private final ModelPart head, body, arm, fore;

        Growths(RenderLayerParent<GenestealerHybrid, HybridModel> parent, ModelPart root) {
            super(parent);
            head = root.getChild("head");
            body = root.getChild("body");
            arm = body.getChild("extra_arm");
            fore = arm.getChild("extra_fore");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GenestealerHybrid mob, float swing,
                float amount, float partial, float age, float headYaw, float headPitch) {
            if (mob.isInvisible()) return;
            head.copyFrom(getParentModel().head);
            body.copyFrom(getParentModel().body);
            arm.resetPose();
            fore.resetPose();
            float strike = Mth.sin(mob.attackProgress(partial) * Mth.PI);
            // the third arm is never quite still
            arm.xRot += Mth.sin(age * 0.11F) * 0.15F - strike * 2.0F;
            arm.zRot += Mth.sin(age * 0.07F) * 0.12F;
            fore.xRot += Mth.sin(age * 0.17F) * 0.25F + strike * 1.1F;
            int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
            VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(texture("hybrid_growths")));
            head.render(pose, skin, light, overlay);
            body.render(pose, skin, light, overlay);
            head.render(pose, buffers.getBuffer(RenderType.eyes(texture("hybrid_growths_glow"))), 15728640, OverlayTexture.NO_OVERLAY);
        }
    }

    public static class Titan extends MobRenderer<Mawlock, MawlockModel> {
        public Titan(EntityRendererProvider.Context context) {
            super(context, new MawlockModel(context.bakeLayer(layer("mawlock"))), 3.2F);
        }

        @Override
        protected void scale(Mawlock mob, PoseStack pose, float partial) {
            float size = Mawlock.RENDER_SCALE;
            pose.scale(size, size, size);
        }

        /** No sideways flip on death: the model has its own collapse. */
        @Override
        protected float getFlipDegrees(Mawlock mob) {
            return 0;
        }

        @Override
        public ResourceLocation getTextureLocation(Mawlock mob) {
            return texture("mawlock");
        }
    }

    /** Hidden entirely while tunneling. */
    public static class Wyrm extends Creature<Sunderwyrm> {
        public Wyrm(EntityRendererProvider.Context context) {
            super(context, "sunderwyrm", 2.2F);
        }

        @Override
        public void render(Sunderwyrm wyrm, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (wyrm.action() != Sunderwyrm.UNDER) super.render(wyrm, yaw, partial, pose, buffers, light);
        }
    }

    public static class Pod extends EntityRenderer<DropPod> {
        private final SwarmModel<DropPod> model;

        private final SwarmModel<DropPod> meteor;

        public Pod(EntityRendererProvider.Context context) {
            super(context);
            this.meteor = new SwarmModel<>(context.bakeLayer(layer("meteor")));
            this.model = new SwarmModel<>(context.bakeLayer(layer("drop_pod")));
        }

        @Override
        public void render(DropPod pod, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            String kind = pod.isAsteroid() ? "meteor" : "drop_pod";
            SwarmModel<DropPod> model = pod.isAsteroid() ? meteor : this.model;
            pose.pushPose();
            pose.translate(0, 1.5, 0);
            pose.mulPose(Axis.YP.rotationDegrees((pod.tickCount + partial) * 9));
            float size = pod.isTitan() ? 3.2F : 1.3F;
            pose.scale(-size, -size, size);
            pose.translate(0, -0.75, 0);
            model.setupAnim(pod, 0, 0, pod.tickCount + partial, 0, 0);
            model.renderToBuffer(pose, buffers.getBuffer(model.renderType(texture(kind))), light, OverlayTexture.NO_OVERLAY);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture(kind + "_glow"))), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(pod, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(DropPod pod) {
            return texture("drop_pod");
        }
    }
}
