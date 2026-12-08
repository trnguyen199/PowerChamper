package com.example.powerchamber.client;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.PowerChamberConfig;
import com.example.powerchamber.item.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

public final class ChargeHud {
    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden || client.player.isSpectator()) {
            return;
        }
        ItemStack held = findHeldGun(client);
        if (held.isEmpty()) {
            return;
        }

        long worldTime = client.world.getTime();
        boolean usingGun = client.player.isUsingItem() && client.player.getActiveItem() == held;
        int level = GunTuning.getGunLevel(held);
        FiringMode mode = GunTuning.getFiringMode(held);
        float heat = GunTuning.getHeat(held, worldTime);
        boolean overheated = GunTuning.isOverheated(held, worldTime);

        if (usingGun) {
            renderChargingHud(context, client, held, level, mode, heat, overheated, tickCounter.getTickDelta(false));
        } else if (PowerChamberConfig.get().enableOverheat && (heat > 0.5F || overheated)) {
            renderCompactStatusHud(context, client, held, level, mode, heat, overheated, worldTime);
        } else {
            renderModeBadge(context, client, level, mode);
        }
    }

    private static ItemStack findHeldGun(MinecraftClient client) {
        if (client.player.isUsingItem() && client.player.getActiveItem().isOf(ModItems.POWER_CHAMBER)) {
            return client.player.getActiveItem();
        }
        if (client.player.getMainHandStack().isOf(ModItems.POWER_CHAMBER)) {
            return client.player.getMainHandStack();
        }
        if (client.player.getOffHandStack().isOf(ModItems.POWER_CHAMBER)) {
            return client.player.getOffHandStack();
        }
        return ItemStack.EMPTY;
    }

    private static void renderChargingHud(DrawContext context, MinecraftClient client, ItemStack active,
                                          int level, FiringMode mode, float heat, boolean overheated,
                                          float tickDelta) {
        int maxTicks = GunTuning.maxChargeTicks(mode);
        int maxSeconds = Math.max(1, GunTuning.maxChargeSeconds(mode));
        float elapsed = Math.max(0, client.player.getItemUseTime() + tickDelta);
        float progress = MathHelper.clamp(elapsed / maxTicks, 0, 1);
        int stage = GunTuning.chargeStage(progress);

        // Stage 3 & 4: pulsing crimson border around screen edges warning of imminent maximum output
        if (stage >= 3) {
            renderEdgeWarning(context, progress, elapsed, mode.rgbColor());
        }

        int width = Math.min(236, context.getScaledWindowWidth() - 24);
        int left = (context.getScaledWindowWidth() - width) / 2;
        int top = context.getScaledWindowHeight() - 88;
        int color = 0xFF000000 | GunTuning.chargeColor(progress);
        boolean ready = client.player.getItemUseTime() >= maxTicks;
        int pulseAlpha = ready ? (int) (55 + Math.sin(elapsed * 0.4) * 30) : 25;

        int boxBottom = PowerChamberConfig.get().enableOverheat ? top + 33 : top + 23;
        context.fill(left - 7, top - 18, left + width + 7, boxBottom, 0xC80A1019);
        context.fill(left - 7, top - 18, left + width + 7, top - 17, 0xFF000000 | mode.rgbColor());

        Text modeName = Text.translatable(mode.translationKey());
        Text title = ready
                ? Text.translatable("hud.powerchamber.ready_mode", level, modeName)
                : Text.translatable("hud.powerchamber.charging_mode", level, modeName, Math.round(progress * 100));
        context.drawCenteredTextWithShadow(client.textRenderer, title,
                context.getScaledWindowWidth() / 2, top - 13, color);

        context.fill(left - 2, top - 2, left + width + 2, top + 10, pulseAlpha << 24 | (color & 0xFFFFFF));
        context.fill(left, top, left + width, top + 8, 0xFF18222F);
        int fill = Math.round(width * progress);
        for (int x = 0; x < fill; x++) {
            int segmentColor = 0xFF000000 | GunTuning.chargeColor(x / (float) width);
            context.fill(left + x, top, left + x + 1, top + 8, segmentColor);
        }
        // Highlight 3 stage dividers
        for (int s = 1; s <= 2; s++) {
            int sx = left + width * s / 3;
            context.fill(sx, top - 1, sx + 1, top + 9, 0xCCFFFFFF);
        }
        for (int i = 1; i < maxSeconds; i++) {
            int x = left + width * i / maxSeconds;
            context.fill(x, top, x + 1, top + 8, 0x800A1019);
        }

        Text subtitle = buildModeMetricSubtitle(mode, level, client.player.getItemUseTime(), progress, ready, elapsed, maxSeconds);
        context.drawCenteredTextWithShadow(client.textRenderer, subtitle,
                context.getScaledWindowWidth() / 2, top + 12, 0xFFE0EAF5);

        if (PowerChamberConfig.get().enableOverheat) {
            renderHeatBarLine(context, left, top + 24, width, heat, overheated);
        }
    }

    private static Text buildModeMetricSubtitle(FiringMode mode, int level, int useTicks,
                                                float progress, boolean ready, float elapsed, int maxSeconds) {
        String timeStr = String.format(Locale.ROOT, "%.1f", Math.min((float) maxSeconds, elapsed / 20.0F));
        return switch (mode) {
            case DESTRUCTION_SPHERE -> {
                int blastRadius = GunTuning.blastRadius(level, useTicks);
                yield ready ? Text.translatable("hud.powerchamber.release", blastRadius)
                        : Text.translatable("hud.powerchamber.time", timeStr, maxSeconds, blastRadius);
            }
            case RAILGUN_BEAM -> {
                int range = (int) Math.round(GunTuning.railgunRange(level, progress));
                int dmg = Math.round(GunTuning.railgunDamage(level, progress, ready));
                yield Text.translatable("hud.powerchamber.railgun_stat", timeStr, maxSeconds, range, dmg);
            }
            case SHOCKWAVE -> {
                int pushRadius = (int) Math.round(GunTuning.shockwaveRadius(level, progress));
                yield Text.translatable("hud.powerchamber.shockwave_stat", timeStr, "1.5", pushRadius);
            }
            case GRAVITY_SINGULARITY -> {
                int pullRadius = (int) Math.round(GunTuning.gravityPullRadius(level, progress));
                yield Text.translatable("hud.powerchamber.singularity_stat", timeStr, maxSeconds, pullRadius);
            }
        };
    }

    private static void renderCompactStatusHud(DrawContext context, MinecraftClient client, ItemStack held,
                                               int level, FiringMode mode, float heat, boolean overheated,
                                               long worldTime) {
        int width = Math.min(184, context.getScaledWindowWidth() - 24);
        int left = (context.getScaledWindowWidth() - width) / 2;
        int top = context.getScaledWindowHeight() - 68;

        context.fill(left - 5, top - 13, left + width + 5, top + 10, 0xB00A1019);
        Text header;
        int headerColor;
        if (overheated) {
            float rem = GunTuning.remainingOverheatTicks(held, worldTime) / 20.0F;
            header = Text.translatable("hud.powerchamber.overheated", String.format(Locale.ROOT, "%.1f", rem));
            headerColor = 0xFFFF3B30;
        } else {
            header = Text.translatable("hud.powerchamber.heat_label",
                    level, Text.translatable(mode.translationKey()), Math.round(heat));
            headerColor = heat >= 75.0F ? 0xFFFF7A20 : (0xFF000000 | mode.rgbColor());
        }
        context.drawCenteredTextWithShadow(client.textRenderer, header,
                context.getScaledWindowWidth() / 2, top - 10, headerColor);
        renderHeatBarLine(context, left, top + 1, width, heat, overheated);
    }

    private static void renderModeBadge(DrawContext context, MinecraftClient client, int level, FiringMode mode) {
        Text badge = Text.translatable("hud.powerchamber.badge", level, Text.translatable(mode.translationKey()));
        int textW = client.textRenderer.getWidth(badge);
        int x = (context.getScaledWindowWidth() - textW) / 2;
        int y = context.getScaledWindowHeight() - 57;
        context.fill(x - 5, y - 2, x + textW + 5, y + 10, 0x880A1019);
        context.drawTextWithShadow(client.textRenderer, badge, x, y, 0xFF000000 | mode.rgbColor());
    }

    private static void renderHeatBarLine(DrawContext context, int left, int top, int width,
                                          float heat, boolean overheated) {
        context.fill(left, top, left + width, top + 4, 0xFF1A1216);
        float ratio = MathHelper.clamp(heat / GunTuning.MAX_HEAT, 0.0F, 1.0F);
        int fill = Math.round(width * ratio);
        int barColor = overheated ? 0xFFFF2222 : (ratio > 0.75F ? 0xFFFF6618 : 0xFFFFB020);
        if (fill > 0) {
            context.fill(left, top, left + fill, top + 4, barColor);
        }
    }

    private static void renderEdgeWarning(DrawContext context, float progress, float elapsed, int rgbAccent) {
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        float stageRatio = MathHelper.clamp((progress - 2.0F / 3.0F) * 3.0F, 0.0F, 1.0F);
        float pulse = 0.65F + 0.35F * (float) Math.sin(elapsed * 0.55F);
        int alpha = MathHelper.clamp((int) ((24 + 46 * stageRatio) * pulse), 0, 90);
        int borderColor = (alpha << 24) | (rgbAccent & 0xFFFFFF);
        int thickness = 4 + Math.round(stageRatio * 4);
        // Subtle shaking pixel offset on the border bars
        int jitterX = Math.round((float) Math.sin(elapsed * 1.7F) * (1.0F + stageRatio));
        int jitterY = Math.round((float) Math.cos(elapsed * 2.1F) * (1.0F + stageRatio));

        context.fill(0, 0, w, Math.max(1, thickness + jitterY), borderColor);
        context.fill(0, h - Math.max(1, thickness - jitterY), w, h, borderColor);
        context.fill(0, 0, Math.max(1, thickness + jitterX), h, borderColor);
        context.fill(w - Math.max(1, thickness - jitterX), 0, w, h, borderColor);
    }

    private ChargeHud() {
    }
}
