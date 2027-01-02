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
    private final Supplier<MoltenRegister.Parts> parts;

    /**
     * Creates the fluid.
     *
     * @param parts gives what belongs to the metal once everything is registered
     */
    MoltenFluid(Supplier<MoltenRegister.Parts> parts) {
        this.parts = parts;
    }

    @Override
    public FluidType getFluidType() {
        return parts.get().type().get();
    }

    @Override
    public Fluid getFlowing() {
        return parts.get().flowing().get();
    }

    @Override
    public Fluid getSource() {
        return parts.get().source().get();
    }

    @Override
    public Item getBucket() {
        return parts.get().bucket().get();
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return parts.get().block().get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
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
         * @param parts gives what belongs to the metal once everything is registered
         */
        Source(Supplier<MoltenRegister.Parts> parts) {
            super(parts);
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
         * @param parts gives what belongs to the metal once everything is registered
         */
        Flowing(Supplier<MoltenRegister.Parts> parts) {
            super(parts);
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
