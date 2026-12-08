package com.example.powerchamber.network;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.item.PowerChamberItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class ModNetworking {
    public static void initialize() {
        PayloadTypeRegistry.playC2S().register(CycleModePayload.ID, CycleModePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(CameraShakePayload.ID, CameraShakePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CycleModePayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayerEntity player = context.player();
                    ItemStack stack = player.getMainHandStack();
                    if (!stack.isOf(ModItems.POWER_CHAMBER)) {
                        stack = player.getOffHandStack();
                    }
                    if (stack.isOf(ModItems.POWER_CHAMBER) && !player.isUsingItem()) {
                        PowerChamberItem.cycleMode(player.getWorld(), player, stack);
                    }
                }));
    }

    public static void broadcastCameraShake(ServerWorld world, Vec3d center, float intensity, int durationTicks, double maxRange) {
        if (intensity <= 0.0F || durationTicks <= 0) {
            return;
        }
        CameraShakePayload payload = new CameraShakePayload(center.x, center.y, center.z, intensity, durationTicks);
        double maxDistSq = maxRange * maxRange;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.squaredDistanceTo(center) <= maxDistSq) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    private ModNetworking() {
    }
}
