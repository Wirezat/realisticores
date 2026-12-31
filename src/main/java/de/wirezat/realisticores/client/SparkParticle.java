package de.wirezat.realisticores.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;

/** Glowing spark or splash of a machine that flies up, falls back and dies down. */
final class SparkParticle extends TextureSheetParticle {
    private static final float SIZE = 0.03F;
    private static final float WEIGHT = 0.176F;
    private static final int SHORTEST_LIFE = 16;
    private static final int LONGEST_LIFE = 24;
    private static final float FADING = 0.3F;
    private static final float COOLING = 0.98F;

    /**
     * Creates a spark.
     *
     * @param level the client level
     * @param x start X
     * @param y start Y
     * @param z start Z
     * @param color colour of the spark
     * @param sprites picture of the spark
     */
    private SparkParticle(ClientLevel level, double x, double y, double z, ColorParticleOption color,
            SpriteSet sprites) {
        super(level, x, y, z);
        lifetime = Mth.nextInt(random, SHORTEST_LIFE, LONGEST_LIFE);
        quadSize = SIZE;
        gravity = WEIGHT;
        hasPhysics = false;
        setColor(color.getRed(), color.getGreen(), color.getBlue());
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        setColor(rCol * COOLING, gCol * COOLING, bCol * COOLING);
        alpha = Mth.clamp((1 - (float) age / lifetime) / FADING, 0, 1);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /**
     * Makes sparks.
     *
     * @param sprites picture of the spark
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption color, ClientLevel level, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            Particle spark = new SparkParticle(level, x, y, z, color, sprites);
            spark.setParticleSpeed(xSpeed, ySpeed, zSpeed);
            return spark;
        }
    }
}
