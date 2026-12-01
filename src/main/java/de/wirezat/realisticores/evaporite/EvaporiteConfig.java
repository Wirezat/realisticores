package de.wirezat.realisticores.evaporite;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Feature config of the evaporite basins: where they lie, their layers, salt domes and emerald veins. */
public final class EvaporiteConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Map<String, String> DEFAULT_REPLACEMENTS = Map.of("rock_salt", "realisticores:anhydrite",
            "sylvite", "realisticores:rock_salt", "native_sulfur", "minecraft:calcite", "emerald",
            "minecraft:calcite");
    private static final Supplier<EvaporiteParams> PARAMS;

    static {
        EvaporiteParams d = EvaporiteParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("The grid of basins.").push("cells");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cells().cellSize(), 200, 50000,
                "Edge of a grid cell in blocks; each cell holds at most one basin.");
        Supplier<Double> chance = decimal(b, "chance", d.cells().chance(), 0.0, 1.0,
                "Chance of a basin in a cell with a dry sample point.");
        b.pop();

        b.comment("Outline and depth of a basin.").push("basin");
        Supplier<IntRange> radius = range(b, "Radius", d.basin().radius(), 16, 2000,
                "half axis in blocks, the geometric mean of both half axes.");
        Supplier<Double> minAspect = decimal(b, "minAspect", d.basin().minAspect(), 0.1, 1.0,
                "Smallest ratio of the short to the long axis.");
        Supplier<Double> outlineNoise = decimal(b, "outlineNoise", d.basin().outlineNoise(), 0.0, 0.5,
                "Largest change of the distance to the rim, as a share.");
        Supplier<Double> outlineWavelength = decimal(b, "outlineWavelength", d.basin().outlineWavelength(), 1.0,
                5000.0, "Size of the bulges of the rim in blocks.");
        Supplier<IntRange> cover = range(b, "Cover", d.basin().cover(), 0, 200,
                "blocks from the basin datum down to the top of the sequence.");
        Supplier<Double> taperFrom = decimal(b, "taperFrom", d.basin().taperFrom(), 0.0, 1.0,
                "Relative distance from the centre where the layers start to thin out.");
        b.pop();

        b.comment("Terrain rules.").push("relief");
        Supplier<Integer> foldedRise = integer(b, "foldedRise", d.relief().foldedRise(), 1, 300,
                "Blocks a rim point must rise above the datum to count as mountain foot.");
        Supplier<Integer> foldedPoints = integer(b, "foldedPoints", d.relief().foldedPoints(), 1, 8,
                "Rim points out of eight that must rise so to make a folded basin.");
        Supplier<Integer> mountainRelief = integer(b, "mountainRelief", d.relief().mountainRelief(), 1, 400,
                "Largest inner relief in blocks; above it there is no basin.");
        b.pop();

        b.comment("Thickness of the sequence at the basin centre.").push("layers");
        Supplier<IntRange> carbonate = range(b, "Carbonate", d.layers().carbonate(), 0, 50,
                "calcite at the base in blocks.");
        Supplier<IntRange> sulfate = range(b, "Sulfate", d.layers().sulfate(), 0, 50, "anhydrite in blocks.");
        Supplier<IntRange> salt = range(b, "Salt", d.layers().salt(), 0, 100, "rock salt in blocks.");
        Supplier<IntRange> potash = range(b, "Potash", d.layers().potash(), 0, 50,
                "sylvite layer on top of the salt in blocks.");
        Supplier<Double> potashReach = decimal(b, "potashReach", d.layers().potashReach(), 0.0, 1.0,
                "Relative distance from the centre up to which the potash layer lies.");
        Supplier<IntRange> blackShale = range(b, "BlackShale", d.layers().blackShale(), 0, 50,
                "black shale over the sequence of a folded basin in blocks.");
        Supplier<Double> layerWavelength = decimal(b, "wavelength", d.layers().wavelength(), 1.0, 500.0,
                "Size of the waves of the layer boundaries in blocks.");
        b.pop();

        b.comment("Folds of a folded basin.").push("fold");
        Supplier<IntRange> amplitude = range(b, "Amplitude", d.fold().amplitude(), 0, 50,
                "height of the folds in blocks.");
        Supplier<IntRange> foldWavelength = range(b, "Wavelength", d.fold().wavelength(), 8, 2000,
                "distance between two folds in blocks.");
        b.pop();

        b.comment("Salt domes and their cap rock.").push("domes");
        Supplier<IntRange> count = range(b, "Count", d.domes().count(), 0, 20, "domes per basin.");
        Supplier<IntRange> diameter = range(b, "Diameter", d.domes().diameter(), 4, 400,
                "width of the head in blocks.");
        Supplier<Double> stem = decimal(b, "stem", d.domes().stem(), 0.1, 1.0,
                "Width of the stem as a share of the head.");
        Supplier<Double> headShare = decimal(b, "headShare", d.domes().headShare(), 0.01, 1.0,
                "Upper share of the dome height over which it widens to the head.");
        Supplier<IntRange> topDepth = range(b, "TopDepth", d.domes().topDepth(), 0, 100,
                "blocks from the surface down to the head.");
        Supplier<IntRange> cap = range(b, "Cap", d.domes().cap(), 1, 50, "thickness of the cap rock in blocks.");
        Supplier<Double> glacierShare = decimal(b, "glacierShare", d.domes().glacierShare(), 0.0, 1.0,
                "Share of domes without cap rock whose salt reaches the surface in dry biomes.");
        Supplier<Double> potashStreaks = decimal(b, "potashStreaks", d.domes().potashStreaks(), 0.0, 1.0,
                "Share of the dome salt in sylvite streaks.");
        Supplier<Double> domeReach = decimal(b, "reach", d.domes().reach(), 0.0, 1.0,
                "Largest relative distance of a dome from the basin centre.");
        b.pop();

        b.comment("Emerald veins of a folded basin.").push("emerald");
        Supplier<IntRange> faults = range(b, "Faults", d.emerald().faults(), 0, 10, "faults per folded basin.");
        Supplier<IntRange> veinWidth = range(b, "VeinWidth", d.emerald().veinWidth(), 1, 10,
                "width of a calcite vein in blocks.");
        b.pop();

        b.comment("Outcrops at the surface.").push("surface");
        Supplier<Double> capOutcrop = decimal(b, "capOutcrop", d.surface().capOutcrop(), 0.0, 1.0,
                "Share of the ground over a cap rock just below the surface that turns into gypsum.");
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(EvaporiteBasin.ID),
                mineral -> mineral.fraction() < 1.0, DEFAULT_REPLACEMENTS);
        PARAMS = () -> new EvaporiteParams(new EvaporiteParams.CellParams(cellSize.get(), chance.get()),
                new EvaporiteParams.BasinParams(radius.get(), minAspect.get(), outlineNoise.get(),
                        outlineWavelength.get(), cover.get(), taperFrom.get()),
                new EvaporiteParams.ReliefParams(foldedRise.get(), foldedPoints.get(), mountainRelief.get()),
                new EvaporiteParams.LayerParams(carbonate.get(), sulfate.get(), salt.get(), potash.get(),
                        potashReach.get(), blackShale.get(), layerWavelength.get()),
                new EvaporiteParams.FoldParams(amplitude.get(), foldWavelength.get()),
                new EvaporiteParams.DomeParams(count.get(), diameter.get(), stem.get(), headShare.get(),
                        topDepth.get(), cap.get(), glacierShare.get(), potashStreaks.get(), domeReach.get()),
                new EvaporiteParams.EmeraldParams(faults.get(), veinWidth.get()),
                new EvaporiteParams.SurfaceParams(capOutcrop.get()));
        SPEC = b.build();
    }

    private EvaporiteConfig() {
    }

    /**
     * Defines a whole-number range as two values {@code min<Name>} and {@code max<Name>}.
     *
     * @param b builder positioned in the section
     * @param name name of the range after {@code min}/{@code max}
     * @param value default range
     * @param lowest smallest allowed value
     * @param highest largest allowed value
     * @param what end of the comment, after "Smallest"/"Largest"
     * @return reader of the range, ordered
     */
    private static Supplier<IntRange> range(ModConfigSpec.Builder b, String name, IntRange value, int lowest,
            int highest, String what) {
        Supplier<Integer> min = integer(b, "min" + name, value.min(), lowest, highest, "Smallest " + what);
        Supplier<Integer> max = integer(b, "max" + name, value.max(), lowest, highest, "Largest " + what);
        return () -> new IntRange(min.get(), max.get()).ordered();
    }

    /**
     * Reads the current generation parameters from the config.
     *
     * @return parameters with contradicting ranges repaired
     */
    public static EvaporiteParams params() {
        return PARAMS.get();
    }
}
