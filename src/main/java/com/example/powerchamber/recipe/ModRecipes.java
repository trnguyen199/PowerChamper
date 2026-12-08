package com.example.powerchamber.recipe;

import com.example.powerchamber.PowerChamberMod;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModRecipes {
    public static final RecipeSerializer<PowerCoreCraftingUpgradeRecipe> CRAFTING_UPGRADE_SERIALIZER =
            Registry.register(
                    Registries.RECIPE_SERIALIZER,
                    PowerChamberMod.id("crafting_power_core_upgrade"),
                    new SpecialRecipeSerializer<>(PowerCoreCraftingUpgradeRecipe::new)
            );

    public static final RecipeSerializer<PowerCoreSmithingUpgradeRecipe> SMITHING_UPGRADE_SERIALIZER =
            Registry.register(
                    Registries.RECIPE_SERIALIZER,
                    PowerChamberMod.id("smithing_power_core_upgrade"),
                    new PowerCoreSmithingUpgradeRecipe.Serializer()
            );

    public static void initialize() {
    }

    private ModRecipes() {
    }
}
