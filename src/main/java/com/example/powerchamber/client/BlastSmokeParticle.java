package com.example.powerchamber.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;

/** Large, swelling smoke billows rather than block-sized vanilla puffs. */
public final class BlastSmokeParticle extends SpriteBillboardParticle {
    private final SpriteProvider sprites;
    private final float initialScale;
    private final float shade;

    private BlastSmokeParticle(ClientWorld world, double x, double y, double z,
                               double dx, double dy, double dz, SpriteProvider sprites) {
        super(world, x, y, z);
        this.sprites = sprites;
        velocityX = dx;
        velocityY = dy + 0.055 + random.nextDouble() * 0.06;
        velocityZ = dz;
        maxAge = 85 + random.nextInt(56);
        initialScale = 1.7F + random.nextFloat() * 1.5F;
        shade = 0.12F + random.nextFloat() * 0.12F;
        scale = initialScale * 0.95F;
        // The explosion and its smoke must be visible in the same first frame.
        alpha = 0.78F;
        collidesWithWorld = false;
        setColor(shade, shade, shade);
        setSpriteForAge(sprites);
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
        float progress = age / (float) maxAge;
        move(velocityX, velocityY, velocityZ);
        velocityX *= 0.96;
        velocityZ *= 0.96;
        velocityY = velocityY * 0.97 + 0.006;
        scale = initialScale * (0.95F + progress * 1.1F);
        alpha = 0.78F * (1 - progress);
        float color = shade + progress * 0.22F;
        setColor(color, color, color);
        setSpriteForAge(sprites);
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider sprites;

        public Factory(SpriteProvider sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientWorld world,
                                       double x, double y, double z, double dx, double dy, double dz) {
            return new BlastSmokeParticle(world, x, y, z, dx, dy, dz, sprites);
        }
    }
}
