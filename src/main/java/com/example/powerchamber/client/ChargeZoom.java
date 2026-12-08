package com.example.powerchamber.client;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.item.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/** Changes the rendered camera FOV without editing the player's FOV setting. */
public final class ChargeZoom {
    private static float previous;
    private static float current;

    public static void tick(MinecraftClient client) {
        previous = current;
        if (client.player == null || client.world == null) {
            previous = current = 0;
            return;
        }
        boolean charging = client.player.isAlive() && !client.player.isSpectator()
                && client.player.isUsingItem() && client.player.getActiveItem().isOf(ModItems.POWER_CHAMBER);
        float target = 0.0F;
        if (charging) {
            ItemStack stack = client.player.getActiveItem();
            FiringMode mode = GunTuning.getFiringMode(stack);
            target = GunTuning.chargeProgress(client.player.getItemUseTime(), mode);
        }
        current = MathHelper.lerp(charging ? 0.18F : 0.3F, current, target);
        if (!charging && current < 0.001F) {
            current = 0;
        }
    }

    public static float multiplier(float tickDelta) {
        float amount = MathHelper.lerp(MathHelper.clamp(tickDelta, 0, 1), previous, current);
        return 1.0F - amount * 0.18F;
    }

    private ChargeZoom() {
    }
}
