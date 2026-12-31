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

/** Small flame that rises from a machine, shrinks and fades. */
final class VaporParticle extends TextureSheetParticle {
    private static final int SHORTEST_LIFE = 10;
    private static final int LONGEST_LIFE = 16;
    private static final float SHRINKING = 0.7F;
    private static final float STRENGTH = 0.6F;

    /**
     * Creates a flame.
     *
     * @param level the client level
     * @param x start X
     * @param y start Y
     * @param z start Z
     * @param size half the height in blocks
     * @param color colour of the flame
     * @param sprites picture of the flame
     */
    private VaporParticle(ClientLevel level, double x, double y, double z, float size, ColorParticleOption color,
            SpriteSet sprites) {
        super(level, x, y, z);
        lifetime = Mth.nextInt(random, SHORTEST_LIFE, LONGEST_LIFE);
        quadSize = size;
        friction = 1;
        hasPhysics = false;
        alpha = 0;
        setColor(color.getRed(), color.getGreen(), color.getBlue());
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float share = (float) age / lifetime;
        alpha = STRENGTH * Math.min(1, share * 3) * Math.max(0, 1 - share);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * (1 - SHRINKING * Math.min(1, (age + partialTick) / lifetime));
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
     * Makes flames. The speed to the side holds half the height of the flame, it only rises.
     *
     * @param sprites picture of the flame
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption color, ClientLevel level, double x, double y, double z,
                double size, double ySpeed, double zSpeed) {
            Particle flame = new VaporParticle(level, x, y, z, (float) size, color, sprites);
            flame.setParticleSpeed(0, ySpeed, 0);
            return flame;
        }
    }
}
