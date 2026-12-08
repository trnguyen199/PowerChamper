package com.example.powerchamber.item;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.PowerChamberConfig;
import com.example.powerchamber.effect.BlastManager;
import com.example.powerchamber.entity.ModEntities;
import com.example.powerchamber.entity.PowerProjectileEntity;
import com.example.powerchamber.network.ModNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

public final class PowerChamberItem extends Item {
    public PowerChamberItem(Settings settings) {
        super(settings);
    }

    public static FiringMode cycleMode(World world, PlayerEntity player, ItemStack stack) {
        FiringMode next = GunTuning.getFiringMode(stack).next();
        GunTuning.setFiringMode(stack, next);
        if (!world.isClient) {
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,
                    SoundCategory.PLAYERS, 0.8F, 1.35F + next.id() * 0.15F);
            player.sendMessage(Text.translatable("message.powerchamber.mode_switched",
                    Text.translatable(next.translationKey()).formatted(next.formatting())), true);
        }
        return next;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.isSneaking()) {
            cycleMode(world, user, stack);
            return TypedActionResult.success(stack, world.isClient);
        }
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        if (GunTuning.isOverheated(stack, world.getTime())) {
            if (!world.isClient) {
                float remSeconds = GunTuning.remainingOverheatTicks(stack, world.getTime()) / 20.0F;
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.PLAYERS, 0.8F, 0.9F);
                user.sendMessage(Text.translatable("message.powerchamber.overheated",
                        String.format(Locale.ROOT, "%.1f", remSeconds)).formatted(Formatting.RED), true);
            }
            return TypedActionResult.fail(stack);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000; // Stay ready at full power until the button is released.
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !(world instanceof ServerWorld serverWorld)) {
            return;
        }
        if (selected && GunTuning.isOverheated(stack, world.getTime()) && world.getTime() % 4 == 0) {
            serverWorld.spawnParticles(ParticleTypes.SMOKE,
                    entity.getX(), entity.getBodyY(0.75), entity.getZ(),
                    3, 0.2, 0.15, 0.2, 0.02);
        }
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (world.isClient) {
            return;
        }
        FiringMode mode = GunTuning.getFiringMode(stack);
        int maxTicks = GunTuning.maxChargeTicks(mode);
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;
        float progress = GunTuning.chargeProgress(elapsed, mode);
        int stage = GunTuning.chargeStage(progress);

        if (elapsed == maxTicks) {
            world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT,
                    SoundCategory.PLAYERS, 1.5F, 1.4F);
            world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,
                    SoundCategory.PLAYERS, 1.1F, 1.5F);
        } else if (elapsed < maxTicks) {
            if (stage == 1 && elapsed % 20 == 0) {
                // Stage 1 (0-3s): soft energy gathering hum
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_BEACON_AMBIENT,
                        SoundCategory.PLAYERS, 0.45F + progress * 0.35F, 0.6F + progress * 0.5F);
            } else if (stage == 2 && elapsed % 10 == 0) {
                // Stage 2 (3-6s): rising high-pitched turbine whine
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_CONDUIT_AMBIENT_SHORT,
                        SoundCategory.PLAYERS, 0.75F + progress * 0.45F, 0.95F + progress * 0.85F);
            } else if (stage == 3 && elapsed % 6 == 0) {
                // Stage 3 (6-9s): intense whine + electric lightning crackle
                world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_CONDUIT_AMBIENT_SHORT,
                        SoundCategory.PLAYERS, 1.1F, 1.55F + (progress - 0.66F) * 1.2F);
                world.playSound(null, user.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT,
                        SoundCategory.PLAYERS, 0.32F, 1.75F + world.random.nextFloat() * 0.25F);
            }
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(world instanceof ServerWorld serverWorld) || !(user instanceof PlayerEntity player)
                || !player.isAlive() || player.isSpectator()
                || player.getStackInHand(player.getActiveHand()) != stack
                || player.getItemCooldownManager().isCoolingDown(this)
                || GunTuning.isOverheated(stack, world.getTime())) {
            return;
        }
        int level = GunTuning.getGunLevel(stack);
        FiringMode mode = GunTuning.getFiringMode(stack);
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;
        int maxTicks = GunTuning.maxChargeTicks(mode);
        boolean charged = elapsed >= maxTicks;
        float progress = GunTuning.chargeProgress(elapsed, mode);

        switch (mode) {
            case RAILGUN_BEAM -> BlastManager.fireRailgunBeam(serverWorld, player, level, elapsed);
            case SHOCKWAVE -> BlastManager.fireShockwave(serverWorld, player, level, elapsed);
            case DESTRUCTION_SPHERE, GRAVITY_SINGULARITY -> {
                PowerProjectileEntity projectile = new PowerProjectileEntity(
                        ModEntities.POWER_PROJECTILE, world, user);
                projectile.setGunLevel(level);
                projectile.setChargeTicks(elapsed);
                projectile.setFiringMode(mode);
                float speed = mode == FiringMode.GRAVITY_SINGULARITY ? 2.4F : (charged ? 4.0F : 3.0F);
                projectile.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F,
                        speed, charged ? 0.0F : 0.12F);
                serverWorld.spawnEntity(projectile);
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                        SoundCategory.PLAYERS, charged ? 2.5F : 1.3F, charged ? 0.6F : 1.4F);
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH,
                        SoundCategory.PLAYERS, 1.4F, charged ? 0.5F : 0.85F);
            }
        }

        // Recoil & Level 5-6 strong knockback + local camera punch
        if (mode != FiringMode.SHOCKWAVE) {
            double recoilStrength = charged ? 0.65 : 0.22;
            if (level >= 5) {
                recoilStrength = charged ? (level == 6 ? 1.85 : 1.45) : (0.55 + progress * 0.45);
            }
            Vec3d recoil = player.getRotationVec(1.0F).multiply(-recoilStrength);
            double lift = Math.max(0.0, recoil.y) + (level >= 5 ? (charged ? 0.28 : 0.12) : (charged ? 0.08 : 0.0));
            player.addVelocity(recoil.x, lift, recoil.z);
            player.velocityModified = true;

            if (level >= 5) {
                float shake = (level == 6 ? 1.15F : 0.85F) * (charged ? 1.25F : 0.65F);
                ModNetworking.broadcastCameraShake(serverWorld, player.getPos(), shake, charged ? 22 : 12, 24.0);
            }
        }

        // Overheat accumulation (applies in Survival/Adventure; Creative still tracks heat unless disabled)
        if (!player.isCreative() && PowerChamberConfig.get().enableOverheat) {
            float heatAdded = GunTuning.heatCost(level, mode, progress, charged);
            boolean locked = GunTuning.addHeat(stack, world.getTime(), heatAdded);
            if (locked) {
                int lockTicks = PowerChamberConfig.get().overheatLockoutSeconds * 20;
                world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.PLAYERS, 1.5F, 0.65F);
                world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE,
                        SoundCategory.PLAYERS, 1.4F, 0.8F);
                serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE,
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        24, 0.35, 0.25, 0.35, 0.06);
                player.getItemCooldownManager().set(this, lockTicks);
                player.sendMessage(Text.translatable("message.powerchamber.overheat_triggered",
                        PowerChamberConfig.get().overheatLockoutSeconds).formatted(Formatting.RED, Formatting.BOLD), true);
                return;
            }
        }

        int cooldown = mode == FiringMode.SHOCKWAVE ? 20
                : (charged ? GunTuning.CHARGED_COOLDOWN : GunTuning.NORMAL_COOLDOWN);
        player.getItemCooldownManager().set(this, cooldown);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int level = GunTuning.getGunLevel(stack);
        FiringMode mode = GunTuning.getFiringMode(stack);
        int maxSec = GunTuning.maxChargeSeconds();
        tooltip.add(Text.translatable("tooltip.powerchamber.level", level, GunTuning.MAX_LEVEL)
                .formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.powerchamber.mode",
                Text.translatable(mode.translationKey()).formatted(mode.formatting()))
                .formatted(Formatting.YELLOW));
        tooltip.add(Text.translatable(mode.descTranslationKey()).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.powerchamber.normal_dynamic",
                maxSec, GunTuning.partialMaxRadius(level)).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.powerchamber.charge_dynamic",
                maxSec, GunTuning.chargedRadius(level)).formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.powerchamber.switch_hint").formatted(Formatting.DARK_AQUA));
        tooltip.add(Text.translatable("tooltip.powerchamber.release").formatted(Formatting.DARK_GRAY));
    }
}
