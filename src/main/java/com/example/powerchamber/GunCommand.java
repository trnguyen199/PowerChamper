package com.example.powerchamber;

import com.example.powerchamber.item.ModItems;
import com.example.powerchamber.item.PowerChamberItem;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class GunCommand {
    private static final SimpleCommandExceptionType NOT_HOLDING_GUN = new SimpleCommandExceptionType(
            Text.translatable("command.powerchamber.no_gun"));

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var level = CommandManager.literal("level")
                    .executes(context -> query(context.getSource(),
                            context.getSource().getPlayerOrThrow()))
                    .then(CommandManager.argument("level",
                                    IntegerArgumentType.integer(GunTuning.MIN_LEVEL, GunTuning.MAX_LEVEL))
                            .executes(context -> setLevel(context.getSource(),
                                    context.getSource().getPlayerOrThrow(),
                                    IntegerArgumentType.getInteger(context, "level")))
                            .then(CommandManager.argument("player", EntityArgumentType.player())
                                    .executes(context -> setLevel(context.getSource(),
                                            EntityArgumentType.getPlayer(context, "player"),
                                            IntegerArgumentType.getInteger(context, "level")))));

            var mode = CommandManager.literal("mode")
                    .executes(context -> cycleModeCommand(context.getSource(),
                            context.getSource().getPlayerOrThrow()))
                    .then(CommandManager.argument("modeName", StringArgumentType.word())
                            .suggests((ctx, builder) -> {
                                for (FiringMode m : FiringMode.values()) {
                                    builder.suggest(m.name().toLowerCase());
                                }
                                return builder.buildFuture();
                            })
                            .executes(context -> setModeCommand(context.getSource(),
                                    context.getSource().getPlayerOrThrow(),
                                    StringArgumentType.getString(context, "modeName"))));

            var config = CommandManager.literal("config")
                    .executes(context -> showConfig(context.getSource()))
                    .then(CommandManager.literal("reload")
                            .executes(context -> {
                                PowerChamberConfig.load();
                                context.getSource().sendFeedback(() -> Text.translatable("command.powerchamber.config.reloaded"), true);
                                return 1;
                            }))
                    .then(CommandManager.literal("destroyBlocks")
                            .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                                    .executes(context -> {
                                        boolean val = BoolArgumentType.getBool(context, "enabled");
                                        PowerChamberConfig.get().destroyBlocks = val;
                                        PowerChamberConfig.save();
                                        context.getSource().sendFeedback(() -> Text.translatable("command.powerchamber.config.updated", "destroyBlocks", val), true);
                                        return 1;
                                    })))
                    .then(CommandManager.literal("maxChargeSeconds")
                            .then(CommandManager.argument("seconds", IntegerArgumentType.integer(3, 15))
                                    .executes(context -> {
                                        int val = IntegerArgumentType.getInteger(context, "seconds");
                                        PowerChamberConfig.get().maxChargeSeconds = val;
                                        PowerChamberConfig.save();
                                        context.getSource().sendFeedback(() -> Text.translatable("command.powerchamber.config.updated", "maxChargeSeconds", val), true);
                                        return val;
                                    })))
                    .then(CommandManager.literal("maxBlocksPerTick")
                            .then(CommandManager.argument("blocks", IntegerArgumentType.integer(512, 131072))
                                    .executes(context -> {
                                        int val = IntegerArgumentType.getInteger(context, "blocks");
                                        PowerChamberConfig.get().maxBlocksPerTick = val;
                                        PowerChamberConfig.save();
                                        context.getSource().sendFeedback(() -> Text.translatable("command.powerchamber.config.updated", "maxBlocksPerTick", val), true);
                                        return val;
                                    })))
                    .then(CommandManager.literal("enableOverheat")
                            .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                                    .executes(context -> {
                                        boolean val = BoolArgumentType.getBool(context, "enabled");
                                        PowerChamberConfig.get().enableOverheat = val;
                                        PowerChamberConfig.save();
                                        context.getSource().sendFeedback(() -> Text.translatable("command.powerchamber.config.updated", "enableOverheat", val), true);
                                        return 1;
                                    })));

            dispatcher.register(CommandManager.literal("powerchamber")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(level)
                    .then(mode)
                    .then(config));
        });
    }

    static int query(ServerCommandSource source, ServerPlayerEntity player)
            throws CommandSyntaxException {
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.POWER_CHAMBER)) {
            throw NOT_HOLDING_GUN.create();
        }
        int level = GunTuning.getGunLevel(stack);
        source.sendFeedback(() -> Text.translatable("command.powerchamber.level.get", level,
                GunTuning.partialMaxRadius(level), GunTuning.chargedRadius(level)), false);
        return level;
    }

    static int setLevel(ServerCommandSource source, ServerPlayerEntity player, int level)
            throws CommandSyntaxException {
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.POWER_CHAMBER)) {
            throw NOT_HOLDING_GUN.create();
        }
        int gunLevel = GunTuning.clampLevel(level);
        applyLevel(stack, gunLevel);
        player.getInventory().markDirty();
        player.currentScreenHandler.syncState();
        source.sendFeedback(() -> Text.translatable("command.powerchamber.level.set", gunLevel,
                GunTuning.partialMaxRadius(gunLevel), GunTuning.chargedRadius(gunLevel)), false);
        return gunLevel;
    }

    static int cycleModeCommand(ServerCommandSource source, ServerPlayerEntity player)
            throws CommandSyntaxException {
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.POWER_CHAMBER)) {
            throw NOT_HOLDING_GUN.create();
        }
        FiringMode next = PowerChamberItem.cycleMode(player.getWorld(), player, stack);
        player.getInventory().markDirty();
        player.currentScreenHandler.syncState();
        return next.id();
    }

    static int setModeCommand(ServerCommandSource source, ServerPlayerEntity player, String modeName)
            throws CommandSyntaxException {
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.POWER_CHAMBER)) {
            throw NOT_HOLDING_GUN.create();
        }
        for (FiringMode mode : FiringMode.values()) {
            if (mode.name().equalsIgnoreCase(modeName)) {
                GunTuning.setFiringMode(stack, mode);
                player.getInventory().markDirty();
                player.currentScreenHandler.syncState();
                source.sendFeedback(() -> Text.translatable("message.powerchamber.mode_switched",
                        Text.translatable(mode.translationKey()).formatted(mode.formatting())), false);
                return mode.id();
            }
        }
        return 0;
    }

    static int showConfig(ServerCommandSource source) {
        PowerChamberConfig cfg = PowerChamberConfig.get();
        source.sendFeedback(() -> Text.translatable("command.powerchamber.config.summary",
                cfg.destroyBlocks, cfg.maxChargeSeconds, cfg.maxBlocksPerTick,
                cfg.enableOverheat, cfg.overheatLockoutSeconds), false);
        return 1;
    }

    static void applyLevel(ItemStack stack, int level) {
        stack.set(ModComponents.GUN_LEVEL, GunTuning.clampLevel(level));
    }

    private GunCommand() {
    }
}
