package com.example.powerchamber;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PowerChamberConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "powerchamber.json";

    public boolean destroyBlocks = true;
    public int maxChargeSeconds = 9;
    public int maxBlocksPerTick = 32768;
    public boolean enableOverheat = true;
    public int overheatLockoutSeconds = 7;
    public boolean enableCameraShake = true;
    public boolean enableBlastRemnants = true;

    private static PowerChamberConfig INSTANCE = new PowerChamberConfig();

    public static PowerChamberConfig get() {
        return INSTANCE;
    }

    public static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public void validate() {
        maxChargeSeconds = MathHelper.clamp(maxChargeSeconds, 3, 15);
        maxBlocksPerTick = MathHelper.clamp(maxBlocksPerTick, 512, 131072);
        overheatLockoutSeconds = MathHelper.clamp(overheatLockoutSeconds, 5, 10);
    }

    public static void load() {
        Path path = configPath();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                PowerChamberConfig loaded = GSON.fromJson(reader, PowerChamberConfig.class);
                if (loaded != null) {
                    loaded.validate();
                    INSTANCE = loaded;
                    return;
                }
            } catch (Exception e) {
                PowerChamberMod.LOGGER.warn("Failed to read {}, reverting to defaults", path, e);
            }
        }
        INSTANCE = new PowerChamberConfig();
        INSTANCE.validate();
        save();
    }

    public static void save() {
        INSTANCE.validate();
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            PowerChamberMod.LOGGER.warn("Failed to save {}", path, e);
        }
    }

    public static void resetDefaults() {
        INSTANCE = new PowerChamberConfig();
        INSTANCE.validate();
    }
}
