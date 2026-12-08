package com.example.powerchamber.client;

import com.example.powerchamber.PowerChamberConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;

public final class PowerChamberConfigScreen extends Screen {
    private final Screen parent;

    private boolean destroyBlocks;
    private int maxChargeSeconds;
    private int maxBlocksPerTick;
    private boolean enableOverheat;
    private int overheatLockoutSeconds;
    private boolean enableCameraShake;
    private boolean enableBlastRemnants;

    public PowerChamberConfigScreen(Screen parent) {
        super(Text.translatable("config.powerchamber.title"));
        this.parent = parent;
        loadFromConfig();
    }

    private void loadFromConfig() {
        PowerChamberConfig cfg = PowerChamberConfig.get();
        this.destroyBlocks = cfg.destroyBlocks;
        this.maxChargeSeconds = cfg.maxChargeSeconds;
        this.maxBlocksPerTick = cfg.maxBlocksPerTick;
        this.enableOverheat = cfg.enableOverheat;
        this.overheatLockoutSeconds = cfg.overheatLockoutSeconds;
        this.enableCameraShake = cfg.enableCameraShake;
        this.enableBlastRemnants = cfg.enableBlastRemnants;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int colWidth = 260;
        int left = centerX - colWidth / 2;
        int y = 36;
        int spacing = 23;

        addDrawableChild(ButtonWidget.builder(toggleText("config.powerchamber.destroy_blocks", destroyBlocks), btn -> {
            destroyBlocks = !destroyBlocks;
            btn.setMessage(toggleText("config.powerchamber.destroy_blocks", destroyBlocks));
        }).dimensions(left, y, colWidth, 20).build());
        y += spacing;

        addDrawableChild(new IntSlider(left, y, colWidth, 20,
                "config.powerchamber.max_charge_seconds", maxChargeSeconds, 3, 15, 1,
                val -> maxChargeSeconds = val));
        y += spacing;

        addDrawableChild(new IntSlider(left, y, colWidth, 20,
                "config.powerchamber.max_blocks_per_tick", maxBlocksPerTick, 512, 65536, 512,
                val -> maxBlocksPerTick = val));
        y += spacing;

        addDrawableChild(ButtonWidget.builder(toggleText("config.powerchamber.enable_overheat", enableOverheat), btn -> {
            enableOverheat = !enableOverheat;
            btn.setMessage(toggleText("config.powerchamber.enable_overheat", enableOverheat));
        }).dimensions(left, y, colWidth, 20).build());
        y += spacing;

        addDrawableChild(new IntSlider(left, y, colWidth, 20,
                "config.powerchamber.overheat_lockout", overheatLockoutSeconds, 5, 10, 1,
                val -> overheatLockoutSeconds = val));
        y += spacing;

        addDrawableChild(ButtonWidget.builder(toggleText("config.powerchamber.camera_shake", enableCameraShake), btn -> {
            enableCameraShake = !enableCameraShake;
            btn.setMessage(toggleText("config.powerchamber.camera_shake", enableCameraShake));
        }).dimensions(left, y, colWidth, 20).build());
        y += spacing;

        addDrawableChild(ButtonWidget.builder(toggleText("config.powerchamber.blast_remnants", enableBlastRemnants), btn -> {
            enableBlastRemnants = !enableBlastRemnants;
            btn.setMessage(toggleText("config.powerchamber.blast_remnants", enableBlastRemnants));
        }).dimensions(left, y, colWidth, 20).build());
        y += spacing + 8;

        int btnW = 82;
        addDrawableChild(ButtonWidget.builder(Text.translatable("config.powerchamber.reset"), btn -> {
            PowerChamberConfig.resetDefaults();
            loadFromConfig();
            clearAndInit();
        }).dimensions(left, y, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(ScreenTexts.CANCEL, btn -> close())
                .dimensions(left + 89, y, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("config.powerchamber.save"), btn -> {
            applyAndSave();
            close();
        }).dimensions(left + 178, y, btnW, 20).build());
    }

    private void applyAndSave() {
        PowerChamberConfig cfg = PowerChamberConfig.get();
        cfg.destroyBlocks = destroyBlocks;
        cfg.maxChargeSeconds = maxChargeSeconds;
        cfg.maxBlocksPerTick = maxBlocksPerTick;
        cfg.enableOverheat = enableOverheat;
        cfg.overheatLockoutSeconds = overheatLockoutSeconds;
        cfg.enableCameraShake = enableCameraShake;
        cfg.enableBlastRemnants = enableBlastRemnants;
        PowerChamberConfig.save();
    }

    private static Text toggleText(String key, boolean enabled) {
        Text state = enabled
                ? ScreenTexts.ON.copy().formatted(Formatting.GREEN)
                : ScreenTexts.OFF.copy().formatted(Formatting.RED);
        return Text.translatable(key, state);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    private static final class IntSlider extends SliderWidget {
        private final String translationKey;
        private final int min;
        private final int max;
        private final int step;
        private final java.util.function.IntConsumer consumer;
        private int currentVal;

        IntSlider(int x, int y, int width, int height, String translationKey,
                  int currentVal, int min, int max, int step,
                  java.util.function.IntConsumer consumer) {
            super(x, y, width, height, Text.empty(), MathHelper.clamp((currentVal - min) / (double) (max - min), 0.0, 1.0));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.step = Math.max(1, step);
            this.currentVal = currentVal;
            this.consumer = consumer;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.translatable(translationKey, currentVal));
        }

        @Override
        protected void applyValue() {
            int raw = min + (int) Math.round(this.value * (max - min));
            int stepped = Math.round(raw / (float) step) * step;
            currentVal = MathHelper.clamp(stepped, min, max);
            consumer.accept(currentVal);
        }
    }
}
