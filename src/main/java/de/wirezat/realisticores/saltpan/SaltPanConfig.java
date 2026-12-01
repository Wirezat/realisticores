package de.wirezat.realisticores.saltpan;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Feature config of the salt pans: where the crust lies, the coast and the patches of lithium and nitratine. */
public final class SaltPanConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Map<String, String> DEFAULT_REPLACEMENTS = Map.of("salt_crust", "minecraft:sand",
            "lithium_crust", "realisticores:salt_crust", "nitratine_crust", "realisticores:salt_crust");
    private static final Supplier<SaltPanParams> PARAMS;

    static {
        SaltPanParams d = SaltPanParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Where the crust lies.").push("pan");
        Supplier<Integer> maxRise = integer(b, "maxRise", d.maxRise(), 0, 100,
                "Highest ground above sea level of a pan grid point, in blocks.");
        Supplier<Integer> reach = integer(b, "reach", d.reach(), 1, 64,
                "Distance to the four points a grid point is compared with, in blocks.");
        Supplier<Integer> maxDrop = integer(b, "maxDrop", d.maxDrop(), 0, 64,
                "Largest height difference to those points, in blocks.");
        Supplier<Integer> grid = integer(b, "grid", d.grid(), 1, 64, "Spacing of the pan grid in blocks.");
        Supplier<Double> share = decimal(b, "share", d.share(), 0.0, 1.0,
                "Share of the flat dry lowland that lies in pan patches.");
        Supplier<Double> wavelength = decimal(b, "wavelength", d.wavelength(), 1.0, 1000.0,
                "Size of the pan patches in blocks.");
        Supplier<Double> patchMargin = decimal(b, "patchMargin", d.patchMargin(), 0.0, 1.0,
                "How far above the share the patch noise at a grid point may lie for its cell to be checked.");
        Supplier<Double> patchEdge = decimal(b, "patchEdge", d.patchEdge(), 0.01, 1.0,
                "Width of the patch rim in units of the patch noise rank.");
        Supplier<Double> minRim = decimal(b, "minRim", d.rim().min(), 0.0, 1.0,
                "Lowest pan factor above which the crust lies; the threshold wiggles between minRim and maxRim.");
        Supplier<Double> maxRim = decimal(b, "maxRim", d.rim().max(), 0.0, 1.0,
                "Highest pan factor above which the crust lies.");
        Supplier<Double> rimWavelength = decimal(b, "rimWavelength", d.rimWavelength(), 1.0, 500.0,
                "Size of the wiggles of the crust edge in blocks.");
        Supplier<Integer> taper = integer(b, "taper", d.taper(), 1, 512,
                "Distance from the nearest grid point outside the pan over which the ground rises to its own height.");
        Supplier<Integer> levelReach = integer(b, "levelReach", d.levelReach(), 0, 512,
                "Radius around a grid point whose lowest pan grid point sets the pan level, in blocks.");
        Supplier<Integer> minGypsum = integer(b, "minGypsum", d.gypsum().min(), 0, 20,
                "Fewest blocks of gypsum under the crust.");
        Supplier<Integer> maxGypsum = integer(b, "maxGypsum", d.gypsum().max(), 0, 20,
                "Most blocks of gypsum under the crust.");
        b.pop();

        b.comment("The coastal sabkha.").push("coast");
        Supplier<Integer> coastReach = integer(b, "reach", d.coastReach(), 0, 512,
                "Distance within which an ocean or beach makes the crust a coastal sabkha, in blocks.");
        Supplier<Integer> coastGrid = integer(b, "grid", d.coastGrid(), 1, 128,
                "Spacing of the biome samples for the coast, in blocks.");
        b.pop();

        b.comment("Patches of lithium and nitratine crust in inland pans.").push("patches");
        Supplier<Double> patchWavelength = decimal(b, "wavelength", d.patchWavelength(), 1.0, 500.0,
                "Size of the patches in blocks.");
        Supplier<Double> patchShare = decimal(b, "share", d.patchShare(), 0.01, 1.0,
                "Share of the inland crust inside the patches of one such ore.");
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(SaltPan.ID),
                mineral -> mineral.fraction() < 1.0, DEFAULT_REPLACEMENTS);
        PARAMS = () -> new SaltPanParams(maxRise.get(), reach.get(), maxDrop.get(), grid.get(), share.get(),
                wavelength.get(), patchMargin.get(), patchEdge.get(), taper.get(), levelReach.get(),
                new DoubleRange(minRim.get(), maxRim.get()).ordered(), rimWavelength.get(), coastReach.get(),
                coastGrid.get(),
                new IntRange(minGypsum.get(), maxGypsum.get()).ordered(), patchWavelength.get(), patchShare.get());
        SPEC = b.build();
    }

    private SaltPanConfig() {
    }

    /**
     * Reads the current generation parameters from the config.
     *
     * @return parameters with contradicting ranges repaired
     */
    public static SaltPanParams params() {
        return PARAMS.get();
    }
}
