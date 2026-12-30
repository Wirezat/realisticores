package de.wirezat.realisticores.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.tags.FluidTags;

/** Spark of a placer that rises through the water in the colour of its mineral. */
final class GlitterParticle extends TextureSheetParticle {
    private static final int MAX_DEPTH = 64;
    private static final double BELOW_SURFACE = 0.05;
    private static final double SWAY = 0.1;
    private static final double SWAY_SPEED = 0.16;
    private static final float SIZE = 0.25F;

    /** Blends like the translucent sheet, drawn before the water. */
    private static final ParticleRenderType UNDER_WATER = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            return PARTICLE_SHEET_TRANSLUCENT.begin(tesselator, textures);
        }

        @Override
        public boolean isTranslucent() {
            return false;
        }

        @Override
        public String toString() {
            return "REALISTICORES_UNDER_WATER";
        }
    };

    private final SpriteSet sprites;
    private final GlitterPath path;
    private final double startX;
    private final double phase;

    /**
     * Creates a spark.
     *
     * @param level the client level
     * @param x start X
     * @param y start Y, in the water above the placer
     * @param z start Z
     * @param color colour of the mineral
     * @param sprites pictures of the spark
     */
    private GlitterParticle(ClientLevel level, double x, double y, double z, ColorParticleOption color,
            SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.startX = x;
        this.phase = random.nextDouble() * 2.0 * Math.PI;
        this.path = new GlitterPath(y, Math.max(y, surface(level, BlockPos.containing(x, y, z))));
        this.lifetime = path.lifetime();
        this.quadSize = SIZE;
        setColor(color.getRed(), color.getGreen(), color.getBlue());
        show();
        this.xo = this.x;
    }

    /**
     * Finds the height just below the water surface above a position.
     *
     * @param level the client level
     * @param bottom lowest water block
     * @return Y below the surface, at most 64 blocks up
     */
    private static double surface(ClientLevel level, BlockPos bottom) {
        BlockPos.MutableBlockPos pos = bottom.mutable();
        for (int i = 0; i < MAX_DEPTH && level.getFluidState(pos.above()).is(FluidTags.WATER); i++) {
            pos.move(0, 1, 0);
        }
        return pos.getY() + level.getFluidState(pos).getHeight(level, pos) - BELOW_SURFACE;
    }

    /** Moves the spark to its place and picture at its age. */
    private void show() {
        double sway = SWAY * Math.sin(phase + Math.max(0, age - GlitterPath.GLINT_TICKS) * SWAY_SPEED);
        setPos(startX + sway, path.height(age), z);
        setSprite(sprites.get(path.frame(age), GlitterPath.LAST_FRAME));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        age++;
        if (age >= lifetime || !level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER)) {
            remove();
            return;
        }
        show();
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return UNDER_WATER;
    }

    /**
     * Makes sparks.
     *
     * @param sprites pictures of the spark
     */
    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption color, ClientLevel level, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            return new GlitterParticle(level, x, y, z, color, sprites);
        }
    }
}
