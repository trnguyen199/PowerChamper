package com.example.powerchamber.mixin.client;

import com.example.powerchamber.client.CameraShake;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private float pitch;

    @Shadow
    private float yaw;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void powerchamber$applyCameraShake(BlockView area, Entity focusedEntity, boolean thirdPerson,
                                               boolean inverseView, float tickDelta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && focusedEntity == client.player && !client.isPaused()) {
            float dPitch = CameraShake.pitchOffset(tickDelta);
            float dYaw = CameraShake.yawOffset(tickDelta);
            if (Math.abs(dPitch) > 0.001F || Math.abs(dYaw) > 0.001F) {
                setRotation(this.yaw + dYaw, this.pitch + dPitch);
            }
        }
    }
}
