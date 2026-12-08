package com.example.powerchamber.client;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.effect.ModParticles;
import com.example.powerchamber.item.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

public final class ChargeEffects {
    private static final DustParticleEffect GLOW_RED = new DustParticleEffect(new Vector3f(1.0F, 0.16F, 0.08F), 0.38F);
    private static final DustParticleEffect GLOW_CYAN = new DustParticleEffect(new Vector3f(0.15F, 0.92F, 1.0F), 0.38F);
    private static final DustParticleEffect LIGHTNING_ARC = new DustParticleEffect(new Vector3f(0.55F, 0.92F, 1.0F), 0.32F);

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.isPaused()) {
            return;
        }
        for (PlayerEntity player : client.world.getPlayers()) {
            if (!player.isUsingItem() || !player.getActiveItem().isOf(ModItems.POWER_CHAMBER)
                    || player.squaredDistanceTo(client.player) > 64 * 64) {
                continue;
            }
            ItemStack active = player.getActiveItem();
            FiringMode mode = GunTuning.getFiringMode(active);
            float progress = GunTuning.chargeProgress(player.getItemUseTime(), mode);
            int stage = GunTuning.chargeStage(progress);

            Vec3d forward = player.getRotationVec(1.0F).normalize();
            Vec3d right = new Vec3d(-Math.cos(Math.toRadians(player.getYaw())), 0,
                    -Math.sin(Math.toRadians(player.getYaw())));
            Vec3d up = right.crossProduct(forward).normalize();
            boolean rightHand = (player.getMainArm() == Arm.RIGHT) == (player.getActiveHand() == Hand.MAIN_HAND);
            Vec3d muzzle = player.getEyePos().add(forward.multiply(1.35))
                    .add(right.multiply(rightHand ? 0.28 : -0.28)).add(0, -0.22, 0);

            SimpleParticleType type = stage == 1 ? ModParticles.ENERGY_GREEN
                    : stage == 2 ? ModParticles.ENERGY_GOLD : ModParticles.ENERGY_RED;
            double time = (client.world.getTime() + player.getId() * 7) * (0.12 + progress * 0.25);

            // Stage 1 (0-3s): small energy motes gently gathering around muzzle
            int muzzleMotes = stage == 1 ? 6 + (int) (progress * 18) : 14 + (int) (progress * 26);
            for (int i = 0; i < muzzleMotes; i++) {
                double angle = time + i * Math.PI * 2 / muzzleMotes;
                double radius = (stage == 1 ? 0.55 : 0.85) + progress * 1.7 + player.getRandom().nextDouble() * 0.4;
                Vec3d source = muzzle.add(right.multiply(Math.cos(angle) * radius))
                        .add(up.multiply(Math.sin(angle) * radius))
                        .add(forward.multiply(0.3 + player.getRandom().nextDouble() * 1.5));
                Vec3d travel = muzzle.subtract(source);
                client.world.addParticle(type, source.x, source.y, source.z, travel.x, travel.y, travel.z);
            }

            // Stage 2+ (3-6s+): glowing red/cyan barrel aura, counter-rotating rings, and body streams
            if (stage >= 2) {
                DustParticleEffect barrelGlow = (mode == FiringMode.RAILGUN_BEAM || (player.getItemUseTime() / 4) % 2 == 0)
                        ? GLOW_CYAN : GLOW_RED;
                for (int b = 0; b < 3; b++) {
                    Vec3d alongBarrel = muzzle.subtract(forward.multiply(b * 0.14));
                    client.world.addParticle(barrelGlow,
                            alongBarrel.x + (player.getRandom().nextDouble() - 0.5) * 0.08,
                            alongBarrel.y + (player.getRandom().nextDouble() - 0.5) * 0.08,
                            alongBarrel.z + (player.getRandom().nextDouble() - 0.5) * 0.08,
                            0, 0, 0);
                }

                int bodyStreams = player == client.player ? 12 + (int) (progress * 28)
                        : 8 + (int) (progress * 16);
                Vec3d body = player.getPos().add(0, 1.0, 0);
                for (int i = 0; i < bodyStreams; i++) {
                    double angle = time * 0.7 + i * Math.PI * 2 / bodyStreams;
                    double radius = 2.0 + progress * 3.4 + player.getRandom().nextDouble() * 1.1;
                    double height = -0.5 + player.getRandom().nextDouble() * (2.2 + progress * 2.4);
                    Vec3d source = body.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
                    Vec3d travel = muzzle.subtract(source);
                    client.world.addParticle(type, source.x, source.y, source.z, travel.x, travel.y, travel.z);
                }

                for (int ring = 0; ring < 2; ring++) {
                    for (int i = 0; i < 8; i++) {
                        double angle = time * (ring == 0 ? 1 : -1) + i * Math.PI / 4;
                        double radius = (0.22 + ring * 0.14) + Math.sin(time) * 0.025;
                        Vec3d point = muzzle.add(forward.multiply(ring * 0.22))
                                .add(right.multiply(Math.cos(angle) * radius))
                                .add(up.multiply(Math.sin(angle) * radius));
                        client.world.addParticle(type, point.x, point.y, point.z, 0, 0, 0);
                    }
                }
            }

            // Stage 3+ (6-9s & Full Charge): jagged mini lightning arcs snapping around the muzzle + climbing helices
            if (stage >= 3) {
                for (int strand = 0; strand < 3; strand++) {
                    for (int i = 0; i < 5; i++) {
                        double phase = ((player.getItemUseTime() * 0.04 + i / 5.0) % 1.0);
                        double angle = time * 1.3 + strand * Math.PI * 2 / 3 + phase * Math.PI * 2;
                        double radius = 0.8 + (1 - phase) * (0.5 + progress * 0.6);
                        Vec3d source = player.getPos().add(Math.cos(angle) * radius,
                                0.1 + phase * 2.5, Math.sin(angle) * radius);
                        Vec3d travel = muzzle.subtract(source);
                        client.world.addParticle(type, source.x, source.y, source.z,
                                travel.x, travel.y, travel.z);
                    }
                }

                int arcs = stage == 4 ? 3 : 2;
                for (int a = 0; a < arcs; a++) {
                    double startAngle = player.getRandom().nextDouble() * Math.PI * 2.0;
                    Vec3d p1 = muzzle.add(right.multiply(Math.cos(startAngle) * 0.16))
                            .add(up.multiply(Math.sin(startAngle) * 0.16));
                    Vec3d mid = p1.add(right.multiply((player.getRandom().nextDouble() - 0.5) * 0.42))
                            .add(up.multiply((player.getRandom().nextDouble() - 0.5) * 0.42))
                            .add(forward.multiply((player.getRandom().nextDouble() - 0.3) * 0.35));
                    Vec3d p2 = muzzle.add(right.multiply(Math.cos(startAngle + 1.8) * 0.28))
                            .add(up.multiply(Math.sin(startAngle + 1.8) * 0.28));
                    spawnArcSegment(client, p1, mid);
                    spawnArcSegment(client, mid, p2);
                }

                for (int s = 0; s < (stage == 4 ? 4 : 2); s++) {
                    client.world.addParticle(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z,
                            player.getRandom().nextGaussian() * 0.18,
                            player.getRandom().nextGaussian() * 0.18,
                            player.getRandom().nextGaussian() * 0.18);
                }
            }

            if (stage == 4 && player.getItemUseTime() % 2 == 0) {
                client.world.addParticle(ParticleTypes.END_ROD, muzzle.x, muzzle.y, muzzle.z,
                        forward.x * 0.08, forward.y * 0.08, forward.z * 0.08);
            }
        }
    }

    private static void spawnArcSegment(MinecraftClient client, Vec3d from, Vec3d to) {
        for (int step = 0; step <= 3; step++) {
            Vec3d p = from.lerp(to, step / 3.0);
            client.world.addParticle(LIGHTNING_ARC, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    private ChargeEffects() {
    }
}
