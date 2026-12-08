package com.example.powerchamber.recipe;

import com.example.powerchamber.GunTuning;
import com.example.powerchamber.ModComponents;
import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.item.PowerCoreItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;

public final class PowerCoreSmithingUpgradeRecipe implements SmithingRecipe {
    private final int targetLevel;
    private final Ingredient templateIngredient;
    private final Ingredient baseIngredient;
    private final Ingredient additionIngredient;

    public PowerCoreSmithingUpgradeRecipe(int targetLevel) {
        this.targetLevel = GunTuning.clampLevel(targetLevel);
        this.templateIngredient = Ingredient.ofItems(
                Items.AMETHYST_SHARD,
                Items.COPPER_INGOT,
                Items.REDSTONE,
                Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE
        );
        this.baseIngredient = Ingredient.ofItems(ModItems.POWER_CHAMBER);
        PowerCoreItem core = ModItems.coreForLevel(this.targetLevel);
        this.additionIngredient = core != null ? Ingredient.ofItems(core) : Ingredient.EMPTY;
    }

    public int getTargetLevel() {
        return targetLevel;
    }

    @Override
    public boolean testTemplate(ItemStack stack) {
        return stack.isEmpty() || templateIngredient.test(stack);
    }

    @Override
    public boolean testBase(ItemStack stack) {
        return baseIngredient.test(stack);
    }

    @Override
    public boolean testAddition(ItemStack stack) {
        return additionIngredient.test(stack);
    }

    @Override
    public boolean matches(SmithingRecipeInput input, World world) {
        ItemStack template = input.template();
        ItemStack base = input.base();
        ItemStack addition = input.addition();
        if (!testTemplate(template) || !testBase(base) || !testAddition(addition)) {
            return false;
        }
        return GunTuning.getGunLevel(base) + 1 == targetLevel;
    }

    @Override
    public ItemStack craft(SmithingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack base = input.base();
        if (!base.isOf(ModItems.POWER_CHAMBER) || GunTuning.getGunLevel(base) + 1 != targetLevel) {
            return ItemStack.EMPTY;
        }
        ItemStack result = base.copyWithCount(1);
        result.set(ModComponents.GUN_LEVEL, targetLevel);
        GunTuning.clearHeat(result);
        return result;
    }

    @Override
    public ItemStack getResult(RegistryWrapper.WrapperLookup registriesLookup) {
        return ModItems.createGunAtLevel(targetLevel);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SMITHING_UPGRADE_SERIALIZER;
    }

    public static final class Serializer implements RecipeSerializer<PowerCoreSmithingUpgradeRecipe> {
        private static final MapCodec<PowerCoreSmithingUpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.INT.fieldOf("target_level").forGetter(PowerCoreSmithingUpgradeRecipe::getTargetLevel)
                ).apply(instance, PowerCoreSmithingUpgradeRecipe::new)
        );

        private static final PacketCodec<RegistryByteBuf, PowerCoreSmithingUpgradeRecipe> PACKET_CODEC =
                PacketCodec.tuple(
                        PacketCodecs.VAR_INT, PowerCoreSmithingUpgradeRecipe::getTargetLevel,
                        PowerCoreSmithingUpgradeRecipe::new
                );

        @Override
        public MapCodec<PowerCoreSmithingUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, PowerCoreSmithingUpgradeRecipe> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
