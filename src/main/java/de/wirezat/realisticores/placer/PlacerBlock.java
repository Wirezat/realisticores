package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Gravel or sand rich in a heavy mineral that glitters in the colour of the mineral under water. */
public class PlacerBlock extends ColoredFallingBlock {
    private static final int RARITY = 10;
    private static final double EDGE = 0.15;
    private static final double LIFT = 0.05;

    private final int glitter;

    /**
     * Creates a placer block.
     *
     * @param dust colour of the falling dust particles
     * @param glitter ARGB colour of the sparks
     * @param properties block properties
     */
    public PlacerBlock(ColorRGBA dust, int glitter, Properties properties) {
        super(dust, properties);
        this.glitter = glitter;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (level.getFluidState(pos.above()).is(FluidTags.WATER) && random.nextInt(RARITY) == 0) {
            level.addParticle(ColorParticleOption.create(ModParticles.GLITTER.get(), glitter),
                    pos.getX() + EDGE + random.nextDouble() * (1.0 - 2.0 * EDGE), pos.getY() + 1.0 + LIFT,
                    pos.getZ() + EDGE + random.nextDouble() * (1.0 - 2.0 * EDGE), 0.0, 0.0, 0.0);
        }
    }
}
