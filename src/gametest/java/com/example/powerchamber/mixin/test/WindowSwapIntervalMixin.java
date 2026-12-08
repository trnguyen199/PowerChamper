package com.example.powerchamber.mixin.test;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowSwapIntervalMixin {
    @Inject(method = "swapBuffers", at = @At("HEAD"), cancellable = true)
    private void powerchamber$skipBlockingSwapInVisualTest(CallbackInfo ci) {
        if (Boolean.getBoolean("powerchamber.visualTest")) {
            RenderSystem.replayQueue();
            org.lwjgl.glfw.GLFW.glfwPollEvents();
            ci.cancel();
        }
    }
}
