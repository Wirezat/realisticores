package de.wirezat.realisticores.mafic;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.indicator.PlumeConfig;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Config of the mafic intrusions: placement, body, layers, veins, hints in the soil and the pan trail. */
public final class MaficConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;
    private static final Set<String> WHOLE_LAYER = Set.of("intrusion_chromite", "titanomagnetite");
    private static final Supplier<MaficParams> PARAMS;

    static {
        MaficParams d = MaficParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Where intrusions lie. They need a craton (set in the kimberlite config).").push("placement");
        Supplier<Integer> cellSize = integer(b, "cellSize", d.cells().cellSize(), 500, 50000,
                "Grid cell size in blocks; each cell holds at most one intrusion.");
        Supplier<Double> chance = decimal(b, "chance", d.cells().chance(), 0.0, 1.0,
                "Chance that a cell on a craton holds an intrusion.");
        Supplier<Double> jitter = decimal(b, "jitter", d.cells().jitter(), 0.0, 0.5,
                "Share of the cell the centre may move away from the cell centre.");
        b.pop();
        b.comment("Size and shape of an intrusion, a flat bowl.").push("body");
        Supplier<Double> minRadius = decimal(b, "minRadius", d.body().radius().min(), 16.0, 100.0,
                "Smallest half of the long axis in blocks.");
        Supplier<Double> maxRadius = decimal(b, "maxRadius", d.body().radius().max(), 16.0, 100.0,
                "Largest half of the long axis in blocks.");
        Supplier<Double> minAspect = decimal(b, "minAspect", d.body().minAspect(), 0.3, 1.0,
                "Smallest short axis as a share of the long axis.");
        Supplier<Double> depthShare = decimal(b, "depthShare", d.body().depthShare(), 0.05, 1.0,
                "Depth at the centre as a share of the radius.");
        Supplier<Double> rimRise = decimal(b, "rimRise", d.body().rimRise(), 0.0, 1.0,
                "Height of the rim above the rock surface as a share of the depth.");
        Supplier<Integer> soil = integer(b, "soil", d.body().soil(), 0, 16, "Blocks of soil assumed above the rock.");
        Supplier<Double> roof = decimal(b, "roof", d.body().roof(), 0.0, 64.0,
                "Height of the roof above the rim at the centre in blocks.");
        Supplier<Integer> anchorSamples = integer(b, "anchorSamples", d.body().anchorSamples(), 1, 33,
                "Terrain samples whose median sets the height of the intrusion.");
        Supplier<Double> edgeNoise = decimal(b, "edgeNoise", d.body().edgeNoise(), 0.0, 0.5,
                "Largest share by which the frayed outline narrows the radius.");
        Supplier<Double> edgeWavelength = decimal(b, "edgeWavelength", d.body().edgeWavelength(), 1.0, 500.0,
                "Size of the bulges of the outline in blocks.");
        Supplier<Double> waviness = decimal(b, "waviness", d.body().waviness(), 0.0, 4.0,
                "Largest shift of the layer boundaries in blocks.");
        Supplier<Double> wavinessWavelength = decimal(b, "wavinessWavelength", d.body().wavinessWavelength(), 1.0,
                500.0, "Size of the waves of the layer boundaries in blocks.");
        b.pop();
        b.comment("Heights of the layers above the floor, as shares of the depth of the body.").push("layers");
        Supplier<Double> sulfide = share(b, "sulfide", d.layers().sulfide(),
                "Top of the massive sulfide; it is at least one block thick.");
        Supplier<Double> chromititeLow = share(b, "chromititeLow", d.layers().chromititeLow(),
                "Lower chromitite layer.");
        Supplier<Double> chromititeHigh = share(b, "chromititeHigh", d.layers().chromititeHigh(),
                "Upper chromitite layer.");
        Supplier<Double> peridotite = share(b, "peridotite", d.layers().peridotite(), "Top of the peridotite.");
        Supplier<Double> reef = share(b, "reef", d.layers().reef(), "Platinum reef.");
        Supplier<Double> norite = share(b, "norite", d.layers().norite(), "Top of the norite; gabbro lies above.");
        Supplier<Double> magnetititeLow = share(b, "magnetititeLow", d.layers().magnetititeLow(),
                "Lower magnetitite layer.");
        Supplier<Double> magnetititeHigh = share(b, "magnetititeHigh", d.layers().magnetititeHigh(),
                "Upper magnetitite layer.");
        Supplier<Double> thickness = decimal(b, "thickness", d.layers().thickness(), 0.0, 8.0,
                "Thickness of the chromitite, reef and magnetitite layers in blocks.");
        Supplier<Double> reefWavelength = decimal(b, "reefWavelength", d.layers().reefWavelength(), 1.0, 100.0,
                "Size of the ore patches in the reef in blocks.");
        Supplier<Double> disseminatedShare = share(b, "disseminatedShare", d.layers().disseminatedShare(),
                "Share of the norite below the reef that carries pentlandite.");
        b.pop();
        b.comment("Chalcopyrite veins below the floor.").push("veins");
        Supplier<Integer> veinCount = integer(b, "count", d.veins().count(), 0, 32, "Veins per intrusion.");
        Supplier<Double> veinLength = decimal(b, "length", d.veins().length(), 1.0, 200.0,
                "Length of a vein in blocks.");
        Supplier<Double> veinDepth = decimal(b, "depth", d.veins().depth(), 0.0, 64.0,
                "Deepest reach below the floor at the middle of a vein in blocks.");
        Supplier<Double> veinHalfWidth = decimal(b, "halfWidth", d.veins().halfWidth(), 0.1, 8.0,
                "Half of the thickness of a vein in blocks.");
        b.pop();
        b.comment("Hints in the soil above an intrusion.").push("surface");
        Supplier<Double> ribShare = share(b, "ribShare", d.surface().ribShare(),
                "Share of the columns over gabbro, norite and chromitite where the rock breaks through the soil.");
        Supplier<Double> gossanShare = share(b, "gossanShare", d.surface().gossanShare(),
                "Share of the columns over the massive sulfide with rusty soil.");
        Supplier<Integer> gossanReach = integer(b, "gossanReach", d.surface().gossanReach(), 0, 16,
                "Blocks above and below the sulfide that still count as over it.");
        Supplier<Double> pieceShare = share(b, "pieceShare", d.surface().pieceShare(),
                "Share of the columns near a chromitite or magnetitite layer that carry loose pieces.");
        Supplier<Integer> pieceReach = integer(b, "pieceReach", d.surface().pieceReach(), 0, 16,
                "Blocks from an ore layer up to which pieces lie.");
        b.pop();
        Supplier<PlumeParams> plume = PlumeConfig.define(b, d.plume(), "intrusion");
        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(MaficIntrusion.ID),
                mineral -> !WHOLE_LAYER.contains(mineral.ore()), Map.of());
        PARAMS = () -> new MaficParams(new MaficParams.CellParams(cellSize.get(), chance.get(), jitter.get()),
                new MaficParams.BodyParams(new DoubleRange(minRadius.get(), maxRadius.get()).ordered(),
                        minAspect.get(), depthShare.get(), rimRise.get(), soil.get(), roof.get(), anchorSamples.get(),
                        edgeNoise.get(), edgeWavelength.get(), waviness.get(), wavinessWavelength.get()),
                new MaficParams.LayerParams(sulfide.get(), chromititeLow.get(), chromititeHigh.get(), peridotite.get(),
                        reef.get(), norite.get(), magnetititeLow.get(), magnetititeHigh.get(), thickness.get(),
                        reefWavelength.get(), disseminatedShare.get()),
                new MaficParams.VeinParams(veinCount.get(), veinLength.get(), veinDepth.get(), veinHalfWidth.get()),
                new MaficParams.SurfaceParams(ribShare.get(), gossanShare.get(), gossanReach.get(), pieceShare.get(),
                        pieceReach.get()), plume.get());
        SPEC = b.build();
    }

    private MaficConfig() {
    }

    /**
     * Defines a config value between 0 and 1.
     *
     * @param b config builder
     * @param name config key
     * @param value default
     * @param comment English comment
     * @return reader of the value
     */
    private static Supplier<Double> share(ModConfigSpec.Builder b, String name, double value, String comment) {
        return decimal(b, name, value, 0.0, 1.0, comment);
    }

    /**
     * Reads the current settings from the config.
     *
     * @return settings with contradicting ranges repaired
     */
    public static MaficParams params() {
        return PARAMS.get();
    }
}
