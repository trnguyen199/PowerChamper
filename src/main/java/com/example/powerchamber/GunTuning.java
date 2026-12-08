package com.example.powerchamber;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/** Shared weapon values. Twenty game ticks equal one second. */
public final class GunTuning {
    public static final int CHARGE_SECONDS = 9;
    public static final int CHARGE_TICKS = CHARGE_SECONDS * 20;
    public static final int SHOCKWAVE_CHARGE_TICKS = 30; // 1.5 seconds fast charge
    public static final int MIN_BLAST_RADIUS = 5;
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 6;
    public static final int DEFAULT_LEVEL = 4;
    public static final int NORMAL_COOLDOWN = 12;
    public static final int CHARGED_COOLDOWN = 60;
    public static final int PROJECTILE_MAX_AGE = 400;
    public static final double PROJECTILE_MAX_DISTANCE = 1024.0;
    public static final float MAX_HEAT = 100.0F;
    public static final float COOLING_PER_TICK = 0.25F; // 5% per second passive cooling

    // Indexed by level - 1. Level 4 is the original weapon: 5-30 partial, 100 full.
    private static final int[] PARTIAL_MAX_RADIUS = {20, 25, 30, 30, 40, 50};
    private static final int[] CHARGED_RADIUS = {50, 60, 80, 100, 130, 160};

    public static int clampLevel(int level) {
        return MathHelper.clamp(level, MIN_LEVEL, MAX_LEVEL);
    }

    public static int maxChargeSeconds() {
        return PowerChamberConfig.get().maxChargeSeconds;
    }

    public static int maxChargeSeconds(FiringMode mode) {
        if (mode == FiringMode.SHOCKWAVE) {
            return 2;
        }
        return maxChargeSeconds();
    }

    public static int maxChargeTicks() {
        return maxChargeSeconds() * 20;
    }

    public static int maxChargeTicks(FiringMode mode) {
        if (mode == FiringMode.SHOCKWAVE) {
            return SHOCKWAVE_CHARGE_TICKS;
        }
        return maxChargeTicks();
    }

    public static int partialMaxRadius(int level) {
        return PARTIAL_MAX_RADIUS[clampLevel(level) - 1];
    }

    public static int chargedRadius(int level) {
        return CHARGED_RADIUS[clampLevel(level) - 1];
    }

    public static float chargeProgress(int useTicks) {
        return chargeProgress(useTicks, FiringMode.DESTRUCTION_SPHERE);
    }

    public static float chargeProgress(int useTicks, FiringMode mode) {
        int maxTicks = Math.max(1, maxChargeTicks(mode));
        return MathHelper.clamp(useTicks / (float) maxTicks, 0.0F, 1.0F);
    }

    public static int chargeStage(float progress) {
        if (progress >= 1.0F) {
            return 4;
        }
        if (progress >= 2.0F / 3.0F) {
            return 3; // 6-9s: lightning + screen tremble
        }
        if (progress >= 1.0F / 3.0F) {
            return 2; // 3-6s: glowing barrel + rising whine
        }
        return 1; // 0-3s: small gathering particles
    }

    public static int blastRadius(int level, int useTicks) {
        int gunLevel = clampLevel(level);
        int maxTicks = maxChargeTicks();
        if (useTicks >= maxTicks) {
            return chargedRadius(gunLevel);
        }
        float partial = MathHelper.clamp(useTicks / (float) Math.max(1, maxTicks - 1), 0, 1);
        return MIN_BLAST_RADIUS
                + Math.round((partialMaxRadius(gunLevel) - MIN_BLAST_RADIUS) * partial);
    }

    public static int blastRadius(int useTicks) {
        return blastRadius(DEFAULT_LEVEL, useTicks);
    }

    public static double railgunRange(int level, float progress) {
        return 48.0 + clampLevel(level) * 24.0 + progress * 96.0;
    }

    public static float railgunDamage(int level, float progress, boolean fullCharge) {
        float base = 18.0F + clampLevel(level) * 14.0F;
        return fullCharge ? base * 3.5F : base * (0.6F + 1.4F * progress);
    }

    public static double shockwaveRadius(int level, float progress) {
        return 6.0 + clampLevel(level) * 2.0 + progress * (6.0 + clampLevel(level) * 1.5);
    }

    public static double gravityPullRadius(int level, float progress) {
        return 8.0 + clampLevel(level) * 3.0 + progress * (10.0 + clampLevel(level) * 3.0);
    }

    public static int getGunLevel(ItemStack stack) {
        return clampLevel(stack.getOrDefault(ModComponents.GUN_LEVEL, DEFAULT_LEVEL));
    }

    public static FiringMode getFiringMode(ItemStack stack) {
        return FiringMode.byId(stack.getOrDefault(ModComponents.FIRING_MODE, 0));
    }

    public static void setFiringMode(ItemStack stack, FiringMode mode) {
        stack.set(ModComponents.FIRING_MODE, mode.id());
    }

    public static float heatCost(int level, FiringMode mode, float progress, boolean fullCharge) {
        int lv = clampLevel(level);
        float levelMultiplier = 0.55F + (lv - 1) * 0.22F; // Lv1: 0.55x, Lv4: 1.21x, Lv6: 1.65x
        float modeBase = switch (mode) {
            case DESTRUCTION_SPHERE -> fullCharge ? 48.0F : 16.0F + 18.0F * progress;
            case RAILGUN_BEAM -> fullCharge ? 38.0F : 14.0F + 16.0F * progress;
            case SHOCKWAVE -> 15.0F + 10.0F * progress;
            case GRAVITY_SINGULARITY -> fullCharge ? 55.0F : 20.0F + 20.0F * progress;
        };
        return modeBase * levelMultiplier;
    }

    public static float getHeat(ItemStack stack, long worldTime) {
        long overheatUntil = stack.getOrDefault(ModComponents.OVERHEAT_UNTIL, 0L);
        if (overheatUntil > worldTime) {
            long totalLock = Math.max(20L, PowerChamberConfig.get().overheatLockoutSeconds * 20L);
            return MathHelper.clamp((overheatUntil - worldTime) / (float) totalLock * MAX_HEAT, 0.0F, MAX_HEAT);
        }
        float rawHeat = stack.getOrDefault(ModComponents.HEAT, 0.0F);
        if (rawHeat <= 0.0F) {
            return 0.0F;
        }
        long lastTick = stack.getOrDefault(ModComponents.LAST_HEAT_TICK, worldTime);
        long elapsed = Math.max(0L, worldTime - lastTick);
        return Math.max(0.0F, rawHeat - elapsed * COOLING_PER_TICK);
    }

    public static boolean isOverheated(ItemStack stack, long worldTime) {
        if (!PowerChamberConfig.get().enableOverheat) {
            return false;
        }
        return stack.getOrDefault(ModComponents.OVERHEAT_UNTIL, 0L) > worldTime;
    }

    public static int remainingOverheatTicks(ItemStack stack, long worldTime) {
        if (!PowerChamberConfig.get().enableOverheat) {
            return 0;
        }
        return (int) Math.max(0L, stack.getOrDefault(ModComponents.OVERHEAT_UNTIL, 0L) - worldTime);
    }

    /** Adds heat and returns true if this shot triggered an overheat lockout. */
    public static boolean addHeat(ItemStack stack, long worldTime, float amount) {
        if (!PowerChamberConfig.get().enableOverheat || amount <= 0.0F) {
            return false;
        }
        float current = getHeat(stack, worldTime);
        float next = Math.min(MAX_HEAT, current + amount);
        stack.set(ModComponents.LAST_HEAT_TICK, worldTime);
        if (next >= MAX_HEAT) {
            long lockoutTicks = PowerChamberConfig.get().overheatLockoutSeconds * 20L;
            stack.set(ModComponents.HEAT, 0.0F);
            stack.set(ModComponents.OVERHEAT_UNTIL, worldTime + lockoutTicks);
            return true;
        }
        stack.set(ModComponents.HEAT, next);
        return false;
    }

    public static void clearHeat(ItemStack stack) {
        stack.remove(ModComponents.HEAT);
        stack.remove(ModComponents.OVERHEAT_UNTIL);
        stack.remove(ModComponents.LAST_HEAT_TICK);
    }

    public static int chargeColor(float progress) {
        return MathHelper.hsvToRgb((1.0F - MathHelper.clamp(progress, 0.0F, 1.0F)) / 3.0F,
                0.85F, 1.0F);
    }

    private GunTuning() {
    }
}
