package de.wirezat.realisticores.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.RandomState;

/** The final terrain density of a world with its flat and 2D parts computed once per column and thread. */
final class ColumnDensity {
    private static volatile RandomState mappedFor;
    private static volatile DensityFunction mapped;

    private ColumnDensity() {
    }

    /**
     * Gives the final density of a world, reusing the column parts between queries of the same column.
     *
     * @param random random state of the world generator
     * @return density function for single points
     */
    static DensityFunction of(RandomState random) {
        if (mappedFor != random) {
            synchronized (ColumnDensity.class) {
                if (mappedFor != random) {
                    mapped = random.router().finalDensity().mapAll(ColumnDensity::wrap);
                    mappedFor = random;
                }
            }
        }
        return mapped;
    }

    /**
     * Replaces a flat or 2D cache marker by a per-column cache.
     *
     * @param function a node of the density tree
     * @return the cached node, or the node itself
     */
    private static DensityFunction wrap(DensityFunction function) {
        if (function instanceof DensityFunctions.MarkerOrMarked marker) {
            String type = String.valueOf((Object) marker.type());
            if (type.equals("FlatCache") || type.equals("Cache2D")) {
                return new Cached(marker.wrapped(), type.equals("FlatCache"));
            }
        }
        return function;
    }

    /**
     * Holds the last value of a function per thread for one column.
     *
     * @param wrapped the function
     * @param quart true to read it at the quart corner and Y 0, like the flat cache of a noise chunk
     * @param last per thread: value, X and Z of the column, NaN while empty
     */
    private record Cached(DensityFunction wrapped, boolean quart, ThreadLocal<double[]> last)
            implements DensityFunction {
        Cached(DensityFunction wrapped, boolean quart) {
            this(wrapped, quart, ThreadLocal.withInitial(() -> new double[] {Double.NaN, 0.0, 0.0}));
        }

        @Override
        public double compute(FunctionContext context) {
            int x = quart ? context.blockX() & ~3 : context.blockX();
            int z = quart ? context.blockZ() & ~3 : context.blockZ();
            double[] cell = last.get();
            if (Double.isNaN(cell[0]) || cell[1] != x || cell[2] != z) {
                cell[0] = wrapped.compute(new SinglePointContext(x, quart ? 0 : context.blockY(), z));
                cell[1] = x;
                cell[2] = z;
            }
            return cell[0];
        }

        @Override
        public void fillArray(double[] array, ContextProvider provider) {
            provider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(this);
        }

        @Override
        public double minValue() {
            return wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return wrapped.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return KeyDispatchDataCodec.of(MapCodec.unit(this));
        }
    }
}
