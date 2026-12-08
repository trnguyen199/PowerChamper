package com.example.powerchamber.effect;

import com.example.powerchamber.GunTuning;
import com.example.powerchamber.PowerChamberConfig;
import com.example.powerchamber.network.ModNetworking;
import com.google.common.collect.AbstractIterator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Clearable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** All block edits run on the server thread, sharing a fixed budget across shots. */
public final class BlastManager {
    private static final int BLOCKS_PER_TURN = 128;
    private static final long TIME_BUDGET_NANOS = 6_000_000L;
    private static final Deque<BlastJob> JOBS = new ArrayDeque<>();
    private static final Deque<SmokeBurst> SMOKE = new ArrayDeque<>();
    private static final Deque<SoundTail> SOUNDS = new ArrayDeque<>();
    private static final Deque<CraterRemnant> REMNANTS = new ArrayDeque<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(BlastManager::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (CraterRemnant remnant : REMNANTS) {
                remnant.cleanup();
            }
            JOBS.clear();
            SMOKE.clear();
            SOUNDS.clear();
            REMNANTS.clear();
        });
    }

    public static void detonate(ServerWorld world, Vec3d impact, Entity projectile, Entity owner, boolean charged) {
        detonate(world, impact, projectile, owner, GunTuning.DEFAULT_LEVEL,
                charged ? GunTuning.maxChargeTicks() : 0);
    }

    public static void detonate(ServerWorld world, Vec3d impact, Entity projectile, Entity owner, int chargeTicks) {
        detonate(world, impact, projectile, owner, GunTuning.DEFAULT_LEVEL, chargeTicks);
    }

    public static void detonate(ServerWorld world, Vec3d impact, Entity projectile, Entity owner,
                                int level, int chargeTicks) {
        detonateInternal(world, impact, projectile, owner, level, chargeTicks, false);
    }

    public static void detonateSingularity(ServerWorld world, Vec3d impact, Entity projectile, Entity owner,
                                           int level, int chargeTicks) {
        detonateInternal(world, impact, projectile, owner, level, chargeTicks, true);
    }

    private static void detonateInternal(ServerWorld world, Vec3d impact, Entity projectile, Entity owner,
                                         int level, int chargeTicks, boolean singularity) {
        int clampedLevel = GunTuning.clampLevel(level);
        boolean charged = chargeTicks >= GunTuning.maxChargeTicks();
        int radius = GunTuning.blastRadius(clampedLevel, chargeTicks);
        if (singularity) {
            radius = Math.max(4, Math.round(radius * 0.45F));
        }
        int size = radius * 2;
        double radiusSquared = size * size * 0.25;
        DamageSource source = world.getDamageSources().explosion(projectile, owner);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class,
                blastBounds(impact, size), target -> target.isAlive()
                        && intersectsSphere(target.getBoundingBox(), impact, radiusSquared))) {
            if (target instanceof PlayerEntity player
                    && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            if (singularity && target == owner) {
                continue;
            }
            target.damage(source, Float.MAX_VALUE);
            if (target.isAlive()) {
                target.kill();
            }
        }

        if (PowerChamberConfig.get().destroyBlocks) {
            JOBS.addLast(new BlastJob(world, impact, size, clampedLevel, charged));
        } else if (clampedLevel >= 5 && PowerChamberConfig.get().enableBlastRemnants) {
            REMNANTS.addLast(CraterRemnant.create(world, impact, radius, charged, false));
        }

        SmokeBurst smoke = new SmokeBurst(world, impact, size, charged);
        smoke.emit(0);
        SMOKE.addLast(smoke);

        if (clampedLevel >= 5 || charged) {
            float intensity = (clampedLevel >= 6 ? 1.35F : clampedLevel == 5 ? 1.0F : 0.65F)
                    * (charged ? 1.4F : 0.7F);
            int duration = charged ? 36 : 18;
            ModNetworking.broadcastCameraShake(world, impact, intensity, duration, Math.max(96.0, size * 1.4));
        }

        world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.BLOCKS, charged ? 8.0F : 4.5F, charged ? 0.5F : 0.8F);
        if (charged || singularity) {
            world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
                    SoundCategory.BLOCKS, 6.5F, singularity ? 0.75F : 0.55F);
        }
        SOUNDS.addLast(new SoundTail(world, impact, charged));
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z,
                charged ? 12 : 2, charged ? 6 : 1, charged ? 4 : 1, charged ? 6 : 1, 0.1);
        world.spawnParticles(ParticleTypes.FLASH, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
        world.spawnParticles(singularity ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.ELECTRIC_SPARK,
                impact.x, impact.y, impact.z,
                charged ? 180 : 40, 2, 2, 2, charged ? 1.2 : 0.4);
        world.spawnParticles(singularity ? ParticleTypes.SNOWFLAKE : ParticleTypes.LAVA,
                impact.x, impact.y, impact.z,
                charged ? 70 : 12, 2, 1, 2, 0.4);
        visibleSmoke(world, ParticleTypes.LARGE_SMOKE, impact.x, impact.y + 1, impact.z,
                charged ? 260 : 55, charged ? 9 : 2, charged ? 4 : 1, charged ? 9 : 2, 0.3);
        visibleSmoke(world, ParticleTypes.CAMPFIRE_COSY_SMOKE, impact.x, impact.y + 1, impact.z,
                charged ? 100 : 12, charged ? 14 : 2, charged ? 5 : 1, charged ? 14 : 2, 0.08);
        visibleSmoke(world, ModParticles.BLAST_SMOKE, impact.x, impact.y + 1, impact.z,
                charged ? 65 : 10, charged ? 7 : 2, charged ? 3 : 1, charged ? 7 : 2, 0.16);
        Vector3f ringColor = singularity ? new Vector3f(0.78F, 0.25F, 1.0F)
                : (charged ? new Vector3f(1, 0.13F, 0.03F) : new Vector3f(0.1F, 1, 0.65F));
        DustParticleEffect dust = new DustParticleEffect(ringColor, 2.5F);
        for (int ring = 1; ring <= 3; ring++) {
            double ringRadius = size * 0.5 * ring / 3.0;
            for (int i = 0; i < 64; i++) {
                double angle = i * Math.PI * 2 / 64;
                world.spawnParticles(dust, impact.x + Math.cos(angle) * ringRadius, impact.y + 0.2,
                        impact.z + Math.sin(angle) * ringRadius, 1, 0.05, 0.1, 0.05, 0);
            }
        }
    }

    /** Fires a piercing long-range energy beam that hits multiple targets without breaking blocks. */
    public static int fireRailgunBeam(ServerWorld world, LivingEntity shooter, int level, int chargeTicks) {
        int clampedLevel = GunTuning.clampLevel(level);
        float progress = GunTuning.chargeProgress(chargeTicks);
        boolean fullCharge = chargeTicks >= GunTuning.maxChargeTicks();
        double maxRange = GunTuning.railgunRange(clampedLevel, progress);
        float damage = GunTuning.railgunDamage(clampedLevel, progress, fullCharge);

        Vec3d start = shooter.getEyePos().add(shooter.getRotationVec(1.0F).multiply(0.6));
        Vec3d dir = shooter.getRotationVec(1.0F).normalize();
        Vec3d maxEnd = start.add(dir.multiply(maxRange));

        BlockHitResult blockHit = world.raycast(new RaycastContext(
                start, maxEnd, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, shooter));
        Vec3d end = blockHit.getType() != HitResult.Type.MISS ? blockHit.getPos() : maxEnd;
        double actualLength = start.distanceTo(end);

        double beamRadius = fullCharge ? 1.45 : 0.85;
        Box searchBox = new Box(start, end).expand(beamRadius + 1.0);
        DamageSource source = shooter instanceof PlayerEntity player
                ? world.getDamageSources().playerAttack(player)
                : world.getDamageSources().mobAttack(shooter);

        Set<LivingEntity> hitTargets = new HashSet<>();
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, searchBox,
                e -> e != shooter && e.isAlive() && !e.isSpectator())) {
            if (target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            Box expanded = target.getBoundingBox().expand(beamRadius);
            Optional<Vec3d> hit = expanded.raycast(start, end);
            if (hit.isPresent() || expanded.contains(start)) {
                hitTargets.add(target);
            }
        }

        for (LivingEntity target : hitTargets) {
            target.timeUntilRegen = 0;
            target.damage(source, damage);
            Vec3d knock = dir.multiply(0.6 + progress * 1.1);
            target.addVelocity(knock.x, 0.22 + progress * 0.25, knock.z);
            target.velocityModified = true;
            world.spawnParticles(ParticleTypes.FLASH, target.getX(), target.getBodyY(0.5), target.getZ(),
                    1, 0, 0, 0, 0);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getBodyY(0.5), target.getZ(),
                    28, 0.35, 0.5, 0.35, 0.45);
        }

        DustParticleEffect coreDust = new DustParticleEffect(new Vector3f(0.15F, 0.92F, 1.0F), fullCharge ? 2.2F : 1.4F);
        DustParticleEffect outerDust = new DustParticleEffect(new Vector3f(0.85F, 0.98F, 1.0F), 1.0F);
        int steps = Math.max(4, (int) (actualLength * 2.5));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3d pos = start.lerp(end, t);
            visibleSmoke(world, coreDust, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0);
            if (i % 2 == 0) {
                visibleSmoke(world, outerDust, pos.x, pos.y, pos.z, 1, 0.08, 0.08, 0.08, 0);
                visibleSmoke(world, ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.04, 0.04, 0.04, 0.01);
            }
            if (fullCharge && i % 6 == 0) {
                visibleSmoke(world, ParticleTypes.SONIC_BOOM, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }
        }

        world.spawnParticles(ParticleTypes.FLASH, end.x, end.y, end.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, fullCharge ? 70 : 25,
                0.4, 0.4, 0.4, 0.6);

        world.playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM,
                SoundCategory.PLAYERS, fullCharge ? 2.2F : 1.2F, fullCharge ? 1.25F : 1.65F);
        world.playSound(null, shooter.getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE,
                SoundCategory.PLAYERS, 1.4F, 1.8F);

        if (clampedLevel >= 5 || fullCharge) {
            ModNetworking.broadcastCameraShake(world, shooter.getPos(),
                    fullCharge ? 0.75F : 0.4F, fullCharge ? 16 : 9, 48.0);
        }
        return hitTargets.size();
    }

    /** Fast-charge repulsor blast: launches nearby mobs away and rocket-jumps the shooter. */
    public static int fireShockwave(ServerWorld world, LivingEntity shooter, int level, int chargeTicks) {
        int clampedLevel = GunTuning.clampLevel(level);
        float progress = GunTuning.chargeProgress(chargeTicks, com.example.powerchamber.FiringMode.SHOCKWAVE);
        double radius = GunTuning.shockwaveRadius(clampedLevel, progress);
        double radiusSq = radius * radius;
        Vec3d origin = shooter.getPos().add(0, 1.0, 0);

        Box bounds = new Box(origin.x - radius, origin.y - radius, origin.z - radius,
                origin.x + radius, origin.y + radius, origin.z + radius);
        DamageSource source = shooter instanceof PlayerEntity player
                ? world.getDamageSources().playerAttack(player)
                : world.getDamageSources().mobAttack(shooter);

        int affected = 0;
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, bounds,
                e -> e != shooter && e.isAlive() && !e.isSpectator())) {
            if (target instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            double distSq = target.getPos().add(0, 0.5, 0).squaredDistanceTo(origin);
            if (distSq > radiusSq) {
                continue;
            }
            double dist = Math.max(0.4, Math.sqrt(distSq));
            double falloff = 1.0 - (dist / (radius + 2.0));
            Vec3d pushDir = target.getPos().add(0, 0.5, 0).subtract(origin).normalize();
            double knockStrength = (1.6 + clampedLevel * 0.35 + progress * 1.6) * Math.max(0.35, falloff);
            target.damage(source, (6.0F + clampedLevel * 3.0F) * (0.5F + 0.8F * progress));
            target.addVelocity(pushDir.x * knockStrength, 0.55 + progress * 0.65, pushDir.z * knockStrength);
            target.velocityModified = true;
            affected++;
        }

        // Reverse impulse on shooter -> Rocket Jump when aiming downward!
        Vec3d look = shooter.getRotationVec(1.0F).normalize();
        double jumpPower = 1.15 + clampedLevel * 0.16 + progress * 1.15;
        Vec3d impulse = look.multiply(-jumpPower);
        double verticalBoost = Math.max(impulse.y, impulse.y * 1.15 + 0.25);
        shooter.setVelocity(shooter.getVelocity().x * 0.35 + impulse.x,
                Math.min(2.6, shooter.getVelocity().y * 0.25 + verticalBoost),
                shooter.getVelocity().z * 0.35 + impulse.z);
        shooter.velocityModified = true;
        shooter.fallDistance = 0.0F;

        DustParticleEffect shockDust = new DustParticleEffect(new Vector3f(1.0F, 0.75F, 0.18F), 2.0F);
        for (int ring = 1; ring <= 2; ring++) {
            double r = radius * (ring * 0.5);
            for (int i = 0; i < 40; i++) {
                double angle = i * Math.PI * 2.0 / 40.0;
                world.spawnParticles(shockDust,
                        origin.x + Math.cos(angle) * r,
                        origin.y - 0.3 + ring * 0.2,
                        origin.z + Math.sin(angle) * r,
                        1, 0.05, 0.05, 0.05, 0.02);
            }
        }
        world.spawnParticles(ParticleTypes.GUST_EMITTER_LARGE, origin.x, origin.y, origin.z, 2, 0.5, 0.3, 0.5, 0);
        world.spawnParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 45, 1.5, 0.5, 1.5, 0.35);

        world.playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_BREEZE_WIND_BURST.value(),
                SoundCategory.PLAYERS, 2.2F, 0.75F + progress * 0.3F);
        world.playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                SoundCategory.PLAYERS, 1.2F, 1.35F);

        if (clampedLevel >= 5) {
            ModNetworking.broadcastCameraShake(world, origin, 0.55F, 10, 32.0);
        }
        return affected;
    }

    private static Box blastBounds(Vec3d center, int diameter) {
        double radius = diameter * 0.5;
        return new Box(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
    }

    private static boolean intersectsSphere(Box box, Vec3d center, double radiusSquared) {
        double dx = Math.max(Math.max(box.minX - center.x, 0), center.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - center.y, 0), center.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - center.z, 0), center.z - box.maxZ);
        return dx * dx + dy * dy + dz * dz <= radiusSquared;
    }

    private static void visibleSmoke(ServerWorld world, ParticleEffect effect,
                                      double x, double y, double z, int count,
                                      double offsetX, double offsetY, double offsetZ, double speed) {
        for (var player : world.getPlayers()) {
            if (player.squaredDistanceTo(x, y, z) <= 192.0 * 192.0) {
                world.spawnParticles(player, effect, true, x, y, z, count, offsetX, offsetY, offsetZ, speed);
            }
        }
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<SmokeBurst> iterator = SMOKE.iterator(); iterator.hasNext();) {
            if (iterator.next().tick()) {
                iterator.remove();
            }
        }
        for (Iterator<SoundTail> iterator = SOUNDS.iterator(); iterator.hasNext();) {
            if (iterator.next().tick()) {
                iterator.remove();
            }
        }
        for (Iterator<CraterRemnant> iterator = REMNANTS.iterator(); iterator.hasNext();) {
            if (iterator.next().tick()) {
                iterator.remove();
            }
        }
        int budget = PowerChamberConfig.get().maxBlocksPerTick;
        long deadline = System.nanoTime() + TIME_BUDGET_NANOS;
        while (budget > 0 && !JOBS.isEmpty() && System.nanoTime() < deadline) {
            BlastJob job = JOBS.removeFirst();
            budget -= job.process(Math.min(BLOCKS_PER_TURN, budget));
            if (job.positions.hasNext()) {
                JOBS.addLast(job);
            } else {
                job.onFinished();
            }
        }
    }

    private static final class BlastJob {
        private final ServerWorld world;
        private final Vec3d center;
        private final int size;
        private final int level;
        private final boolean charged;
        private final Iterator<BlockPos> positions;

        private BlastJob(ServerWorld world, Vec3d center, int size, int level, boolean charged) {
            this.world = world;
            this.center = center;
            this.size = size;
            this.level = level;
            this.charged = charged;
            positions = new SphereIterator(center, size * 0.5);
        }

        private int process(int budget) {
            int processed = 0;
            while (processed < budget && positions.hasNext()) {
                BlockPos pos = positions.next();
                processed++;
                if (!world.isInBuildLimit(pos) || !world.getWorldBorder().contains(pos)
                        || !world.isChunkLoaded(pos)) {
                    continue;
                }
                BlockState state = world.getBlockState(pos);
                boolean fluid = !state.getFluidState().isEmpty();
                if (state.isAir() || (!fluid && state.getHardness(world, pos) < 0)) {
                    continue;
                }
                if (state.hasBlockEntity()) {
                    Clearable.clear(world.getBlockEntity(pos));
                }
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            }
            return processed;
        }

        private void onFinished() {
            if (level >= 5 && PowerChamberConfig.get().enableBlastRemnants) {
                REMNANTS.addLast(CraterRemnant.create(world, center, size / 2, charged,
                        PowerChamberConfig.get().destroyBlocks));
            }
        }
    }

    /** Temporary smoldering magma/fire blocks and rising smoke plumes in Level 5-6 craters. */
    private static final class CraterRemnant {
        private record ReplacedBlock(BlockPos pos, BlockState originalState, BlockState temporaryState) {
        }

        private final ServerWorld world;
        private final Vec3d center;
        private final int radius;
        private final int maxLifetime;
        private final List<ReplacedBlock> temporaryBlocks;
        private int age;

        private CraterRemnant(ServerWorld world, Vec3d center, int radius, int maxLifetime,
                              List<ReplacedBlock> temporaryBlocks) {
            this.world = world;
            this.center = center;
            this.radius = radius;
            this.maxLifetime = maxLifetime;
            this.temporaryBlocks = temporaryBlocks;
        }

        private static CraterRemnant create(ServerWorld world, Vec3d center, int radius,
                                            boolean charged, boolean placeTempBlocks) {
            List<ReplacedBlock> placed = new ArrayList<>();
            int lifetime = charged ? 160 : 100; // 5-8 seconds
            if (placeTempBlocks) {
                int patches = Math.min(48, Math.max(12, radius));
                for (int i = 0; i < patches; i++) {
                    double angle = world.random.nextDouble() * Math.PI * 2.0;
                    double dist = Math.sqrt(world.random.nextDouble()) * Math.min(radius * 0.92, 64.0);
                    int px = Math.floorDiv((int) Math.floor(center.x + Math.cos(angle) * dist), 1);
                    int pz = Math.floorDiv((int) Math.floor(center.z + Math.sin(angle) * dist), 1);
                    int startY = (int) Math.floor(center.y);
                    int minY = Math.max(world.getBottomY() + 1, startY - Math.min(radius + 3, 70));
                    for (int py = startY; py >= minY; py--) {
                        BlockPos pos = new BlockPos(px, py, pz);
                        if (!world.isChunkLoaded(pos)) {
                            break;
                        }
                        BlockState state = world.getBlockState(pos);
                        if (state.isAir()) {
                            continue;
                        }
                        // Only tint natural solid blocks just outside the sphere boundary, never inside the sphere
                        double dSq = Vec3d.ofCenter(pos).squaredDistanceTo(center);
                        if (dSq <= (double) radius * radius) {
                            break;
                        }
                        if (!state.hasBlockEntity() && state.getHardness(world, pos) >= 0
                                && state.isFullCube(world, pos)) {
                            BlockState magma = Blocks.MAGMA_BLOCK.getDefaultState();
                            world.setBlockState(pos, magma, Block.NOTIFY_LISTENERS);
                            placed.add(new ReplacedBlock(pos.toImmutable(), state, magma));

                            BlockPos above = pos.up();
                            double aboveDistSq = Vec3d.ofCenter(above).squaredDistanceTo(center);
                            if (aboveDistSq > (double) radius * radius && world.getBlockState(above).isAir()
                                    && world.random.nextFloat() < 0.45F) {
                                BlockState fire = Blocks.FIRE.getDefaultState();
                                world.setBlockState(above, fire, Block.NOTIFY_LISTENERS);
                                placed.add(new ReplacedBlock(above.toImmutable(), Blocks.AIR.getDefaultState(), fire));
                            }
                        }
                        break;
                    }
                }
            }
            return new CraterRemnant(world, center, radius, lifetime, placed);
        }

        private boolean tick() {
            age++;
            if (age % 5 == 0) {
                int puffs = Math.min(18, Math.max(5, radius / 4));
                for (int i = 0; i < puffs; i++) {
                    double angle = world.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(world.random.nextDouble()) * Math.min(radius * 0.85, 48.0);
                    double sx = center.x + Math.cos(angle) * r;
                    double sz = center.z + Math.sin(angle) * r;
                    double sy = center.y - Math.min(radius * 0.4, 18.0) + world.random.nextDouble() * 4.0;
                    visibleSmoke(world, ParticleTypes.CAMPFIRE_COSY_SMOKE, sx, sy, sz,
                            0, 0.0, 0.08 + world.random.nextDouble() * 0.05, 0.0, 1.0);
                    if (i % 3 == 0) {
                        visibleSmoke(world, ParticleTypes.FLAME, sx, sy, sz,
                                1, 0.3, 0.2, 0.3, 0.02);
                        visibleSmoke(world, ParticleTypes.LAVA, sx, sy, sz,
                                1, 0.2, 0.1, 0.2, 0.05);
                    }
                }
            }
            if (age >= maxLifetime) {
                cleanup();
                return true;
            }
            return false;
        }

        private void cleanup() {
            for (int i = temporaryBlocks.size() - 1; i >= 0; i--) {
                ReplacedBlock entry = temporaryBlocks.get(i);
                if (world.isChunkLoaded(entry.pos())
                        && world.getBlockState(entry.pos()).isOf(entry.temporaryState().getBlock())) {
                    world.setBlockState(entry.pos(), entry.originalState(), Block.NOTIFY_LISTENERS);
                }
            }
            temporaryBlocks.clear();
        }
    }

    /** Euclidean shells keep the growing crater round throughout the blast. */
    private static final class SphereIterator extends AbstractIterator<BlockPos> {
        private final Vec3d center;
        private final BlockPos origin;
        private final double radiusSquared;
        private final int lastShell;
        private final BlockPos.Mutable position = new BlockPos.Mutable();
        private int shell = 1;
        private int x = -1;
        private int y = -1;
        private int z = -1;

        private SphereIterator(Vec3d center, double radius) {
            this.center = center;
            origin = BlockPos.ofFloored(center);
            radiusSquared = radius * radius;
            lastShell = (int) Math.ceil(radius);
        }

        @Override
        protected BlockPos computeNext() {
            while (shell <= lastShell) {
                int currentShell = shell;
                int px = origin.getX() + x;
                int py = origin.getY() + y;
                int pz = origin.getZ() + z;
                if (++x > shell) {
                    x = -shell;
                    if (++y > shell) {
                        y = -shell;
                        if (++z > shell) {
                            shell++;
                            x = y = z = -shell;
                        }
                    }
                }
                double dx = px + 0.5 - center.x;
                double dy = py + 0.5 - center.y;
                double dz = pz + 0.5 - center.z;
                double distanceSquared = dx * dx + dy * dy + dz * dz;
                double innerSquared = currentShell == 1 ? -1 : (currentShell - 1.0) * (currentShell - 1.0);
                if (distanceSquared > innerSquared && distanceSquared <= currentShell * currentShell
                        && distanceSquared <= radiusSquared) {
                    return position.set(px, py, pz);
                }
            }
            return endOfData();
        }
    }

    /** Delayed echoes and thunder keep the blast audible well past the initial boom. */
    private static final class SoundTail {
        private final ServerWorld world;
        private final Vec3d impact;
        private final boolean charged;
        private int age;

        private SoundTail(ServerWorld world, Vec3d impact, boolean charged) {
            this.world = world;
            this.impact = impact;
            this.charged = charged;
        }

        private boolean tick() {
            age++;
            if (charged) {
                switch (age) {
                    case 10 -> explosion(5.5F, 0.42F);
                    case 24 -> thunder(4.0F, 0.45F);
                    case 34 -> explosion(3.5F, 0.36F);
                    case 52 -> thunder(2.5F, 0.38F);
                    case 58 -> explosion(2.2F, 0.32F);
                    case 78 -> explosion(1.4F, 0.28F);
                    default -> {
                    }
                }
                return age >= 90;
            }
            switch (age) {
                case 8 -> explosion(2.4F, 0.6F);
                case 18 -> explosion(1.2F, 0.45F);
                default -> {
                }
            }
            return age >= 30;
        }

        private void explosion(float volume, float pitch) {
            world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                    SoundCategory.BLOCKS, volume, pitch);
        }

        private void thunder(float volume, float pitch) {
            world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
                    SoundCategory.BLOCKS, volume, pitch);
        }
    }

    private static final class SmokeBurst {
        private final ServerWorld world;
        private final Vec3d impact;
        private final int size;
        private final boolean charged;
        private int age;

        private SmokeBurst(ServerWorld world, Vec3d impact, int size, boolean charged) {
            this.world = world;
            this.impact = impact;
            this.size = size;
            this.charged = charged;
        }

        private boolean tick() {
            age++;
            int lifetime = charged ? 12 : 6;
            if (age % 2 == 0) {
                emit(age / (double) lifetime);
            }
            return age >= lifetime;
        }

        private void emit(double fraction) {
            double radius = Math.max(1, size * 0.5 * fraction);
            int points = charged ? 32 : 16;
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points + age * 0.06;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                visibleSmoke(world, charged ? ModParticles.BLAST_SMOKE : ParticleTypes.LARGE_SMOKE,
                        impact.x + dx * radius, impact.y + 0.4 + fraction * 1.5,
                        impact.z + dz * radius, 0, dx * 0.4, 0.12, dz * 0.4, 1);
                if (charged && i % 3 == 0) {
                    visibleSmoke(world, ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            impact.x + dx * radius, impact.y + 1, impact.z + dz * radius,
                            0, dx * 0.09, 0.09, dz * 0.09, 1);
                }
            }
            visibleSmoke(world, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
                    impact.x, impact.y + fraction * (charged ? 6 : 2), impact.z,
                    charged ? 10 : 3, charged ? 4 : 1, 1, charged ? 4 : 1, 0.06);
            if (charged) {
                visibleSmoke(world, ModParticles.BLAST_SMOKE,
                        impact.x, impact.y + fraction * 10, impact.z, 7, 3, 1.5, 3, 0.05);
            }
        }
    }

    private BlastManager() {
    }
}
