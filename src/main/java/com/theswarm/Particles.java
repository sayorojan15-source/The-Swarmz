package com.theswarm;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Particles {
    private Particles() {}

    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, TheSwarm.ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICHOR = simple("ichor");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GORE = simple("gore");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CLAW_SLASH = simple("claw_slash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE = simple("spore");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIND = simple("mind");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SCREAM = simple("scream");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPLASH = simple("splash");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLARE = simple("glare");

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> simple(String name) {
        return TYPES.register(name, () -> new SimpleParticleType(false));
    }
}
