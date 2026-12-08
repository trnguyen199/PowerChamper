package com.example.powerchamber;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModComponents {
    public static final ComponentType<Integer> GUN_LEVEL = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            PowerChamberMod.id("gun_level"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.VAR_INT)
                    .build());

    public static final ComponentType<Integer> FIRING_MODE = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            PowerChamberMod.id("firing_mode"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.VAR_INT)
                    .build());

    public static final ComponentType<Float> HEAT = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            PowerChamberMod.id("heat"),
            ComponentType.<Float>builder()
                    .codec(Codec.FLOAT)
                    .packetCodec(PacketCodecs.FLOAT)
                    .build());

    public static final ComponentType<Long> OVERHEAT_UNTIL = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            PowerChamberMod.id("overheat_until"),
            ComponentType.<Long>builder()
                    .codec(Codec.LONG)
                    .packetCodec(PacketCodecs.VAR_LONG)
                    .build());

    public static final ComponentType<Long> LAST_HEAT_TICK = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            PowerChamberMod.id("last_heat_tick"),
            ComponentType.<Long>builder()
                    .codec(Codec.LONG)
                    .packetCodec(PacketCodecs.VAR_LONG)
                    .build());

    public static void initialize() {
    }

    private ModComponents() {
    }
}
