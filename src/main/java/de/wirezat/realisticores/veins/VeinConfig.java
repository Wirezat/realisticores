package de.wirezat.realisticores.veins;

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

/** Feature config of the ore veins: where the districts form and how their veins are built. */
public final class VeinConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<VeinParams> PARAMS;

    static {
        VeinParams d = VeinParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Groups of ore vein districts in hilly ground.").push("cluster");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cellSize(), 256, 100000,
                "Grid cell size in blocks; each cell holds at most one group.");
        Supplier<Double> chance = decimal(b, "chance", d.chance(), 0.0, 1.0, "Probability that a cell holds a group.");
        Supplier<Double> jitter = decimal(b, "jitter", d.jitter(), 0.0, 0.5,
                "Largest offset of a group from its cell centre, as a fraction of the cell size.");
        Supplier<Integer> minDistricts = integer(b, "minDistricts", d.districts().min(), 1, 20,
                "Fewest districts tried per group.");
        Supplier<Integer> maxDistricts = integer(b, "maxDistricts", d.districts().max(), 1, 20,
                "Most districts tried per group.");
        Supplier<Integer> minSpacing = integer(b, "minSpacing", d.spacing().min(), 50, 5000,
                "Smallest distance between neighbouring districts of a group, in blocks.");
        Supplier<Integer> maxSpacing = integer(b, "maxSpacing", d.spacing().max(), 50, 5000,
                "Largest distance between neighbouring districts of a group, in blocks.");
        Supplier<Integer> minPorphyryDistance = integer(b, "minPorphyryDistance", d.porphyryDistance().min(), 0,
                5000, "Smallest distance of a group from a porphyry body in its cell, in blocks.");
        Supplier<Integer> maxPorphyryDistance = integer(b, "maxPorphyryDistance", d.porphyryDistance().max(), 0,
                5000, "Largest distance of a group from a porphyry body in its cell, in blocks.");
        Supplier<Integer> minHeight = integer(b, "minHeight", d.minHeight(), -64, 320,
                "Lowest terrain height at a district's centre.");
        Supplier<Integer> placementAttempts = integer(b, "placementAttempts", d.placementAttempts(), 1, 100,
                "Tries to find high enough ground for each district before it is skipped.");
        b.pop();
        b.comment("Shape of a district: its andesite cover and its veins.").push("district");
        Supplier<Integer> minRadius = integer(b, "minRadius", d.radius().min(), 10, 300,
                "Smallest radius of the andesite cover in blocks.");
        Supplier<Integer> maxRadius = integer(b, "maxRadius", d.radius().max(), 10, 300,
                "Largest radius of the andesite cover in blocks.");
        Supplier<Integer> minCover = integer(b, "minCover", d.cover().min(), 1, 200,
                "Thinnest andesite cover in blocks.");
        Supplier<Integer> maxCover = integer(b, "maxCover", d.cover().max(), 1, 200,
                "Thickest andesite cover in blocks.");
        Supplier<Integer> minVeins = integer(b, "minVeins", d.veins().min(), 0, 100, "Fewest veins in a district.");
        Supplier<Integer> maxVeins = integer(b, "maxVeins", d.veins().max(), 0, 100, "Most veins in a district.");
        Supplier<Integer> minVeinLength = integer(b, "minVeinLength", d.veinLength().min(), 10, 300,
                "Shortest vein in blocks.");
        Supplier<Integer> maxVeinLength = integer(b, "maxVeinLength", d.veinLength().max(), 10, 300,
                "Longest vein in blocks.");
        Supplier<Double> minVeinWidth = decimal(b, "minVeinWidth", d.veinWidth().min(), 0.5, 8.0,
                "Thinnest mean vein thickness in blocks.");
        Supplier<Double> maxVeinWidth = decimal(b, "maxVeinWidth", d.veinWidth().max(), 0.5, 8.0,
                "Thickest mean vein thickness in blocks.");
        Supplier<Double> minVeinDip = decimal(b, "minVeinDip", d.veinDip().min(), 60.0, 90.0,
                "Least steepness of the veins in degrees.");
        Supplier<Double> maxVeinDip = decimal(b, "maxVeinDip", d.veinDip().max(), 60.0, 90.0,
                "Most steepness of the veins in degrees.");
        Supplier<Integer> minVeinEnd = integer(b, "minVeinEnd", d.veinEnd().min(), -60, 60,
                "Deepest lower end of a vein.");
        Supplier<Integer> maxVeinEnd = integer(b, "maxVeinEnd", d.veinEnd().max(), -60, 60,
                "Highest lower end of a vein.");
        b.pop();
        Supplier<PlumeParams> plume = PlumeConfig.define(b, d.plume(), "district");
        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(OreVeins.ID), mineral -> true,
                Map.of());
        PARAMS = () -> new VeinParams(cellSize.get(), chance.get(), jitter.get(),
                new IntRange(minDistricts.get(), maxDistricts.get()).ordered(),
                new IntRange(minSpacing.get(), maxSpacing.get()).ordered(),
                new IntRange(minPorphyryDistance.get(), maxPorphyryDistance.get()).ordered(), minHeight.get(),
                placementAttempts.get(), new IntRange(minRadius.get(), maxRadius.get()).ordered(),
                new IntRange(minCover.get(), maxCover.get()).ordered(),
                new IntRange(minVeins.get(), maxVeins.get()).ordered(),
                new IntRange(minVeinLength.get(), maxVeinLength.get()).ordered(),
                new DoubleRange(minVeinWidth.get(), maxVeinWidth.get()).ordered(),
                new DoubleRange(minVeinDip.get(), maxVeinDip.get()).ordered(),
                new IntRange(minVeinEnd.get(), maxVeinEnd.get()).ordered(), plume.get());
        SPEC = b.build();
    }

    private VeinConfig() {
    }

    /**
     * Reads the current parameters from the config.
     *
     * @return parameters with min/max pairs ordered
     */
    public static VeinParams params() {
        return PARAMS.get();
    }
}
