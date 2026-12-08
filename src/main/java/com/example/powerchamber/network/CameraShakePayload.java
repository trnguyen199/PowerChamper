package com.example.powerchamber.network;

import com.example.powerchamber.PowerChamberMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record CameraShakePayload(double x, double y, double z, float intensity, int durationTicks)
        implements CustomPayload {
    public static final Id<CameraShakePayload> ID = new Id<>(PowerChamberMod.id("camera_shake"));
    public static final PacketCodec<RegistryByteBuf, CameraShakePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, CameraShakePayload::x,
            PacketCodecs.DOUBLE, CameraShakePayload::y,
            PacketCodecs.DOUBLE, CameraShakePayload::z,
            PacketCodecs.FLOAT, CameraShakePayload::intensity,
            PacketCodecs.VAR_INT, CameraShakePayload::durationTicks,
            CameraShakePayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
