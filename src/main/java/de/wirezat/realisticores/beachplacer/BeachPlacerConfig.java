package de.wirezat.realisticores.beachplacer;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Config of the beach placer: coast, provinces, lenses, strips, pan draws and mineral shares. */
public final class BeachPlacerConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<BeachPlacerParams> PARAMS;

    static {
        BeachPlacerParams d = BeachPlacerParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("How far from the sea the layers reach, judged on biome samples.").push("coast");
        Supplier<Integer> grid = integer(b, "grid", d.coast().grid(), 1, 16,
                "Spacing of the biome samples in blocks.");
        Supplier<Integer> reach = integer(b, "reach", d.coast().reach(), 1, 64,
                "Largest distance to an ocean biome with layers, in blocks.");
        Supplier<Integer> beachReach = integer(b, "beachReach", d.coast().beachReach(), 0, 64,
                "Largest distance to a beach biome of the beach_placer_biomes tag, for dunes behind the beach.");
        b.pop();

        BeachPlacerParams.LensParams l = d.lens();
        b.comment("Heavy mineral coasts and the lenses on them.").push("lens");
        Supplier<Double> provinceShare = decimal(b, "provinceShare", l.provinceShare(), 0.0, 1.0,
                "Share of the coast that is a heavy mineral coast.");
        Supplier<Double> provinceWavelength = decimal(b, "provinceWavelength", l.provinceWavelength(), 1.0, 100000.0,
                "Size of the heavy mineral coasts in blocks.");
        Supplier<Double> share = decimal(b, "share", l.share(), 0.0, 1.0,
                "Share of a heavy mineral coast with a lens.");
        Supplier<Double> along = decimal(b, "alongWavelength", l.alongWavelength(), 1.0, 10000.0,
                "Length of the lenses along the coast in blocks.");
        Supplier<Double> across = decimal(b, "acrossWavelength", l.acrossWavelength(), 1.0, 1000.0,
                "Width of the lenses across the coast in blocks.");
        b.pop();

        Supplier<BeachPlacerParams.Strip> swash = strip(b, "swash", "The strip at the water line.", d.swash());
        Supplier<BeachPlacerParams.Strip> beach = strip(b, "beach", "The upper beach.", d.beach());
        Supplier<BeachPlacerParams.Strip> dune = strip(b, "dune", "The dunes behind the beach.", d.dune());

        b.comment("Layers.").push("layers");
        Supplier<Double> stormShare = decimal(b, "stormShare", d.stormShare(), 0.0, 1.0,
                "Share of upper beach columns where the top layer lies open after a storm.");
        Supplier<Double> stormWavelength = decimal(b, "stormWavelength", d.stormWavelength(), 1.0, 1000.0,
                "Size of the storm patches in blocks.");
        Supplier<Integer> openRise = integer(b, "openRise", d.openRise(), -64, 64,
                "Highest surface above sea level where the swash layer lies open.");
        Supplier<Integer> gap = integer(b, "gap", d.gap(), 0, 8, "Blocks of light sand between two layers.");
        b.pop();

        b.comment("Pan and locate.").push("use");
        Supplier<Integer> draws = integer(b, "draws", d.draws(), 1, 64,
                "Mineral draws per wash of heavy mineral sand; each draw picks a mineral by its share or nothing.");
        Supplier<Integer> searchLimit = integer(b, "searchLimit", d.searchLimit(), 16, 100000,
                "Farthest distance in blocks the locate command searches.");
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(BeachPlacer.ID), mineral -> true,
                Map.of());
        PARAMS = () -> new BeachPlacerParams(
                new BeachPlacerParams.CoastParams(grid.get(), reach.get(), beachReach.get()),
                new BeachPlacerParams.LensParams(provinceShare.get(), provinceWavelength.get(), share.get(),
                        along.get(), across.get()),
                swash.get(), beach.get(), dune.get(), stormShare.get(), stormWavelength.get(), openRise.get(),
                gap.get(), draws.get(), searchLimit.get());
        SPEC = b.build();
    }

    private BeachPlacerConfig() {
    }

    /**
     * Defines the section of one strip.
     *
     * @param b config builder
     * @param name section name
     * @param comment section comment
     * @param d default strip
     * @return reader of the strip
     */
    private static Supplier<BeachPlacerParams.Strip> strip(ModConfigSpec.Builder b, String name, String comment,
            BeachPlacerParams.Strip d) {
        b.comment(comment).push(name);
        Supplier<Integer> to = integer(b, "to", d.to(), 0, 64, "Largest coast distance of the strip in blocks.");
        Supplier<Integer> minLayers = integer(b, "minLayers", d.layers().min(), 1, 8,
                "Layers at the lens edge.");
        Supplier<Integer> maxLayers = integer(b, "maxLayers", d.layers().max(), 1, 8,
                "Layers in the lens core.");
        Supplier<Integer> minFirst = integer(b, "minFirstDepth", d.firstDepth().min(), 0, 8,
                "Shallowest top layer below the surface.");
        Supplier<Integer> maxFirst = integer(b, "maxFirstDepth", d.firstDepth().max(), 0, 8,
                "Deepest top layer below the surface.");
        b.pop();
        return () -> new BeachPlacerParams.Strip(to.get(), new IntRange(minLayers.get(), maxLayers.get()).ordered(),
                new IntRange(minFirst.get(), maxFirst.get()).ordered());
    }

    /**
     * Reads the current settings.
     *
     * @return the settings
     */
    public static BeachPlacerParams params() {
        return PARAMS.get();
    }
}
