package de.wirezat.realisticores.ophiolite;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.flag;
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

/** Feature config of the ophiolite massifs: where they lie, their size, their serpentinite and barren soil. */
public final class OphioliteConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<OphioliteParams> PARAMS;
    private static final Map<String, Supplier<Boolean>> REFINING;

    static {
        OphioliteParams d = OphioliteParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("The grid of massifs.").push("cells");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cells().cellSize(), 200, 50000,
                "Edge of a grid cell in blocks; each cell holds at most one massif.");
        Supplier<Double> jitter = decimal(b, "jitter", d.cells().jitter(), 0.0, 0.5,
                "Largest offset of a massif centre from its cell centre, as a share of the cell.");
        Supplier<Double> chance = decimal(b, "chance", d.cells().chance(), 0.0, 1.0,
                "Chance of a massif in a cell whose centre lies outside savannas and jungles.");
        Supplier<Double> tropicalChance = decimal(b, "tropicalChance", d.cells().tropicalChance(), 0.0, 1.0,
                "Chance of a massif in a cell whose centre lies in a savanna or jungle.");
        b.pop();

        b.comment("Size and shape of a massif.").push("body");
        Supplier<Integer> minDiameter = integer(b, "minDiameter", d.body().diameter().min(), 8, 1000,
                "Smallest diameter in blocks, the geometric mean of both axes.");
        Supplier<Integer> maxDiameter = integer(b, "maxDiameter", d.body().diameter().max(), 8, 1000,
                "Largest diameter in blocks, the geometric mean of both axes.");
        Supplier<Double> elongation = decimal(b, "elongation", d.body().elongation(), 1.0, 10.0,
                "Largest ratio of the long to the short axis.");
        Supplier<Integer> minDepth = integer(b, "minDepth", d.body().depth().min(), 1, 300,
                "Fewest blocks from the surface to the bottom of the lens at its middle.");
        Supplier<Integer> maxDepth = integer(b, "maxDepth", d.body().depth().max(), 1, 300,
                "Most blocks from the surface to the bottom of the lens at its middle.");
        Supplier<Double> edgeNoise = decimal(b, "edgeNoise", d.body().edgeNoise(), 0.0, 0.5,
                "Largest change of the radius by the frayed rim, as a share of the radius.");
        Supplier<Double> edgeWavelength = decimal(b, "edgeWavelength", d.body().edgeWavelength(), 1.0, 500.0,
                "Size of the bulges of the rim in blocks.");
        b.pop();

        b.comment("Where serpentinite replaces peridotite.").push("serpentinization");
        Supplier<Double> rim = decimal(b, "rim", d.serpentinization().rim(), 0.0, 1.0,
                "Share of the radius along the rim that is serpentinite.");
        Supplier<Integer> top = integer(b, "top", d.serpentinization().top(), 0, 100,
                "Blocks below the surface that are serpentinite.");
        Supplier<Double> veinShare = decimal(b, "veinShare", d.serpentinization().veinShare(), 0.0, 1.0,
                "Share of the core in serpentinite bands along joints.");
        Supplier<Double> wavelength = decimal(b, "wavelength", d.serpentinization().wavelength(), 1.0, 500.0,
                "Size of the waves of the serpentinite boundaries and bands in blocks.");
        b.pop();

        b.comment("Barren soil over a massif.").push("surface");
        Supplier<Double> barrenShare = decimal(b, "barrenShare", d.surface().barrenShare(), 0.0, 1.0,
                "Share of the footprint where grass and dirt turn into coarse dirt.");
        Supplier<Double> barrenWavelength = decimal(b, "barrenWavelength", d.surface().barrenWavelength(), 1.0,
                500.0, "Size of the barren patches in blocks.");
        b.pop();

        b.comment("Chromitite lenses in the peridotite core.").push("pods");
        Supplier<Double> podChance = decimal(b, "chance", d.pods().chance(), 0.0, 1.0,
                "Chance that a massif holds chromitite lenses.");
        Supplier<Integer> minPods = integer(b, "minCount", d.pods().count().min(), 1, 32, "Fewest lenses.");
        Supplier<Integer> maxPods = integer(b, "maxCount", d.pods().count().max(), 1, 32, "Most lenses.");
        Supplier<Double> minPodLength = decimal(b, "minLength", d.pods().length().min(), 1.0, 64.0,
                "Shortest lens in blocks.");
        Supplier<Double> maxPodLength = decimal(b, "maxLength", d.pods().length().max(), 1.0, 64.0,
                "Longest lens in blocks.");
        Supplier<Double> minPodThickness = decimal(b, "minThickness", d.pods().thickness().min(), 1.0, 32.0,
                "Thinnest lens in blocks.");
        Supplier<Double> maxPodThickness = decimal(b, "maxThickness", d.pods().thickness().max(), 1.0, 32.0,
                "Thickest lens in blocks.");
        b.pop();
        Supplier<PlumeParams> plume = PlumeConfig.define(b, d.plume(), "chromitite-bearing massif");

        b.comment("Recipes that win metals from osmiridium. A recipe that is off is missing after the next /reload.")
                .push("refining");
        REFINING = Map.of(
                "osmium", flag(b, "osmium", true, "Osmiridium and nitratine give raw osmium at the crafting table."),
                "iridium", flag(b, "iridium", true, "Osmiridium roasts to raw iridium in furnace and blast furnace."));
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(Ophiolite.ID), mineral -> false,
                Map.of());
        PARAMS = () -> new OphioliteParams(
                new OphioliteParams.CellParams(cellSize.get(), jitter.get(), chance.get(), tropicalChance.get()),
                new OphioliteParams.BodyParams(new IntRange(minDiameter.get(), maxDiameter.get()).ordered(),
                        elongation.get(), new IntRange(minDepth.get(), maxDepth.get()).ordered(), edgeNoise.get(),
                        edgeWavelength.get()),
                new OphioliteParams.SerpentinizationParams(rim.get(), top.get(), veinShare.get(), wavelength.get()),
                new OphioliteParams.SurfaceParams(barrenShare.get(), barrenWavelength.get()),
                new OphioliteParams.PodParams(podChance.get(), new IntRange(minPods.get(), maxPods.get()).ordered(),
                        new DoubleRange(minPodLength.get(), maxPodLength.get()).ordered(),
                        new DoubleRange(minPodThickness.get(), maxPodThickness.get()).ordered()), plume.get());
        SPEC = b.build();
    }

    private OphioliteConfig() {
    }

    /**
     * Reads the current generation parameters from the config.
     *
     * @return parameters with contradicting ranges repaired
     */
    public static OphioliteParams params() {
        return PARAMS.get();
    }

    /**
     * Tells whether the refining of osmiridium into a metal is switched on.
     *
     * @param metal metal the recipe yields, {@code osmium} or {@code iridium}
     * @return true while the switch of the metal is on, false for an unknown metal
     */
    public static boolean refines(String metal) {
        Supplier<Boolean> on = REFINING.get(metal);
        return on != null && on.get();
    }
}
