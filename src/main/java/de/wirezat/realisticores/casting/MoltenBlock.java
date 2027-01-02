package de.wirezat.realisticores.casting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/** Molten metal in the world, which burns what touches it. */
final class MoltenBlock extends LiquidBlock {
    /**
     * Creates the block.
     *
     * @param fluid the resting liquid
     * @param properties block properties
     */
    MoltenBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.getFluidTypeHeight(fluid.getFluidType()) > 0) {
            entity.lavaHurt();
        }
    }
}
