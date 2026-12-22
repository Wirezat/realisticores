package de.wirezat.realisticores.ley;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** An ore that glows at night, brighter under a full moon. */
public class LunarOreBlock extends DropExperienceBlock {
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    /**
     * Creates the block.
     *
     * @param xp experience dropped when mined without silk touch
     * @param properties block properties, with random ticks and a light level read from {@link #LIGHT}
     */
    public LunarOreBlock(IntProvider xp, Properties properties) {
        super(xp, properties);
        registerDefaultState(stateDefinition.any().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int light = LunarLight.level(level.isNight(), level.getMoonPhase());
        if (state.getValue(LIGHT) != light) {
            level.setBlockAndUpdate(pos, state.setValue(LIGHT, light));
        }
    }
}
