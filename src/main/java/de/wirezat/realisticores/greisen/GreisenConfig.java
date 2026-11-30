package de.wirezat.realisticores.greisen;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.indicator.PlumeConfig;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Feature config of the granite greisen: where the domes form and how their caps, veins and lenses are built. */
public final class GreisenConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<GreisenParams> PARAMS;

    static {
        GreisenParams d = GreisenParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Groups of granite domes in hilly ground.").push("cluster");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cellSize(), 256, 100000,
                "Grid cell size in blocks; each cell holds at most one group.");
        Supplier<Double> chance = decimal(b, "chance", d.chance(), 0.0, 1.0, "Probability that a cell holds a group.");
        Supplier<Double> jitter = decimal(b, "jitter", d.jitter(), 0.0, 0.5,
                "Largest offset of a group from its cell centre, as a fraction of the cell size.");
        Supplier<Integer> minDomes = integer(b, "minDomes", d.domes().min(), 1, 20, "Fewest domes tried per group.");
        Supplier<Integer> maxDomes = integer(b, "maxDomes", d.domes().max(), 1, 20, "Most domes tried per group.");
        Supplier<Integer> minSpacing = integer(b, "minSpacing", d.spacing().min(), 50, 5000,
                "Smallest distance between neighbouring domes of a group, in blocks.");
        Supplier<Integer> maxSpacing = integer(b, "maxSpacing", d.spacing().max(), 50, 5000,
                "Largest distance between neighbouring domes of a group, in blocks.");
        Supplier<Integer> minHeight = integer(b, "minHeight", d.minHeight(), -64, 320,
                "Lowest terrain height at a dome's centre.");
        Supplier<Integer> placementAttempts = integer(b, "placementAttempts", d.placementAttempts(), 1, 100,
                "Tries to find high enough ground for each dome before it is skipped.");
        b.pop();
        b.comment("Shape of a dome, its greisen cap, the vein swarm above it and the skarn lens.").push("dome");
        Supplier<Integer> minRadius = integer(b, "minRadius", d.radius().min(), 10, 300,
                "Smallest radius of the granite at its base in blocks.");
        Supplier<Integer> maxRadius = integer(b, "maxRadius", d.radius().max(), 10, 300,
                "Largest radius of the granite at its base in blocks.");
        Supplier<Integer> minCapRadius = integer(b, "minCapRadius", d.capRadius().min(), 5, 200,
                "Smallest radius of the greisen cap in blocks.");
        Supplier<Integer> maxCapRadius = integer(b, "maxCapRadius", d.capRadius().max(), 5, 200,
                "Largest radius of the greisen cap in blocks.");
        Supplier<Integer> minCapThickness = integer(b, "minCapThickness", d.capThickness().min(), 1, 64,
                "Smallest thickness of the cap at the axis in blocks.");
        Supplier<Integer> maxCapThickness = integer(b, "maxCapThickness", d.capThickness().max(), 1, 64,
                "Largest thickness of the cap at the axis in blocks.");
        Supplier<Integer> minVeins = integer(b, "minVeins", d.veins().min(), 0, 200, "Fewest veins in the swarm.");
        Supplier<Integer> maxVeins = integer(b, "maxVeins", d.veins().max(), 0, 200, "Most veins in the swarm.");
        Supplier<Integer> minVeinWidth = integer(b, "minVeinWidth", d.veinWidth().min(), 1, 16,
                "Thinnest vein in blocks.");
        Supplier<Integer> maxVeinWidth = integer(b, "maxVeinWidth", d.veinWidth().max(), 1, 16,
                "Thickest vein in blocks.");
        Supplier<Integer> minVeinLength = integer(b, "minVeinLength", d.veinLength().min(), 30, 400,
                "Shortest vein in blocks.");
        Supplier<Integer> maxVeinLength = integer(b, "maxVeinLength", d.veinLength().max(), 30, 400,
                "Longest vein in blocks.");
        Supplier<Integer> minVeinHeight = integer(b, "minVeinHeight", d.veinHeight().min(), 1, 200,
                "Least height a vein rises above the roof in blocks.");
        Supplier<Integer> maxVeinHeight = integer(b, "maxVeinHeight", d.veinHeight().max(), 1, 200,
                "Most height a vein rises above the roof in blocks.");
        Supplier<Double> minVeinDip = decimal(b, "minVeinDip", d.veinDip().min(), 30.0, 90.0,
                "Least steepness of the veins in degrees.");
        Supplier<Double> maxVeinDip = decimal(b, "maxVeinDip", d.veinDip().max(), 30.0, 90.0,
                "Most steepness of the veins in degrees.");
        Supplier<Double> skarnChance = decimal(b, "skarnChance", d.skarnChance(), 0.0, 1.0,
                "Share of domes with a skarn lens and marble on their flank.");
        b.pop();
        Supplier<PlumeParams> plume = PlumeConfig.define(b, d.plume(), "dome");
        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(GraniteGreisen.ID), mineral -> true,
                Map.of());
        PARAMS = () -> new GreisenParams(cellSize.get(), chance.get(), jitter.get(),
                new IntRange(minDomes.get(), maxDomes.get()).ordered(),
                new IntRange(minSpacing.get(), maxSpacing.get()).ordered(),
                new IntRange(minRadius.get(), maxRadius.get()).ordered(),
                new IntRange(minCapRadius.get(), maxCapRadius.get()).ordered(),
                new IntRange(minCapThickness.get(), maxCapThickness.get()).ordered(),
                new IntRange(minVeins.get(), maxVeins.get()).ordered(),
                new IntRange(minVeinWidth.get(), maxVeinWidth.get()).ordered(),
                new IntRange(minVeinLength.get(), maxVeinLength.get()).ordered(),
                new IntRange(minVeinHeight.get(), maxVeinHeight.get()).ordered(),
                new DoubleRange(minVeinDip.get(), maxVeinDip.get()).ordered(), skarnChance.get(), minHeight.get(),
                placementAttempts.get(), plume.get());
        SPEC = b.build();
    }

    private GreisenConfig() {
    }

    /**
     * Reads the current parameters from the config.
     *
     * @return parameters with min/max pairs ordered
     */
    public static GreisenParams params() {
        return PARAMS.get();
    }
}
