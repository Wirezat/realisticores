package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** A runite ore that leaves depleted runite rock behind when a player breaks it or an explosion destroys it. */
public class RuniteOreBlock extends DropExperienceBlock {
    /**
     * Creates the block.
     *
     * @param xp experience dropped when mined
     * @param properties block properties
     */
    public RuniteOreBlock(IntProvider xp, Properties properties) {
        super(xp, properties);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean willHarvest, FluidState fluid) {
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide()) {
            level.setBlockAndUpdate(pos, ModBlocks.DEPLETED_RUNITE_ROCK.get().defaultBlockState());
        }
        return removed;
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        super.onBlockExploded(state, level, pos, explosion);
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, ModBlocks.DEPLETED_RUNITE_ROCK.get().defaultBlockState());
        }
    }
}
