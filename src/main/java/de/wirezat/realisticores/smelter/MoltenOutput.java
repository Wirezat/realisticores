package de.wirezat.realisticores.smelter;

import java.util.List;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Lets pipes drain the molten metal of a furnace, the main metal first.
 *
 * @param products metal and byproduct
 * @param changed runs after every change
 */
record MoltenOutput(List<Product> products, Runnable changed) implements IFluidHandler {
    @Override
    public int getTanks() {
        return products.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return products.get(tank).liquid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return Math.max(SmelterBlockEntity.MOLTEN_CAPACITY, products.get(tank).liquid().getAmount());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        for (Product product : products) {
            FluidStack liquid = product.liquid();
            if (!liquid.isEmpty() && FluidStack.isSameFluidSameComponents(liquid, resource)) {
                int drained = product.drain(resource.getAmount(), action.simulate());
                if (drained > 0 && action.execute()) {
                    changed.run();
                }
                return liquid.copyWithAmount(drained);
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return products.stream().map(Product::liquid).filter(liquid -> !liquid.isEmpty()).findFirst()
                .map(liquid -> drain(liquid.copyWithAmount(maxDrain), action)).orElse(FluidStack.EMPTY);
    }
}
