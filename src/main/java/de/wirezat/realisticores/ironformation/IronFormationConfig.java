package de.wirezat.realisticores.ironformation;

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

/** Config of the iron formations: placement, layers, rich cap, red soil and the pan trail sources. */
public final class IronFormationConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<IronFormationParams> PARAMS;

    static {
        IronFormationParams d = IronFormationParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Where formations lie. They need a craton (set in the kimberlite config).").push("placement");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cellSize(), 500, 50000,
                "Grid cell size in blocks; each cell holds at most one formation.");
        Supplier<Double> chance = decimal(b, "chance", d.chance(), 0.0, 1.0, "Chance that a cell holds a formation.");
        Supplier<Double> jitter = decimal(b, "jitter", d.jitter(), 0.0, 0.5,
                "Share of the cell the belt centre may move away from the cell centre.");
        Supplier<Integer> anchorSamples = integer(b, "anchorSamples", d.anchorSamples(), 2, 64,
                "Terrain samples along the belt that set the height of the layer.");
        Supplier<Integer> maxRelief = integer(b, "maxRelief", d.maxRelief(), 0, 384,
                "Largest height difference along the belt; steeper cells hold no formation.");
        b.pop();

        b.comment("The tilted layers.").push("layers");
        Supplier<Integer> minLength = integer(b, "minLength", d.length().min(), 16, 10000, "Shortest belt in blocks.");
        Supplier<Integer> maxLength = integer(b, "maxLength", d.length().max(), 16, 10000, "Longest belt in blocks.");
        Supplier<Double> minDip = decimal(b, "minDip", d.dip().min(), 1.0, 89.0, "Flattest dip in degrees.");
        Supplier<Double> maxDip = decimal(b, "maxDip", d.dip().max(), 1.0, 89.0, "Steepest dip in degrees.");
        Supplier<Integer> minIron = integer(b, "minIron", d.iron().min(), 1, 200, "Thinnest iron layer in blocks.");
        Supplier<Integer> maxIron = integer(b, "maxIron", d.iron().max(), 1, 200, "Thickest iron layer in blocks.");
        Supplier<Double> manganeseChance = decimal(b, "manganeseChance", d.manganeseChance(), 0.0, 1.0,
                "Chance that a formation carries a manganese layer.");
        Supplier<Integer> minManganese = integer(b, "minManganese", d.manganese().min(), 1, 100,
                "Thinnest manganese layer in blocks.");
        Supplier<Integer> maxManganese = integer(b, "maxManganese", d.manganese().max(), 1, 100,
                "Thickest manganese layer in blocks.");
        Supplier<Integer> minFootwall = integer(b, "minFootwall", d.footwall().min(), 0, 100,
                "Thinnest quartzite below the iron in blocks.");
        Supplier<Integer> maxFootwall = integer(b, "maxFootwall", d.footwall().max(), 0, 100,
                "Thickest quartzite below the iron in blocks.");
        Supplier<Integer> minHanging = integer(b, "minHanging", d.hanging().min(), 0, 100,
                "Thinnest black shale on top in blocks.");
        Supplier<Integer> maxHanging = integer(b, "maxHanging", d.hanging().max(), 0, 100,
                "Thickest black shale on top in blocks.");
        Supplier<Integer> pinchOutY = integer(b, "pinchOutY", d.pinchOutY(), -64, 320,
                "Y about which the top of the iron layer has thinned out to nothing, frayed by a few blocks.");
        Supplier<Double> pinchOutRamp = decimal(b, "pinchOutRamp", d.pinchOutRamp(), 1.0, 5.0,
                "Height over which the layers thin out above that, as a multiple of the iron and footwall thickness.");
        Supplier<Double> taper = decimal(b, "taper", d.taper(), 0.01, 0.5,
                "Share of the length at each end over which the layers thin out.");
        Supplier<Integer> maxFaults = integer(b, "maxFaults", d.maxFaults(), 0, 10, "Most faults across a formation.");
        Supplier<Double> minThrow = decimal(b, "minFaultThrow", d.faultThrow().min(), 0.0, 100.0,
                "Smallest shift at a fault in blocks.");
        Supplier<Double> maxThrow = decimal(b, "maxFaultThrow", d.faultThrow().max(), 0.0, 100.0,
                "Largest shift at a fault in blocks.");
        b.pop();

        b.comment("The rich ore near the surface.").push("cap");
        Supplier<Integer> capDepth = integer(b, "depth", d.capDepth(), 0, 200,
                "Depth below the ground down to which the layers are rich ore.");
        Supplier<Double> capNoise = decimal(b, "noise", d.capNoise(), 0.0, 50.0, "Wobble of that depth in blocks.");
        Supplier<Double> capWavelength = decimal(b, "wavelength", d.capWavelength(), 1.0, 5000.0,
                "Size of the wobble in blocks.");
        b.pop();

        b.comment("Red soil over the rich ore and the sources of the pan trail.").push("surface");
        Supplier<Double> soilShare = decimal(b, "soilShare", d.soilShare(), 0.0, 1.0,
                "Share of the soil over the rich ore stained red, in patches.");
        Supplier<Integer> soilDepth = integer(b, "soilDepth", d.soilDepth(), 0, 16, "Deepest soil layer stained.");
        Supplier<Double> soilWavelength = decimal(b, "soilWavelength", d.soilWavelength(), 1.0, 5000.0,
                "Size of the red soil patches in blocks.");
        Supplier<Integer> trailSpacing = integer(b, "trailSpacing", d.trailSpacing(), 16, 10000,
                "Distance between the pan trail sources along the belt in blocks.");
        b.pop();
        Supplier<PlumeParams> plume = PlumeConfig.define(b, d.plume(), "formation");

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(IronFormationDeposit.ID),
                mineral -> true, Map.of());
        PARAMS = () -> new IronFormationParams(cellSize.get(), chance.get(), jitter.get(),
                new IntRange(minLength.get(), maxLength.get()).ordered(),
                new DoubleRange(minDip.get(), maxDip.get()).ordered(),
                new IntRange(minIron.get(), maxIron.get()).ordered(), manganeseChance.get(),
                new IntRange(minManganese.get(), maxManganese.get()).ordered(),
                new IntRange(minFootwall.get(), maxFootwall.get()).ordered(),
                new IntRange(minHanging.get(), maxHanging.get()).ordered(), capDepth.get(), capNoise.get(),
                capWavelength.get(), pinchOutY.get(), pinchOutRamp.get(), maxFaults.get(),
                new DoubleRange(minThrow.get(), maxThrow.get()).ordered(), anchorSamples.get(), maxRelief.get(),
                taper.get(), soilShare.get(), soilDepth.get(), soilWavelength.get(), trailSpacing.get(), plume.get());
        SPEC = b.build();
    }

    private IronFormationConfig() {
    }

    /**
     * Reads the current settings from the config.
     *
     * @return settings with contradicting ranges repaired
     */
    public static IronFormationParams params() {
        return PARAMS.get();
    }
}
