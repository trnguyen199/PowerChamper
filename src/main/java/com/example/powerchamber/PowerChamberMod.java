package com.example.powerchamber;

import com.example.powerchamber.effect.BlastManager;
import com.example.powerchamber.effect.ModParticles;
import com.example.powerchamber.entity.ModEntities;
import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.network.ModNetworking;
import com.example.powerchamber.recipe.ModRecipes;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PowerChamberMod implements ModInitializer {
    public static final String MOD_ID = "powerchamber";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        PowerChamberConfig.load();
        ModComponents.initialize();
        ModItems.initialize();
        ModEntities.initialize();
        ModParticles.initialize();
        ModRecipes.initialize();
        ModNetworking.initialize();
        BlastManager.initialize();
        GunCommand.register();
        LOGGER.info("Power Chamber initialized");
    }
}
