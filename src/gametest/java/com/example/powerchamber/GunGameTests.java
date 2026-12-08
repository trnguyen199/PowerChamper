package com.example.powerchamber;

import com.example.powerchamber.effect.BlastManager;
import com.example.powerchamber.entity.PowerProjectileEntity;
import com.example.powerchamber.entity.ModEntities;
import com.example.powerchamber.item.PowerChamberItem;
import com.example.powerchamber.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.List;

public final class GunGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 160)
    public void normalBlastHasExactBoundsAndProtectsBedrock(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(1000, 160, 1000);
        fill(world, center, 14);
        world.setBlockState(center, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, false);
        context.assertTrue(world.getBlockState(center.add(1, 0, 0)).isOf(Blocks.STONE),
                "Block destruction must be queued rather than synchronous");
        context.waitAndRun(100, () -> {
            verifySphere(context, center, 10);
            context.assertTrue(world.getBlockState(center).isOf(Blocks.BEDROCK), "Bedrock must survive");
            context.assertTrue(world.getEntitiesByType(EntityType.ITEM,
                    new Box(center).expand(8), e -> true).isEmpty(), "Blast must not flood the world with drops");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 12000)
    public void chargedBlastMakesSphereAndPreservesCubeCorners(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(1200, 160, 1200);
        setRegionForced(world, center, 204, true);
        fill(world, center, 204);
        world.setBlockState(center, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, true);
        context.runAtEveryTick(() -> {
            // The positive Z pole is the last point of the final spherical shell.
            if (!world.getBlockState(center.add(0, 0, 100)).isAir()) {
                return;
            }
            verifySphere(context, center, 200);
            context.assertTrue(world.getBlockState(center).isOf(Blocks.BEDROCK), "Charged blast must preserve bedrock");
            setRegionForced(world, center, 204, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sphereDoesNotDamageEntitiesInBoundingCubeCorners(TestContext context) {
        ServerWorld world = context.getWorld();
        Vec3d impact = new Vec3d(1900.5, 160.5, 1900.5);
        loadRegion(world, BlockPos.ofFloored(impact), 204);
        var targets = new java.util.ArrayList<IronGolemEntity>();
        for (Vec3d offset : List.of(new Vec3d(60, 0, 60), new Vec3d(80, 0, 80), new Vec3d(80, 80, 0))) {
            IronGolemEntity target = EntityType.IRON_GOLEM.create(world);
            target.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(1000);
            target.setHealth(1000);
            target.setAiDisabled(true);
            target.setNoGravity(true);
            target.setPosition(impact.add(offset));
            world.spawnEntity(target);
            targets.add(target);
        }
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, impact, shell, null, true);
        context.assertTrue(targets.get(0).getHealth() < 1000, "Target inside the sphere must take damage");
        context.assertEquals(targets.get(1).getHealth(), 1000.0F, "Horizontal cube corner must be outside the blast");
        context.assertEquals(targets.get(2).getHealth(), 1000.0F, "Vertical cube corner must be outside the blast");
        targets.forEach(IronGolemEntity::discard);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 160)
    public void sphereUsesExactImpactPointInsteadOfSnappedBlockCenter(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(2100, 160, 2100);
        Vec3d impact = new Vec3d(2100.05, 160.95, 2100.05);
        setRegionForced(world, center, 14, true);
        fill(world, center, 14);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, impact, shell, null, false);
        context.waitAndRun(90, () -> {
            for (BlockPos pos : BlockPos.iterate(center.add(-6, -6, -6), center.add(6, 6, 6))) {
                boolean inside = Vec3d.ofCenter(pos).squaredDistanceTo(impact) <= 25;
                context.assertTrue(inside ? world.getBlockState(pos).isAir() : world.getBlockState(pos).isOf(Blocks.STONE),
                        "Wrong spherical boundary for fractional impact at " + pos);
            }
            setRegionForced(world, center, 14, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void blastDestroysEveryLivingEntityInsideSphere(TestContext context) {
        ServerWorld world = context.getWorld();
        Vec3d impact = new Vec3d(1500.5, 160.5, 1500.5);
        loadRegion(world, BlockPos.ofFloored(impact), 52);
        IronGolemEntity inside = spawnGolem(world, impact, 1000);
        IronGolemEntity outside = spawnGolem(world, impact.add(30, 0, 0), 1000);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, impact, shell, null, false);
        context.assertTrue(!inside.isAlive(),
                "Every living entity inside the sphere must be destroyed, even with 1000 health");
        context.assertTrue(outside.isAlive() && outside.getHealth() == 1000.0F,
                "Living entities outside the sphere must be untouched");
        inside.discard();
        outside.discard();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void blastSparesCreativeAndSpectatorPlayers(TestContext context) {
        ServerWorld world = context.getWorld();
        Vec3d impact = new Vec3d(1600.5, 160.5, 1600.5);
        loadRegion(world, BlockPos.ofFloored(impact), 52);
        PlayerEntity creative = spawnPlayer(context, GameMode.CREATIVE, impact);
        PlayerEntity spectator = spawnPlayer(context, GameMode.SPECTATOR, impact.add(1, 0, 0));
        PlayerEntity survival = spawnPlayer(context, GameMode.SURVIVAL, impact.add(-1, 0, 0));
        PlayerEntity adventure = spawnPlayer(context, GameMode.ADVENTURE, impact.add(0, 1, 0));
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, impact, shell, null, false);
        context.assertTrue(creative.isAlive() && spectator.isAlive(),
                "Creative and spectator players must survive the blast");
        context.assertTrue(!survival.isAlive() && !adventure.isAlive(),
                "Survival and adventure players must be destroyed");
        creative.discard();
        spectator.discard();
        survival.discard();
        adventure.discard();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 160)
    public void fluidsInsideBlastAreDestroyed(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(2500, 160, 2500);
        fill(world, center, 14);
        world.setBlockState(center, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        BlockPos water = center.add(2, 0, 0);
        BlockPos lava = center.add(-2, 1, 0);
        world.setBlockState(water, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(lava, Blocks.LAVA.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, false);
        context.waitAndRun(100, () -> {
            context.assertTrue(world.getFluidState(water).isEmpty(),
                    "Water inside the blast must be destroyed");
            context.assertTrue(world.getFluidState(lava).isEmpty(),
                    "Lava inside the blast must be destroyed");
            context.assertTrue(world.getBlockState(center).isOf(Blocks.BEDROCK),
                    "Bedrock must still survive");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void tapReleaseFiresNormalShot(TestContext context) {
        checkRelease(context, 0, false, 5);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void threeSecondsFiresThirteenBlockRadius(TestContext context) {
        checkRelease(context, 60, false, 13);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sixSecondsFiresTwentyTwoBlockRadius(TestContext context) {
        checkRelease(context, 120, false, 22);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void justBeforeNineSecondsStillFiresNormalShot(TestContext context) {
        checkRelease(context, 179, false, 30);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void exactlyNineSecondsFiresChargedShot(TestContext context) {
        checkRelease(context, 180, true, 100);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void holdingPastFullChargeKeepsFullPower(TestContext context) {
        checkRelease(context, 600, true, 100);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void actualUseTicksReachFullPowerAndWaitForRelease(TestContext context) {
        ServerWorld world = context.getWorld();
        PlayerEntity player = context.createMockPlayer(GameMode.CREATIVE);
        player.setPosition(context.getAbsolute(Vec3d.ofCenter(new BlockPos(3, 3, 3))));
        PowerChamberItem gun = (PowerChamberItem) ModItems.POWER_CHAMBER;
        player.setStackInHand(Hand.MAIN_HAND, gun.getDefaultStack());
        List<PowerProjectileEntity> before = projectiles(world, player.getPos());
        gun.use(world, player, Hand.MAIN_HAND);
        for (int tick = 0; tick < 200; tick++) {
            player.tick();
        }
        context.assertTrue(player.isUsingItem() && player.getItemUseTime() >= 180,
                "Full power must remain active after 9 seconds");
        context.assertEquals(projectiles(world, player.getPos()).size(), before.size(),
                "Holding must not automatically fire");
        player.stopUsingItem();
        List<PowerProjectileEntity> after = projectiles(world, player.getPos());
        after.removeAll(before);
        context.assertTrue(after.size() == 1 && after.getFirst().isCharged(),
                "Real release after charging must fire one full-power shell");
        after.getFirst().discard();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1200)
    public void flyingProjectileDetonatesOnWall(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos wall = new BlockPos(1700, 160, 1704);
        loadRegion(world, wall, 52);
        setRegionForced(world, wall, 52, true);
        world.setBlockState(wall, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        BlockPos inside = wall.add(20, 0, 0);
        BlockPos outside = wall.add(23, 0, 0);
        world.setBlockState(inside, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(outside, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        shell.setChargeTicks(120);
        shell.setPosition(1700.5, 160.5, 1700.5);
        shell.setVelocity(0, 0, 3);
        world.spawnEntity(shell);
        context.runAtEveryTick(() -> {
            if (!shell.isRemoved() || !world.getBlockState(inside).isAir()) {
                return;
            }
            setRegionForced(world, wall, 52, false);
            context.assertTrue(world.getBlockState(wall).isAir(), "A real wall collision must trigger block destruction");
            context.assertTrue(world.getBlockState(outside).isOf(Blocks.STONE), "Partial projectile must retain its 22-block radius");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void highAltitudeShotFliesPastOldRange(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(2900, 300, 2900);
        loadRegion(world, center, 16);
        setRegionForced(world, center, 16, true);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        shell.setPosition(2900.5, 300.0, 2900.5);
        shell.setVelocity(0, 8, 0);
        world.spawnEntity(shell);
        context.waitAndRun(60, () -> {
            setRegionForced(world, center, 16, false);
            context.assertTrue(!shell.isRemoved(),
                    "A shell must stay alive well past the old 192-block flight limit");
            shell.discard();
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void switchingAwayCancelsShot(TestContext context) {
        PlayerEntity player = context.createMockPlayer(GameMode.CREATIVE);
        PowerChamberItem gun = (PowerChamberItem) ModItems.POWER_CHAMBER;
        ItemStack stack = gun.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, stack);
        gun.use(context.getWorld(), player, Hand.MAIN_HAND);
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        int before = projectiles(context.getWorld(), player.getPos()).size();
        gun.onStoppedUsing(stack, context.getWorld(), player, gun.getMaxUseTime(stack, player) - 180);
        context.assertEquals(projectiles(context.getWorld(), player.getPos()).size(), before,
                "Switching away must cancel without firing");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chargedProjectileSurvivesNbtRoundTrip(TestContext context) {
        PowerProjectileEntity original = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, context.getWorld());
        original.setCharged(true);
        NbtCompound nbt = new NbtCompound();
        original.writeCustomDataToNbt(nbt);
        PowerProjectileEntity restored = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, context.getWorld());
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(restored.isCharged() && restored.getBlastRadius() == 100 && restored.hasNoGravity(),
                "Saved full-power shells must retain their 100-block radius and flight");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void partialProjectileRetainsRadiusAfterSaving(TestContext context) {
        PowerProjectileEntity original = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, context.getWorld());
        original.setChargeTicks(120);
        NbtCompound nbt = new NbtCompound();
        original.writeCustomDataToNbt(nbt);
        PowerProjectileEntity restored = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, context.getWorld());
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(!restored.isCharged() && restored.getChargeTicks() == 120 && restored.getBlastRadius() == 22,
                "Saved partial shells must retain their exact charge and 22-block radius");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void projectilesFromOlderModVersionsStillLoad(TestContext context) {
        PowerProjectileEntity restored = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, context.getWorld());
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("Charged", true);
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(restored.isCharged() && restored.getGunLevel() == 4
                && restored.getBlastRadius() == 100, "Old full-power shells must load as level 4");
        nbt.putBoolean("Charged", false);
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(!restored.isCharged() && restored.getGunLevel() == 4
                && restored.getBlastRadius() == 5, "Old normal shells must load as level 4");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eachLevelHasItsOwnRadiusTable(TestContext context) {
        int[][] radii = {
                {5, 20, 50},
                {5, 25, 60},
                {5, 30, 80},
                {5, 30, 100},
                {5, 40, 130},
                {5, 50, 160}
        };
        for (int level = 1; level <= radii.length; level++) {
            int[] expected = radii[level - 1];
            context.assertEquals(GunTuning.blastRadius(level, 0), expected[0],
                    "Wrong tap radius for level " + level);
            context.assertEquals(GunTuning.blastRadius(level, 179), expected[1],
                    "Wrong partial radius for level " + level);
            context.assertEquals(GunTuning.blastRadius(level, 180), expected[2],
                    "Wrong full-charge radius for level " + level);
        }
        context.assertEquals(GunTuning.blastRadius(99, 180), 160, "Levels above six must clamp");
        context.assertEquals(GunTuning.blastRadius(0, 180), 50, "Levels below one must clamp");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gunLevelRoundTripsThroughItemStack(TestContext context) {
        ItemStack stack = ModItems.POWER_CHAMBER.getDefaultStack();
        context.assertEquals(GunTuning.getGunLevel(stack), 4, "New guns must default to level 4");
        GunCommand.applyLevel(stack, 2);
        context.assertEquals(GunTuning.getGunLevel(stack), 2, "Stored level must be read back");
        GunCommand.applyLevel(stack, 99);
        context.assertEquals(GunTuning.getGunLevel(stack), 6, "Stored levels must clamp to six");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void levelCommandIsRegistered(TestContext context) {
        context.assertTrue(context.getWorld().getServer().getCommandManager().getDispatcher()
                        .getRoot().getChild("powerchamber") != null,
                "The /powerchamber command must be registered");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void projectileRetainsGunLevelAfterSaving(TestContext context) {
        PowerProjectileEntity original = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE,
                context.getWorld());
        original.setGunLevel(2);
        original.setChargeTicks(180);
        NbtCompound nbt = new NbtCompound();
        original.writeCustomDataToNbt(nbt);
        PowerProjectileEntity restored = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE,
                context.getWorld());
        restored.readCustomDataFromNbt(nbt);
        context.assertTrue(restored.getGunLevel() == 2 && restored.getChargeTicks() == 180
                        && restored.getBlastRadius() == 60,
                "Saved level-2 shells must keep their level and 60-block radius");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void levelTwoPartialBlastDestroysOnlyTwentyFiveBlockRadius(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(2600, 160, 2600);
        setRegionForced(world, center, 64, true);
        fill(world, center, 64);
        world.setBlockState(center, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, 2, 179);
        context.runAtEveryTick(() -> {
            if (!world.getBlockState(center.add(0, 0, 25)).isAir()) {
                return;
            }
            verifySphere(context, center, 50);
            context.assertTrue(world.getBlockState(center).isOf(Blocks.BEDROCK),
                    "Level-2 blast must preserve bedrock");
            setRegionForced(world, center, 64, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void maximumPartialChargeDestroysOnlyThirtyBlockRadius(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(2400, 160, 2400);
        setRegionForced(world, center, 64, true);
        fill(world, center, 64);
        world.setBlockState(center, Blocks.BEDROCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, 179);
        context.runAtEveryTick(() -> {
            if (!world.getBlockState(center.add(0, 0, 30)).isAir()) {
                return;
            }
            verifySphere(context, center, 60);
            context.assertTrue(world.getBlockState(center).isOf(Blocks.BEDROCK), "Partial charge must preserve bedrock");
            setRegionForced(world, center, 64, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recipeLoadsOnMinecraft1211(TestContext context) {
        var rm = context.getWorld().getRecipeManager();
        context.assertTrue(rm.get(PowerChamberMod.id("power_chamber")).isPresent(),
                "The Level 1 gun recipe must load");
        var entry = rm.get(PowerChamberMod.id("power_chamber")).get();
        ItemStack crafted = entry.value().getResult(context.getWorld().getRegistryManager());
        context.assertEquals(GunTuning.getGunLevel(crafted), 1,
                "Crafted survival Power Chamber must start at Level 1");
        for (int lv = 2; lv <= 6; lv++) {
            context.assertTrue(rm.get(PowerChamberMod.id("power_core_mk" + lv)).isPresent(),
                    "Power Core Mk." + lv + " recipe must load");
            context.assertTrue(rm.get(PowerChamberMod.id("smithing_upgrade_mk" + lv)).isPresent(),
                    "Smithing upgrade Mk." + lv + " recipe must load");
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void powerCoreUpgradesGunSequentiallyFromLevelOneToSix(TestContext context) {
        ItemStack gun = ModItems.createGunAtLevel(1);
        GunTuning.setFiringMode(gun, FiringMode.RAILGUN_BEAM);
        var recipe = new com.example.powerchamber.recipe.PowerCoreCraftingUpgradeRecipe(
                net.minecraft.recipe.book.CraftingRecipeCategory.EQUIPMENT);

        // Skipping from Level 1 directly to Mk.III must be rejected
        var wrongInput = net.minecraft.recipe.input.CraftingRecipeInput.create(2, 1,
                List.of(gun, new ItemStack(ModItems.POWER_CORE_MK3)));
        context.assertTrue(!recipe.matches(wrongInput, context.getWorld()),
                "Cannot skip upgrade tiers (Lv 1 + Mk.III must fail)");

        for (int target = 2; target <= 6; target++) {
            ItemStack core = new ItemStack(ModItems.coreForLevel(target));
            var input = net.minecraft.recipe.input.CraftingRecipeInput.create(2, 1, List.of(gun, core));
            context.assertTrue(recipe.matches(input, context.getWorld()),
                    "Gun Lv " + (target - 1) + " must match Core Mk." + target);
            gun = recipe.craft(input, context.getWorld().getRegistryManager());
            context.assertEquals(GunTuning.getGunLevel(gun), target,
                    "Upgraded gun must reach Level " + target);
            context.assertEquals(GunTuning.getFiringMode(gun), FiringMode.RAILGUN_BEAM,
                    "Upgrading must preserve custom firing mode");
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void overheatLocksWeaponInSurvivalAndCoolsDown(TestContext context) {
        PowerChamberConfig.resetDefaults();
        ServerWorld world = context.getWorld();
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        player.setPosition(context.getAbsolute(Vec3d.ofCenter(new BlockPos(3, 3, 3))));
        PowerChamberItem gun = (PowerChamberItem) ModItems.POWER_CHAMBER;
        ItemStack stack = ModItems.createGunAtLevel(6);
        player.setStackInHand(Hand.MAIN_HAND, stack);

        long now = world.getTime();
        boolean triggered = false;
        for (int i = 0; i < 4 && !triggered; i++) {
            triggered = GunTuning.addHeat(stack, now, GunTuning.heatCost(6, FiringMode.DESTRUCTION_SPHERE, 1.0F, true));
        }
        context.assertTrue(triggered && GunTuning.isOverheated(stack, now),
                "Repeated high-level charged shots must overheat and lock the weapon");
        var blockedUse = gun.use(world, player, Hand.MAIN_HAND);
        context.assertTrue(!blockedUse.getResult().isAccepted(),
                "Overheated gun must refuse to start charging");

        long afterLockout = now + PowerChamberConfig.get().overheatLockoutSeconds * 20L + 5L;
        context.assertTrue(!GunTuning.isOverheated(stack, afterLockout),
                "Weapon must unlock once overheat lockout expires");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void shiftRightClickCyclesAllFourFiringModes(TestContext context) {
        ServerWorld world = context.getWorld();
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
        player.setSneaking(true);
        PowerChamberItem gun = (PowerChamberItem) ModItems.POWER_CHAMBER;
        ItemStack stack = gun.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, stack);

        context.assertEquals(GunTuning.getFiringMode(stack), FiringMode.DESTRUCTION_SPHERE, "Default mode");
        gun.use(world, player, Hand.MAIN_HAND);
        context.assertEquals(GunTuning.getFiringMode(stack), FiringMode.RAILGUN_BEAM, "Second mode must be Railgun");
        gun.use(world, player, Hand.MAIN_HAND);
        context.assertEquals(GunTuning.getFiringMode(stack), FiringMode.SHOCKWAVE, "Third mode must be Shockwave");
        gun.use(world, player, Hand.MAIN_HAND);
        context.assertEquals(GunTuning.getFiringMode(stack), FiringMode.GRAVITY_SINGULARITY, "Fourth mode must be Singularity");
        gun.use(world, player, Hand.MAIN_HAND);
        context.assertEquals(GunTuning.getFiringMode(stack), FiringMode.DESTRUCTION_SPHERE, "Mode cycle must wrap around");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void railgunPiercesMultipleTargetsWithoutBreakingBlocks(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos originPos = new BlockPos(3100, 160, 3100);
        loadRegion(world, originPos, 48);
        BlockPos wallBehind = originPos.add(0, 0, 18);
        world.setBlockState(wallBehind, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);

        PlayerEntity shooter = spawnPlayer(context, GameMode.SURVIVAL, new Vec3d(3100.5, 159.0, 3100.5));
        shooter.setYaw(0.0F); // Facing +Z
        shooter.setPitch(0.0F);

        IronGolemEntity golem1 = spawnGolem(world, new Vec3d(3100.5, 159.0, 3106.5), 500);
        IronGolemEntity golem2 = spawnGolem(world, new Vec3d(3100.5, 159.0, 3112.5), 500);

        int hits = BlastManager.fireRailgunBeam(world, shooter, 4, 180);
        context.assertEquals(hits, 2, "Railgun beam must pierce through both targets in line");
        context.assertTrue(golem1.getHealth() < 500.0F && golem2.getHealth() < 500.0F,
                "Both pierced targets must take railgun damage");
        context.assertTrue(world.getBlockState(wallBehind).isOf(Blocks.STONE),
                "Railgun beam must never destroy blocks");

        golem1.discard();
        golem2.discard();
        shooter.discard();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void shockwaveRepelsMobsAndRocketJumpsShooter(TestContext context) {
        ServerWorld world = context.getWorld();
        Vec3d center = new Vec3d(3300.5, 160.0, 3300.5);
        loadRegion(world, BlockPos.ofFloored(center), 32);

        PlayerEntity shooter = spawnPlayer(context, GameMode.SURVIVAL, center);
        shooter.setYaw(0.0F);
        shooter.setPitch(85.0F); // Aiming downward for rocket jump
        shooter.setVelocity(Vec3d.ZERO);

        IronGolemEntity nearby = spawnGolem(world, center.add(3.0, 0.0, 0.0), 500);
        nearby.setVelocity(Vec3d.ZERO);

        int pushed = BlastManager.fireShockwave(world, shooter, 4, GunTuning.SHOCKWAVE_CHARGE_TICKS);
        context.assertTrue(pushed >= 1, "Shockwave must hit nearby mob");
        context.assertTrue(shooter.getVelocity().y > 1.2,
                "Aiming down with Shockwave must rocket-jump shooter upward");
        context.assertTrue(nearby.getVelocity().x > 0.4,
                "Nearby mob must be knocked away from shooter");

        nearby.discard();
        shooter.discard();
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void gravitySingularityPullsEntitiesBeforeDetonating(TestContext context) {
        ServerWorld world = context.getWorld();
        Vec3d vortex = new Vec3d(3500.5, 160.5, 3500.5);
        BlockPos centerPos = BlockPos.ofFloored(vortex);
        loadRegion(world, centerPos, 48);
        setRegionForced(world, centerPos, 48, true);

        IronGolemEntity target = spawnGolem(world, vortex.add(8.0, 0.0, 0.0), 500);
        PowerProjectileEntity orb = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
        orb.setFiringMode(FiringMode.GRAVITY_SINGULARITY);
        orb.setGunLevel(4);
        orb.setChargeTicks(60);
        orb.setPosition(vortex);
        orb.setSingularityAnchored(true);
        orb.setSingularityMaxTicks(30);
        world.spawnEntity(orb);

        double initialDist = target.getPos().distanceTo(vortex);
        context.waitAndRun(15, () -> {
            double midDist = target.getPos().distanceTo(vortex);
            context.assertTrue(midDist < initialDist, "Singularity must pull nearby mobs inward");
            context.waitAndRun(25, () -> {
                setRegionForced(world, centerPos, 48, false);
                context.assertTrue(orb.isRemoved(), "Singularity must detonate and discard at end of vortex timer");
                context.assertTrue(!target.isAlive(), "Pulled target inside implosion sphere must be destroyed");
                context.complete();
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 120)
    public void configCanDisableBlockDestructionAndChangeChargeDuration(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = new BlockPos(3700, 160, 3700);
        fill(world, center, 12);

        PowerChamberConfig cfg = PowerChamberConfig.get();
        cfg.destroyBlocks = false;
        cfg.maxChargeSeconds = 3;
        try {
            context.assertEquals(GunTuning.blastRadius(4, 60), 100,
                    "With maxChargeSeconds=3, 60 ticks (3s) must reach full 100-block charge");
            PowerProjectileEntity shell = new PowerProjectileEntity(ModEntities.POWER_PROJECTILE, world);
            BlastManager.detonate(world, Vec3d.ofCenter(center), shell, null, 4, 0);
        } finally {
            PowerChamberConfig.resetDefaults();
        }

        context.waitAndRun(40, () -> {
            context.assertTrue(world.getBlockState(center.add(1, 0, 0)).isOf(Blocks.STONE),
                    "When destroyBlocks=false, terrain blocks must remain intact");
            PowerChamberConfig.resetDefaults();
            context.complete();
        });
    }

    private static void checkRelease(TestContext context, int elapsed, boolean charged, int expectedRadius) {
        ServerWorld world = context.getWorld();
        PlayerEntity player = context.createMockPlayer(GameMode.CREATIVE);
        player.setPosition(context.getAbsolute(Vec3d.ofCenter(new BlockPos(3, 3, 3))));
        PowerChamberItem gun = (PowerChamberItem) ModItems.POWER_CHAMBER;
        ItemStack stack = gun.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, stack);
        List<PowerProjectileEntity> before = projectiles(world, player.getPos());
        gun.use(world, player, Hand.MAIN_HAND);
        context.assertEquals(projectiles(world, player.getPos()).size(), before.size(), "Pressing must start charging without firing");
        gun.onStoppedUsing(stack, world, player, gun.getMaxUseTime(stack, player) - elapsed);
        List<PowerProjectileEntity> after = projectiles(world, player.getPos());
        after.removeAll(before);
        context.assertEquals(after.size(), 1, "Release must spawn exactly one shot");
        context.assertEquals(after.getFirst().isCharged(), charged, "Wrong power at " + elapsed + " ticks");
        context.assertEquals(after.getFirst().getBlastRadius(), expectedRadius, "Wrong blast radius at " + elapsed + " ticks");
        context.assertTrue(player.getItemCooldownManager().isCoolingDown(gun), "A shot must start the cooldown");
        gun.onStoppedUsing(stack, world, player, gun.getMaxUseTime(stack, player) - elapsed);
        context.assertEquals(projectiles(world, player.getPos()).size(), before.size() + 1,
                "Cooldown must prevent duplicate shots");
        after.getFirst().discard();
        context.complete();
    }

    private static PlayerEntity spawnPlayer(TestContext context, GameMode mode, Vec3d position) {
        PlayerEntity player = context.createMockPlayer(mode);
        player.setPosition(position);
        context.getWorld().spawnEntity(player);
        return player;
    }

    private static IronGolemEntity spawnGolem(ServerWorld world, Vec3d position, float health) {
        IronGolemEntity golem = EntityType.IRON_GOLEM.create(world);
        golem.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(health);
        golem.setHealth(health);
        golem.setAiDisabled(true);
        golem.setNoGravity(true);
        golem.setPosition(position);
        world.spawnEntity(golem);
        return golem;
    }

    private static List<PowerProjectileEntity> projectiles(ServerWorld world, Vec3d position) {
        return world.getEntitiesByClass(PowerProjectileEntity.class, new Box(BlockPos.ofFloored(position)).expand(10), e -> true);
    }

    private static void loadRegion(ServerWorld world, BlockPos center, int size) {
        int half = size / 2;
        for (int x = (center.getX() - half) >> 4; x <= (center.getX() + half) >> 4; x++) {
            for (int z = (center.getZ() - half) >> 4; z <= (center.getZ() + half) >> 4; z++) {
                world.getChunk(x, z);
            }
        }
    }

    private static void setRegionForced(ServerWorld world, BlockPos center, int size, boolean forced) {
        int half = size / 2;
        for (int x = (center.getX() - half) >> 4; x <= (center.getX() + half) >> 4; x++) {
            for (int z = (center.getZ() - half) >> 4; z <= (center.getZ() + half) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }

    private static void fill(ServerWorld world, BlockPos center, int size) {
        loadRegion(world, center, size);
        BlockPos min = center.add(-size / 2, -size / 2, -size / 2);
        for (BlockPos pos : BlockPos.iterate(min, min.add(size - 1, size - 1, size - 1))) {
            world.setBlockState(pos, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private static void verifySphere(TestContext context, BlockPos center, int diameter) {
        ServerWorld world = context.getWorld();
        int radius = diameter / 2;
        int extent = radius + 1;
        for (BlockPos pos : BlockPos.iterate(center.add(-extent, -extent, -extent), center.add(extent, extent, extent))) {
            if (pos.equals(center)) {
                continue; // The protected bedrock sample is checked separately.
            }
            int dx = pos.getX() - center.getX();
            int dy = pos.getY() - center.getY();
            int dz = pos.getZ() - center.getZ();
            boolean inside = dx * dx + dy * dy + dz * dz <= radius * radius;
            context.assertTrue(inside ? world.getBlockState(pos).isAir() : world.getBlockState(pos).isOf(Blocks.STONE),
                    (inside ? "Unbroken block inside sphere at " : "Block destroyed outside sphere at ") + pos);
        }
    }
}
