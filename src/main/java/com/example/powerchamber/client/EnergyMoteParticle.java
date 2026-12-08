package com.example.powerchamber.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;

/** Velocity arguments carry the displacement to the convergence point. */
public final class EnergyMoteParticle extends SpriteBillboardParticle {
    private final double startX;
    private final double startY;
    private final double startZ;
    private final double travelX;
    private final double travelY;
    private final double travelZ;
    private final float initialScale;

    private EnergyMoteParticle(ClientWorld world, double x, double y, double z,
                               double dx, double dy, double dz, SpriteProvider sprites,
                               float red, float green, float blue) {
        super(world, x, y, z);
        startX = x;
        startY = y;
        startZ = z;
        travelX = dx;
        travelY = dy;
        travelZ = dz;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        maxAge = (distance > 3 ? 18 : 12) + random.nextInt(9);
        initialScale = 0.045F + random.nextFloat() * 0.055F + (distance > 3 ? 0.015F : 0);
        scale = initialScale;
        collidesWithWorld = false;
        setColor(red, green, blue);
        setSprite(sprites);
    }

    @Override
    public void tick() {
        prevPosX = x;
        prevPosY = y;
        prevPosZ = z;
        if (++age >= maxAge) {
            markDead();
            return;
        }
        double t = age / (double) maxAge;
        double eased = t * t;
        double spiral = Math.sin(t * Math.PI) * 0.22;
        setPos(startX + travelX * eased + Math.cos(t * 12) * spiral,
                startY + travelY * eased + Math.sin(t * 12) * spiral,
                startZ + travelZ * eased);
        scale = initialScale * (1.0F - (float) t * 0.65F);
        alpha = Math.min(1.0F, age / 3.0F);
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getBrightness(float tint) {
        return 0xF000F0;
    }

    public static final class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider sprites;
        private final float red;
        private final float green;
        private final float blue;

        public Factory(SpriteProvider sprites, float red, float green, float blue) {
            this.sprites = sprites;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientWorld world,
                                       double x, double y, double z, double dx, double dy, double dz) {
            return new EnergyMoteParticle(world, x, y, z, dx, dy, dz, sprites, red, green, blue);
        }
    }
}
