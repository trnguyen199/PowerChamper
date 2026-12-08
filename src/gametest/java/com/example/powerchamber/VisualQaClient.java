package com.example.powerchamber;

import com.example.powerchamber.client.BlastSmokeParticle;
import com.example.powerchamber.client.ChargeZoom;
import com.example.powerchamber.client.PowerChamberConfigScreen;
import com.example.powerchamber.item.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

/** Opt-in visual smoke test & screenshot showcase generator, isolated from release jars. */
public final class VisualQaClient implements ClientModInitializer {
    private boolean started;
    private boolean equipped;
    private int ticks;
    private double idleFov;
    private int configuredFov;
    private int firstSmokeTick = -1;

    @Override
    public void onInitializeClient() {
        if (Boolean.getBoolean("powerchamber.visualTest")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        }
    }

    private void tick(MinecraftClient client) {
        client.options.pauseOnLostFocus = false;
        client.options.onboardAccessibility = false;
        if (!started && client.getOverlay() == null) {
            started = true;
            client.options.getGuiScale().setValue(2);
            client.options.getViewDistance().setValue(12);
            client.options.hudHidden = false;
            client.options.getMaxFps().setValue(260);
            client.options.getEnableVsync().setValue(false);
            client.getWindow().setVsync(false);
            client.options.tutorialStep = TutorialStep.NONE;
            PowerChamberMod.LOGGER.info("Visual QA: Creating integrated server world...");
            client.createIntegratedServerLoader().createAndStart("powerchamber-qa-" + System.currentTimeMillis(),
                    new LevelInfo("Power Chamber Visual QA", GameMode.CREATIVE, false, Difficulty.PEACEFUL,
                            true, new GameRules(), DataConfiguration.SAFE_MODE),
                    new GeneratorOptions(42L, false, false),
                    registries -> registries.get(RegistryKeys.WORLD_PRESET).get(WorldPresets.FLAT)
                            .createDimensionsRegistryHolder(), new TitleScreen());
            return;
        }
        if (started && !equipped && client.currentScreen != null && client.getServer() == null) {
            PowerChamberMod.LOGGER.info("Visual QA: Waiting on screen {}", client.currentScreen.getClass().getName());
        }
        if (client.player == null || client.world == null || client.getServer() == null) {
            return;
        }
        if (!equipped) {
            equipped = true;
            client.getServer().execute(() -> {
                var server = client.getServer();
                var player = server.getPlayerManager().getPlayer(client.player.getUuid());
                var world = server.getOverworld();
                player.teleport(world, 0.5, -56, 0.5, 0, 8);
                player.getAbilities().flying = true;
                player.sendAbilitiesUpdate();
                var source = player.getCommandSource().withMaxLevel(4).withSilent();
                server.getCommandManager().executeWithPrefix(source, "give @s powerchamber:power_chamber");
                // Fill hotbar with the 5 Power Cores so the hotbar shows the survival progression!
                player.getInventory().setStack(1, new ItemStack(ModItems.POWER_CORE_MK2));
                player.getInventory().setStack(2, new ItemStack(ModItems.POWER_CORE_MK3));
                player.getInventory().setStack(3, new ItemStack(ModItems.POWER_CORE_MK4));
                player.getInventory().setStack(4, new ItemStack(ModItems.POWER_CORE_MK5));
                player.getInventory().setStack(5, new ItemStack(ModItems.POWER_CORE_MK6));
                player.getInventory().markDirty();
                player.currentScreenHandler.syncState();

                world.setTimeOfDay(6000);
                server.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(false, server);

                // Build sandstone pillars & target range downrange (+Z)
                for (int y = -60; y < -50; y++) {
                    world.setBlockState(new BlockPos(-6, y, 28), Blocks.SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    world.setBlockState(new BlockPos(6, y, 28), Blocks.SANDSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
                }

                // Build a display wall at (197..203, -60, 195) safely outside the crater!
                ItemStack[] displayItems = {
                        ModItems.createGunAtLevel(1),
                        new ItemStack(ModItems.POWER_CORE_MK2),
                        new ItemStack(ModItems.POWER_CORE_MK3),
                        new ItemStack(ModItems.POWER_CORE_MK4),
                        new ItemStack(ModItems.POWER_CORE_MK5),
                        new ItemStack(ModItems.POWER_CORE_MK6)
                };
                for (int i = 0; i < displayItems.length; i++) {
                    int bx = 198 + i;
                    world.setBlockState(new BlockPos(bx, -60, 196), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    world.setBlockState(new BlockPos(bx, -59, 196), Blocks.CHISELED_COPPER.getDefaultState(), Block.NOTIFY_LISTENERS);
                    world.setBlockState(new BlockPos(bx, -58, 196), Blocks.POLISHED_DEEPSLATE.getDefaultState(), Block.NOTIFY_LISTENERS);
                    ItemFrameEntity frame = new ItemFrameEntity(world, new BlockPos(bx, -59, 195), Direction.NORTH);
                    frame.setHeldItemStack(displayItems[i], false);
                    world.spawnEntity(frame);
                }
                world.setBlockState(new BlockPos(197, -60, 195), Blocks.SMITHING_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(new BlockPos(204, -60, 195), Blocks.CRAFTING_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
            });
        }
        if (!client.player.getMainHandStack().isOf(ModItems.POWER_CHAMBER)) {
            return;
        }

        ticks++;

        // Keep screen clear except during Config Screen capture (ticks 392..408)
        if (ticks < 392 || ticks > 408) {
            if (client.currentScreen != null) {
                client.setScreen(null);
            }
        }

        // Control camera orientation by phase
        if (ticks < 340) {
            client.player.setYaw(0);
            client.player.setPitch(8);
        } else if (ticks >= 340 && ticks < 390) {
            // Aim slightly toward the target golems for Railgun showcase
            client.player.setYaw(0);
            client.player.setPitch(4);
        } else if (ticks >= 412 && ticks < 430) {
            // Facing display wall of Power Cores & Smithing Table (+Z from z=8.2 looking at z=11)
            client.player.setYaw(0);
            client.player.setPitch(8);
        } else if (ticks >= 435) {
            client.player.setYaw(0);
            client.player.setPitch(89.9F);
        }

        if (ticks == 20) {
            client.getServer().execute(() -> {
                var player = client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
                var source = player.getCommandSource().withMaxLevel(4).withSilent();
                client.getServer().getCommandManager().executeWithPrefix(source, "powerchamber level 5");
            });
        }

        // 1. Sleek new gun idle first-person + mode badge + Power Cores in hotbar
        if (ticks == 28) {
            idleFov = renderedFov(client);
            configuredFov = client.options.getFov().getValue();
            screenshot(client, "01-new-gun-first-person.png");
        }

        // 2. Compact gun in third-person front
        if (ticks == 30) {
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
        if (ticks == 34) {
            screenshot(client, "02-new-gun-third-person.png");
        }
        if (ticks == 37) {
            client.options.setPerspective(Perspective.FIRST_PERSON);
        }

        // 3. Start 9-second 3-stage charge
        if (ticks == 40) {
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        }
        if (ticks >= 40 && ticks <= 255) {
            client.options.useKey.setPressed(true);
        }

        // Stage 1 (0-3s): Green gathering motes
        if (ticks == 75) {
            screenshot(client, "03-stage1-green-charge.png");
        }
        // Stage 2 (3-6s): Glowing barrel + Gold aura
        if (ticks == 135) {
            screenshot(client, "04-stage2-gold-whine.png");
        }
        // Stage 3 (6-9s): Lightning arcs + Red screen-edge warning + tremble
        if (ticks == 195) {
            screenshot(client, "05-stage3-lightning-warning.png");
        }
        // Full 9-second Max Power
        if (ticks == 230) {
            double ratio = renderedFov(client) / idleFov;
            if (ratio < 0.80 || ratio > 0.85 || client.options.getFov().getValue() != configuredFov) {
                throw new IllegalStateException("Charge zoom failed: actual FOV ratio=" + ratio);
            }
            screenshot(client, "06-full-power-hud.png");
        }
        if (ticks == 238) {
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
        if (ticks == 246) {
            screenshot(client, "07-full-power-third-person.png");
        }
        // Fire Level 5 Charged Destruction Sphere!
        if (ticks == 256) {
            client.options.useKey.setPressed(false);
            client.interactionManager.stopUsingItem(client.player);
            client.options.setPerspective(Perspective.FIRST_PERSON);
        }
        if (ticks > 256 && firstSmokeTick < 0) {
            Float opacity = firstSmokeOpacity(client);
            if (opacity != null) {
                firstSmokeTick = ticks;
            }
        }
        if (ticks == 274) {
            screenshot(client, "08-explosion-smoke-wave.png");
        }

        // 4. Teleport to clean test range & showcase Railgun Beam piercing golems
        if (ticks == 335) {
            client.getServer().execute(() -> {
                var server = client.getServer();
                var player = server.getPlayerManager().getPlayer(client.player.getUuid());
                var world = server.getOverworld();
                player.teleport(world, 200.5, -58.5, 200.5, 0, 4);
                var source = player.getCommandSource().withMaxLevel(4).withSilent();
                server.getCommandManager().executeWithPrefix(source, "powerchamber mode railgun_beam");
                for (int z = 208; z <= 224; z += 5) {
                    IronGolemEntity golem = EntityType.IRON_GOLEM.create(world);
                    golem.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(500);
                    golem.setHealth(500);
                    golem.setAiDisabled(true);
                    golem.setPosition(200.5, -60, z + 0.5);
                    world.spawnEntity(golem);
                }
            });
        }
        if (ticks == 345) {
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        }
        if (ticks >= 345 && ticks <= 368) {
            client.options.useKey.setPressed(true);
        }
        if (ticks == 369) {
            client.options.useKey.setPressed(false);
            client.interactionManager.stopUsingItem(client.player);
            screenshot(client, "09-railgun-piercing-beam.png");
        }

        // 5. Open in-game Config Screen and capture it!
        if (ticks == 394) {
            client.setScreen(new PowerChamberConfigScreen(null));
        }
        if (ticks == 402) {
            screenshot(client, "10-config-screen.png");
        }
        if (ticks == 407) {
            client.setScreen(null);
        }

        // 6. Teleport in front of Power Core & Smithing display wall (at z=195, look +Z from z=191.6)
        if (ticks == 412) {
            client.getServer().execute(() -> {
                var server = client.getServer();
                var player = server.getPlayerManager().getPlayer(client.player.getUuid());
                player.teleport(server.getOverworld(), 201.0, -59.6, 191.6, 0, 5);
            });
        }
        if (ticks == 418) {
            client.player.setYaw(0);
            client.player.setPitch(8);
        }
        if (ticks == 424) {
            client.player.setYaw(0);
            client.player.setPitch(8);
            screenshot(client, "11-power-cores-showcase.png");
        }

        // 7. Overhead crater with Level 5 smoldering Magma & Fire remnants!
        if (ticks == 435) {
            client.getServer().execute(() -> {
                var player = client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
                player.teleport(client.getServer().getOverworld(), 0.5, 115, 32.5, 0, 89.9F);
            });
        }
        if (ticks == 440) {
            client.options.hudHidden = true;
        }
        if (ticks == 610) {
            screenshot(client, "12-crater-magma-remnants.png");
        }
        if (ticks == 630) {
            client.scheduleStop();
        }
    }

    private static void screenshot(MinecraftClient client, String name) {
        ScreenshotRecorder.saveScreenshot(client.runDirectory, name, client.getFramebuffer(),
                message -> PowerChamberMod.LOGGER.info("Visual QA: {}", message.getString()));
    }

    private static double renderedFov(MinecraftClient client) {
        try {
            var method = GameRenderer.class.getDeclaredMethod("getFov", Camera.class, float.class, boolean.class);
            method.setAccessible(true);
            return (double) method.invoke(client.gameRenderer, client.gameRenderer.getCamera(), 1.0F, true);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not inspect visual QA camera FOV", exception);
        }
    }

    private static Float firstSmokeOpacity(MinecraftClient client) {
        try {
            var incomingField = ParticleManager.class.getDeclaredField("newParticles");
            var activeField = ParticleManager.class.getDeclaredField("particles");
            var alphaField = Particle.class.getDeclaredField("alpha");
            incomingField.setAccessible(true);
            activeField.setAccessible(true);
            alphaField.setAccessible(true);
            var particles = new java.util.ArrayList<Object>();
            for (Object particle : (Iterable<?>) incomingField.get(client.particleManager)) {
                particles.add(particle);
            }
            for (Object queue : ((java.util.Map<?, ?>) activeField.get(client.particleManager)).values()) {
                for (Object particle : (Iterable<?>) queue) {
                    particles.add(particle);
                }
            }
            for (Object particle : particles) {
                if (particle instanceof BlastSmokeParticle) {
                    return alphaField.getFloat(particle);
                }
            }
            return null;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not inspect smoke arrival", exception);
        }
    }
}
