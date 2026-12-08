package com.example.powerchamber.effect;

import com.example.powerchamber.PowerChamberMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModParticles {
    public static final SimpleParticleType ENERGY_GREEN = register("energy_green");
    public static final SimpleParticleType ENERGY_GOLD = register("energy_gold");
    public static final SimpleParticleType ENERGY_RED = register("energy_red");
    public static final SimpleParticleType BLAST_SMOKE = register("blast_smoke");

    private static SimpleParticleType register(String name) {
        return Registry.register(Registries.PARTICLE_TYPE, PowerChamberMod.id(name), FabricParticleTypes.simple());
    }

    public static void initialize() {
    }

    private ModParticles() {
    }
}
