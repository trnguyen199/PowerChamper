package com.example.powerchamber.entity;

import com.example.powerchamber.FiringMode;
import com.example.powerchamber.GunTuning;
import com.example.powerchamber.effect.BlastManager;
import com.example.powerchamber.item.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

public final class PowerProjectileEntity extends SnowballEntity {
    private static final TrackedData<Integer> CHARGE_TICKS = DataTracker.registerData(
            PowerProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> GUN_LEVEL = DataTracker.registerData(
            PowerProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> FIRING_MODE = DataTracker.registerData(
            PowerProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SINGULARITY_ANCHORED = DataTracker.registerData(
            PowerProjectileEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private boolean detonated;
    private Vec3d launchPosition;
    private int singularityAge;
    private int singularityMaxTicks = 180; // 9 seconds vortex before implosion

    public PowerProjectileEntity(EntityType<? extends PowerProjectileEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
    }

    public PowerProjectileEntity(EntityType<? extends PowerProjectileEntity> type, World world,
                                 LivingEntity owner) {
        this(type, world);
        setOwner(owner);
        setPosition(owner.getX(), owner.getEyeY() - 0.12D, owner.getZ());
        launchPosition = getPos();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(CHARGE_TICKS, 0);
        builder.add(GUN_LEVEL, GunTuning.DEFAULT_LEVEL);
        builder.add(FIRING_MODE, FiringMode.DESTRUCTION_SPHERE.id());
        builder.add(SINGULARITY_ANCHORED, false);
    }

    public boolean isCharged() {
        return getChargeTicks() >= GunTuning.maxChargeTicks();
    }

    public void setCharged(boolean charged) {
        setChargeTicks(charged ? GunTuning.maxChargeTicks() : 0);
    }

    public int getChargeTicks() {
        return dataTracker.get(CHARGE_TICKS);
    }

    public void setChargeTicks(int ticks) {
        dataTracker.set(CHARGE_TICKS, MathHelper.clamp(ticks, 0, Math.max(GunTuning.CHARGE_TICKS, GunTuning.maxChargeTicks())));
    }

    public int getGunLevel() {
        return dataTracker.get(GUN_LEVEL);
    }

    public void setGunLevel(int level) {
        dataTracker.set(GUN_LEVEL, GunTuning.clampLevel(level));
    }

    public FiringMode getFiringMode() {
        return FiringMode.byId(dataTracker.get(FIRING_MODE));
    }

    public void setFiringMode(FiringMode mode) {
        dataTracker.set(FIRING_MODE, mode.id());
    }

    public boolean isSingularityAnchored() {
        return dataTracker.get(SINGULARITY_ANCHORED);
    }

    public void setSingularityAnchored(boolean anchored) {
        dataTracker.set(SINGULARITY_ANCHORED, anchored);
    }

    public void setSingularityMaxTicks(int maxTicks) {
        this.singularityMaxTicks = Math.max(20, maxTicks);
    }

    public int getSingularityAge() {
        return singularityAge;
    }

    public int getBlastRadius() {
        return GunTuning.blastRadius(getGunLevel(), getChargeTicks());
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.POWER_PROJECTILE;
    }

    @Override
    public void tick() {
        if (isSingularityAnchored()) {
            setVelocity(Vec3d.ZERO);
            if (!getWorld().isClient && getWorld() instanceof ServerWorld serverWorld) {
                tickSingularityServer(serverWorld);
            } else if (getWorld().isClient) {
                tickSingularityClient();
            }
            return;
        }

        super.tick();
        if (isRemoved()) {
            return;
        }
        if (!getWorld().isClient) {
            if (launchPosition == null) {
                launchPosition = getPos();
            }
            if (getFiringMode() == FiringMode.GRAVITY_SINGULARITY && getWorld() instanceof ServerWorld serverWorld) {
                pullEntitiesToward(serverWorld, getPos(), 6.0 + getGunLevel() * 1.5, 0.22);
            }
            if (age >= GunTuning.PROJECTILE_MAX_AGE
                    || squaredDistanceTo(launchPosition) > GunTuning.PROJECTILE_MAX_DISTANCE
                    * GunTuning.PROJECTILE_MAX_DISTANCE) {
                discard();
            }
            return;
        }
        Vector3f color = switch (getFiringMode()) {
            case GRAVITY_SINGULARITY -> new Vector3f(0.78F, 0.25F, 1.0F);
            case RAILGUN_BEAM -> new Vector3f(0.15F, 0.9F, 1.0F);
            case SHOCKWAVE -> new Vector3f(1.0F, 0.75F, 0.15F);
            case DESTRUCTION_SPHERE -> isCharged() ? new Vector3f(1.0F, 0.12F, 0.04F)
                    : new Vector3f(0.2F, 1.0F, 0.65F);
        };
        DustParticleEffect dust = new DustParticleEffect(color, isCharged() ? 1.8F : 1.1F);
        for (int i = 0; i < 5; i++) {
            Vec3d point = getPos().subtract(getVelocity().multiply(i / 5.0));
            getWorld().addParticle(dust, point.x, point.y, point.z, 0, 0, 0);
            if (isCharged() || getFiringMode() == FiringMode.GRAVITY_SINGULARITY) {
                getWorld().addParticle(
                        getFiringMode() == FiringMode.GRAVITY_SINGULARITY ? ParticleTypes.PORTAL : ParticleTypes.ELECTRIC_SPARK,
                        point.x, point.y, point.z,
                        random.nextGaussian() * 0.04, random.nextGaussian() * 0.04,
                        random.nextGaussian() * 0.04);
            }
        }
    }

    private void tickSingularityServer(ServerWorld world) {
        singularityAge++;
        float progress = GunTuning.chargeProgress(getChargeTicks());
        double pullRadius = GunTuning.gravityPullRadius(getGunLevel(), progress);
        double pullStrength = 0.28 + 0.28 * (singularityAge / (double) singularityMaxTicks);
        pullEntitiesToward(world, getPos(), pullRadius, pullStrength);

        if (singularityAge % 15 == 1) {
            float pitch = 0.55F + 1.1F * (singularityAge / (float) singularityMaxTicks);
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_RESPAWN_ANCHOR_AMBIENT,
                    SoundCategory.BLOCKS, 2.2F, pitch);
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_PORTAL_TRIGGER,
                    SoundCategory.BLOCKS, 0.65F, 1.4F + 0.5F * (singularityAge / (float) singularityMaxTicks));
        }

        if (singularityAge % 2 == 0) {
            world.spawnParticles(ParticleTypes.PORTAL, getX(), getY(), getZ(), 24, 1.2, 1.2, 1.2, 0.8);
            world.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 10,
                    pullRadius * 0.35, pullRadius * 0.25, pullRadius * 0.35, 0.02);
            world.spawnParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 14, 0.4, 0.4, 0.4, 0.15);
        }

        if (singularityAge >= singularityMaxTicks && !detonated) {
            detonated = true;
            BlastManager.detonateSingularity(world, getPos(), this, getOwner(), getGunLevel(), getChargeTicks());
            discard();
        }
    }

    private void tickSingularityClient() {
        double angleBase = (age + singularityAge++) * 0.32;
        for (int i = 0; i < 8; i++) {
            double angle = angleBase + i * Math.PI / 4.0;
            double r = 2.6 + (i % 3) * 0.9;
            double sx = getX() + Math.cos(angle) * r;
            double sy = getY() + Math.sin(angle * 1.5) * 0.7;
            double sz = getZ() + Math.sin(angle) * r;
            getWorld().addParticle(ParticleTypes.REVERSE_PORTAL, sx, sy, sz,
                    (getX() - sx) * 0.14, (getY() - sy) * 0.14, (getZ() - sz) * 0.14);
        }
    }

    private void pullEntitiesToward(ServerWorld world, Vec3d center, double radius, double strength) {
        Box box = new Box(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        double radiusSq = radius * radius;
        Entity owner = getOwner();
        for (Entity entity : world.getOtherEntities(this, box, e -> e.isAlive() && !e.isSpectator())) {
            if (entity == owner) {
                continue;
            }
            if (entity instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) {
                continue;
            }
            if (!(entity instanceof LivingEntity) && !(entity instanceof ItemEntity)) {
                continue;
            }
            double distSq = entity.getPos().squaredDistanceTo(center);
            if (distSq > radiusSq || distSq < 0.04) {
                continue;
            }
            double dist = Math.sqrt(distSq);
            Vec3d dir = center.subtract(entity.getPos()).multiply(1.0 / dist);
            double pull = strength * (1.15 - 0.55 * (dist / radius));
            Vec3d newVel = entity.getVelocity().multiply(0.7).add(dir.multiply(pull));
            entity.setVelocity(newVel);
            entity.velocityModified = true;
            entity.fallDistance = 0.0F;
            if (entity instanceof net.minecraft.entity.mob.MobEntity mob && mob.isAiDisabled()) {
                entity.move(net.minecraft.entity.MovementType.SELF, newVel);
            }
            if (entity instanceof LivingEntity living) {
                living.setFrozenTicks(Math.min(living.getMinFreezeDamageTicks() + 40, living.getFrozenTicks() + 6));
                if (singularityAge % 10 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 3, true, false));
                }
            }
        }
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        if (!(getWorld() instanceof ServerWorld world) || detonated || hitResult.getType() == HitResult.Type.MISS) {
            return;
        }
        if (getFiringMode() == FiringMode.GRAVITY_SINGULARITY && !isSingularityAnchored()) {
            Vec3d anchor = hitResult.getPos().add(0.0, 0.65, 0.0);
            setPosition(anchor);
            setVelocity(Vec3d.ZERO);
            setSingularityAnchored(true);
            singularityAge = 0;
            this.singularityMaxTicks = Math.max(20, GunTuning.maxChargeTicks());
            world.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.BLOCK_END_PORTAL_SPAWN,
                    SoundCategory.BLOCKS, 1.4F, 1.65F);
            return;
        }
        detonated = true;
        BlastManager.detonate(world, hitResult.getPos(), this, getOwner(), getGunLevel(),
                getChargeTicks());
        discard();
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Charged", isCharged());
        nbt.putInt("ChargeTicks", getChargeTicks());
        nbt.putInt("GunLevel", getGunLevel());
        nbt.putInt("FiringMode", getFiringMode().id());
        nbt.putBoolean("SingularityAnchored", isSingularityAnchored());
        nbt.putInt("SingularityAge", singularityAge);
        nbt.putInt("SingularityMaxTicks", singularityMaxTicks);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("ChargeTicks", NbtElement.INT_TYPE)) {
            setChargeTicks(nbt.getInt("ChargeTicks"));
        } else {
            setCharged(nbt.getBoolean("Charged"));
        }
        if (nbt.contains("GunLevel", NbtElement.INT_TYPE)) {
            setGunLevel(nbt.getInt("GunLevel"));
        }
        if (nbt.contains("FiringMode", NbtElement.INT_TYPE)) {
            setFiringMode(FiringMode.byId(nbt.getInt("FiringMode")));
        }
        setSingularityAnchored(nbt.getBoolean("SingularityAnchored"));
        singularityAge = nbt.getInt("SingularityAge");
        if (nbt.contains("SingularityMaxTicks", NbtElement.INT_TYPE)) {
            singularityMaxTicks = Math.max(20, nbt.getInt("SingularityMaxTicks"));
        }
        setNoGravity(true);
    }
}
