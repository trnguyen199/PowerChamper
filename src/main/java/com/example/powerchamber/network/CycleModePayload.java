package com.example.powerchamber.network;

import com.example.powerchamber.PowerChamberMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record CycleModePayload() implements CustomPayload {
    public static final Id<CycleModePayload> ID = new Id<>(PowerChamberMod.id("cycle_mode"));
    public static final PacketCodec<RegistryByteBuf, CycleModePayload> CODEC =
            PacketCodec.unit(new CycleModePayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
