package com.example.powerchamber.item;

import com.example.powerchamber.GunTuning;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public final class PowerCoreItem extends Item {
    private final int targetLevel;

    public PowerCoreItem(int targetLevel, Settings settings) {
        super(settings);
        this.targetLevel = GunTuning.clampLevel(targetLevel);
    }

    public int getTargetLevel() {
        return targetLevel;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return targetLevel >= 5;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int prevLevel = Math.max(1, targetLevel - 1);
        tooltip.add(Text.translatable("tooltip.powerchamber.core.upgrade", prevLevel, targetLevel)
                .formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.powerchamber.core.stats",
                GunTuning.partialMaxRadius(targetLevel), GunTuning.chargedRadius(targetLevel))
                .formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.powerchamber.core.usage")
                .formatted(Formatting.DARK_GRAY));
    }
}
