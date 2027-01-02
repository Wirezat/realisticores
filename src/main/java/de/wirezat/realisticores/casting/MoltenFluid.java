package de.wirezat.realisticores.casting;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import net.neoforged.neoforge.fluids.FluidType;

/** Molten metal that runs and sets fire like lava. */
abstract class MoltenFluid extends LavaFluid {
    private final Supplier<MoltenMetal> metal;

    /**
     * Creates the fluid.
     *
     * @param metal gives the metal once everything is registered
     */
    MoltenFluid(Supplier<MoltenMetal> metal) {
        this.metal = metal;
    }

    @Override
    public FluidType getFluidType() {
        return metal.get().type().get();
    }

    @Override
    public Fluid getFlowing() {
        return metal.get().flowing().get();
    }

    @Override
    public Fluid getSource() {
        return metal.get().source().get();
    }

    @Override
    public Item getBucket() {
        return metal.get().bucket().get();
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return metal.get().block().get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == getSource() || fluid == getFlowing();
    }

    /** The resting liquid. */
    static final class Source extends MoltenFluid {
        /**
         * Creates the fluid.
         *
         * @param metal gives the metal once everything is registered
         */
        Source(Supplier<MoltenMetal> metal) {
            super(metal);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    /** The running liquid. */
    static final class Flowing extends MoltenFluid {
        /**
         * Creates the fluid.
         *
         * @param metal gives the metal once everything is registered
         */
        Flowing(Supplier<MoltenMetal> metal) {
            super(metal);
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
