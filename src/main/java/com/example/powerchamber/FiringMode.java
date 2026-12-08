package com.example.powerchamber;

import net.minecraft.util.Formatting;

public enum FiringMode {
    DESTRUCTION_SPHERE(0, "destruction_sphere", Formatting.RED, 0xFF3B20),
    RAILGUN_BEAM(1, "railgun_beam", Formatting.AQUA, 0x22E5FF),
    SHOCKWAVE(2, "shockwave", Formatting.GOLD, 0xFFB820),
    GRAVITY_SINGULARITY(3, "gravity_singularity", Formatting.LIGHT_PURPLE, 0xC84BFF);

    private static final FiringMode[] BY_ID = values();

    private final int id;
    private final String translationSuffix;
    private final Formatting formatting;
    private final int rgbColor;

    FiringMode(int id, String translationSuffix, Formatting formatting, int rgbColor) {
        this.id = id;
        this.translationSuffix = translationSuffix;
        this.formatting = formatting;
        this.rgbColor = rgbColor;
    }

    public int id() {
        return id;
    }

    public String translationKey() {
        return "mode.powerchamber." + translationSuffix;
    }

    public String descTranslationKey() {
        return "mode.powerchamber." + translationSuffix + ".desc";
    }

    public Formatting formatting() {
        return formatting;
    }

    public int rgbColor() {
        return rgbColor;
    }

    public FiringMode next() {
        return BY_ID[(id + 1) % BY_ID.length];
    }

    public static FiringMode byId(int id) {
        if (id < 0 || id >= BY_ID.length) {
            return DESTRUCTION_SPHERE;
        }
        return BY_ID[id];
    }
}
