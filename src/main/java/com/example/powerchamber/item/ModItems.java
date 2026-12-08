package com.example.powerchamber.item;

import com.example.powerchamber.GunTuning;
import com.example.powerchamber.ModComponents;
import com.example.powerchamber.PowerChamberMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
    public static final Item POWER_CHAMBER = register(
            "power_chamber",
            new PowerChamberItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof())
    );

    public static final Item POWER_PROJECTILE = register(
            "power_projectile",
            new Item(new Item.Settings().maxCount(64))
    );

    public static final PowerCoreItem POWER_CORE_MK2 = registerCore("power_core_mk2", 2, Rarity.UNCOMMON);
    public static final PowerCoreItem POWER_CORE_MK3 = registerCore("power_core_mk3", 3, Rarity.UNCOMMON);
    public static final PowerCoreItem POWER_CORE_MK4 = registerCore("power_core_mk4", 4, Rarity.RARE);
    public static final PowerCoreItem POWER_CORE_MK5 = registerCore("power_core_mk5", 5, Rarity.RARE);
    public static final PowerCoreItem POWER_CORE_MK6 = registerCore("power_core_mk6", 6, Rarity.EPIC);

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, PowerChamberMod.id(name), item);
    }

    private static PowerCoreItem registerCore(String name, int targetLevel, Rarity rarity) {
        return Registry.register(
                Registries.ITEM,
                PowerChamberMod.id(name),
                new PowerCoreItem(targetLevel, new Item.Settings().maxCount(16).rarity(rarity).fireproof())
        );
    }

    public static PowerCoreItem coreForLevel(int targetLevel) {
        return switch (targetLevel) {
            case 2 -> POWER_CORE_MK2;
            case 3 -> POWER_CORE_MK3;
            case 4 -> POWER_CORE_MK4;
            case 5 -> POWER_CORE_MK5;
            case 6 -> POWER_CORE_MK6;
            default -> null;
        };
    }

    public static ItemStack createGunAtLevel(int level) {
        ItemStack stack = new ItemStack(POWER_CHAMBER);
        stack.set(ModComponents.GUN_LEVEL, GunTuning.clampLevel(level));
        return stack;
    }

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(createGunAtLevel(1));
            entries.add(POWER_CHAMBER); // Default Level 4
            entries.add(createGunAtLevel(6));
            entries.add(POWER_CORE_MK2);
            entries.add(POWER_CORE_MK3);
            entries.add(POWER_CORE_MK4);
            entries.add(POWER_CORE_MK5);
            entries.add(POWER_CORE_MK6);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
            entries.add(POWER_CORE_MK2);
            entries.add(POWER_CORE_MK3);
            entries.add(POWER_CORE_MK4);
            entries.add(POWER_CORE_MK5);
            entries.add(POWER_CORE_MK6);
        });
    }

    private ModItems() {
    }
}
