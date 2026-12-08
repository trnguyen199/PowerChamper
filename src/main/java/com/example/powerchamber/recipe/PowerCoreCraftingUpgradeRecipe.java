package com.example.powerchamber.recipe;

import com.example.powerchamber.GunTuning;
import com.example.powerchamber.ModComponents;
import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.item.PowerCoreItem;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;

public final class PowerCoreCraftingUpgradeRecipe extends SpecialCraftingRecipe {
    public PowerCoreCraftingUpgradeRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        ItemStack gun = ItemStack.EMPTY;
        PowerCoreItem core = null;
        for (int i = 0; i < input.getSize(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.isOf(ModItems.POWER_CHAMBER)) {
                if (!gun.isEmpty()) {
                    return false;
                }
                gun = stack;
            } else if (stack.getItem() instanceof PowerCoreItem powerCore) {
                if (core != null) {
                    return false;
                }
                core = powerCore;
            } else {
                return false;
            }
        }
        if (gun.isEmpty() || core == null) {
            return false;
        }
        return GunTuning.getGunLevel(gun) + 1 == core.getTargetLevel();
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack gun = ItemStack.EMPTY;
        PowerCoreItem core = null;
        for (int i = 0; i < input.getSize(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isOf(ModItems.POWER_CHAMBER)) {
                gun = stack;
            } else if (stack.getItem() instanceof PowerCoreItem powerCore) {
                core = powerCore;
            }
        }
        if (gun.isEmpty() || core == null || GunTuning.getGunLevel(gun) + 1 != core.getTargetLevel()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = gun.copyWithCount(1);
        result.set(ModComponents.GUN_LEVEL, core.getTargetLevel());
        GunTuning.clearHeat(result);
        return result;
    }

    @Override
    public boolean fits(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CRAFTING_UPGRADE_SERIALIZER;
    }
}
