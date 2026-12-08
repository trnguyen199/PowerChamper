package com.example.powerchamber.mixin.client;

import com.example.powerchamber.client.ChargeZoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void powerchamber$chargeZoom(Camera camera, float tickDelta, boolean changingFov,
                                         CallbackInfoReturnable<Double> callback) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (changingFov && client.player != null && camera.getFocusedEntity() == client.player
                && client.options.getPerspective().isFirstPerson()) {
            callback.setReturnValue(callback.getReturnValue() * ChargeZoom.multiplier(tickDelta));
        }
    }
}
