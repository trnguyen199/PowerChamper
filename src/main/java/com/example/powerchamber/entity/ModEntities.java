package com.example.powerchamber.entity;

import com.example.powerchamber.PowerChamberMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    public static final EntityType<PowerProjectileEntity> POWER_PROJECTILE =
            Registry.register(
                    Registries.ENTITY_TYPE,
                    PowerChamberMod.id("power_projectile"),
                    EntityType.Builder.<PowerProjectileEntity>create(
                            PowerProjectileEntity::new, SpawnGroup.MISC
                    ).dimensions(0.35F, 0.35F).maxTrackingRange(12).trackingTickInterval(1).build()
            );

    public static void initialize() {
    }

    private ModEntities() {
    }
}
