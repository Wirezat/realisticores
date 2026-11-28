package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.ModBlocks;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A bog iron ore that lets iron sheen regrow on still water above it. */
public class BogOreBlock extends DropExperienceBlock {
    /**
     * Creates the block.
     *
     * @param xp experience dropped when mined without silk touch
     * @param properties block properties, with random ticks
     */
    public BogOreBlock(IntProvider xp, Properties properties) {
        super(xp, properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BogIronParams.SurfaceParams surface = BogIron.params().surface();
        if (random.nextDouble() >= surface.sheenRegrowChance()) {
            return;
        }
        BlockState sheen = ModBlocks.IRON_SHEEN.get().defaultBlockState();
        OptionalInt target = SheenGrowth.target(k -> level.getBlockState(pos.above(k)), surface.sheenRegrowDepth());
        if (target.isPresent() && sheen.canSurvive(level, pos.above(target.getAsInt()))) {
            level.setBlock(pos.above(target.getAsInt()), sheen, Block.UPDATE_ALL);
        }
    }
}
