package com.theswarm.client;

import com.theswarm.Particles;
import com.theswarm.TheSwarm;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = TheSwarm.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SwarmParticles {
    private SwarmParticles() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        //                                      size  life gravity drag  grow  glow  solid
        add(event, Particles.ICHOR.get(),      new Style(0.10F, 16, 0.9F, 0.96F, -0.5F, true, true));
        add(event, Particles.GORE.get(),       new Style(0.13F, 30, 1.1F, 0.97F, -0.3F, false, true));
        add(event, Particles.CLAW_SLASH.get(), new Style(0.55F, 6, 0.0F, 0.80F, 0.35F, true, false));
        add(event, Particles.SPORE.get(),      new Style(0.07F, 60, -0.01F, 0.95F, 0.0F, true, false));
        add(event, Particles.MIND.get(),       new Style(0.12F, 18, 0.0F, 0.90F, -0.4F, true, false));
        add(event, Particles.SCREAM.get(),     new Style(0.40F, 12, 0.0F, 0.96F, 2.2F, true, false));
        add(event, Particles.SPLASH.get(),     new Style(0.35F, 8, 0.0F, 0.80F, 1.0F, true, false));
        add(event, Particles.GLARE.get(),      new Style(0.09F, 8, 0.0F, 0.80F, -0.9F, true, false));
    }

    private record Style(float size, int life, float gravity, float drag, float grow, boolean glow, boolean solid) {}

    private static void add(RegisterParticleProvidersEvent event, SimpleParticleType type, Style style) {
        event.registerSpriteSet(type, sprites -> (kind, level, x, y, z, dx, dy, dz) ->
                new Mote(level, x, y, z, dx, dy, dz, sprites, style));
    }

    /** One animated sprite that falls, drifts, swells or shrinks according to its style. */
    private static final class Mote extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final Style style;

        Mote(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, Style style) {
            super(level, x, y, z);
            this.sprites = sprites;
            this.style = style;
            // keep exactly the velocity asked for, not the random kick particles start with
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.lifetime = (int) (style.life() * (0.75F + random.nextFloat() * 0.5F));
            this.quadSize = style.size() * (0.8F + random.nextFloat() * 0.4F);
            this.gravity = style.gravity();
            this.friction = style.drag();
            this.hasPhysics = style.solid();
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (!removed) setSpriteFromAge(sprites);
        }

        @Override
        public float getQuadSize(float partial) {
            float t = Math.min(1, (age + partial) / lifetime);
            return quadSize * Math.max(0, 1 + style.grow() * t);
        }

        @Override
        protected int getLightColor(float partial) {
            return style.glow() ? 0xF000F0 : super.getLightColor(partial);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
