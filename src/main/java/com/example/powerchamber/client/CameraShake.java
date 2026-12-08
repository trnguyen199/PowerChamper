package com.example.powerchamber.client;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.PowerChamberConfig;
import com.example.powerchamber.item.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class CameraShake {
    private static final class ShakeInstance {
        final float initialIntensity;
        final int duration;
        int age;

        ShakeInstance(float initialIntensity, int duration) {
            this.initialIntensity = initialIntensity;
            this.duration = duration;
        }

        float currentStrength(float tickDelta) {
            float t = MathHelper.clamp((age + tickDelta) / duration, 0.0F, 1.0F);
            return initialIntensity * (1.0F - t) * (1.0F - t);
        }
    }

    private static final List<ShakeInstance> ACTIVE = new ArrayList<>();
    private static float chargeTremblePrev;
    private static float chargeTrembleCurrent;
    private static int tickCount;

    public static void addImpactShake(Vec3d sourcePos, float baseIntensity, int durationTicks) {
        if (!PowerChamberConfig.get().enableCameraShake) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        double distance = client.player.getPos().distanceTo(sourcePos);
        double maxDist = Math.max(48.0, baseIntensity * 140.0);
        if (distance > maxDist) {
            return;
        }
        float attenuation = (float) Math.pow(1.0 - distance / maxDist, 1.35);
        float effective = baseIntensity * attenuation;
        if (effective > 0.02F) {
            ACTIVE.add(new ShakeInstance(effective, Math.max(4, durationTicks)));
        }
    }

    public static void tick(MinecraftClient client) {
        tickCount++;
        chargeTremblePrev = chargeTrembleCurrent;

        if (client.player == null || client.world == null || client.isPaused()) {
            ACTIVE.clear();
            chargeTremblePrev = chargeTrembleCurrent = 0.0F;
            return;
        }

        for (Iterator<ShakeInstance> it = ACTIVE.iterator(); it.hasNext();) {
            ShakeInstance instance = it.next();
            instance.age++;
            if (instance.age >= instance.duration) {
                it.remove();
            }
        }

        float targetTremble = 0.0F;
        if (PowerChamberConfig.get().enableCameraShake
                && client.player.isUsingItem()
                && client.player.getActiveItem().isOf(ModItems.POWER_CHAMBER)) {
            ItemStack active = client.player.getActiveItem();
            FiringMode mode = GunTuning.getFiringMode(active);
            float progress = GunTuning.chargeProgress(client.player.getItemUseTime(), mode);
            int stage = GunTuning.chargeStage(progress);
            if (stage >= 3) {
                // Stage 3 (6-9s) and Full Power: subtle rising camera tremble
                float stageProgress = MathHelper.clamp((progress - 2.0F / 3.0F) * 3.0F, 0.0F, 1.0F);
                int level = GunTuning.getGunLevel(active);
                float levelBoost = level >= 5 ? 1.35F : 1.0F;
                targetTremble = (0.12F + 0.26F * stageProgress) * levelBoost;
            }
        }
        chargeTrembleCurrent = MathHelper.lerp(0.25F, chargeTrembleCurrent, targetTremble);
    }

    public static float totalIntensity(float tickDelta) {
        if (!PowerChamberConfig.get().enableCameraShake) {
            return 0.0F;
        }
        float sum = MathHelper.lerp(tickDelta, chargeTremblePrev, chargeTrembleCurrent);
        for (ShakeInstance instance : ACTIVE) {
            sum += instance.currentStrength(tickDelta);
        }
        return Math.min(sum, 3.2F);
    }

    public static float pitchOffset(float tickDelta) {
        float amp = totalIntensity(tickDelta);
        if (amp <= 0.001F) {
            return 0.0F;
        }
        float time = tickCount + tickDelta;
        return (float) (Math.sin(time * 1.9) * 0.85 + Math.cos(time * 3.3) * 0.45) * amp;
    }

    public static float yawOffset(float tickDelta) {
        float amp = totalIntensity(tickDelta);
        if (amp <= 0.001F) {
            return 0.0F;
        }
        float time = tickCount + tickDelta;
        return (float) (Math.cos(time * 2.3) * 0.75 + Math.sin(time * 4.1) * 0.35) * amp;
    }

    private CameraShake() {
    }
}
