package de.wirezat.realisticores.laterite;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Feature config of the laterite field: which plateaus carry it, its zones and its surface hints. */
public final class LateriteConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<LateriteParams> PARAMS;

    static {
        LateriteParams d = LateriteParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Which columns count as a flat plateau in a savanna or jungle.").push("plateau");
        Supplier<Integer> minRise = integer(b, "minRise", d.plateau().minRise(), 0, 200,
                "Fewest blocks above sea level.");
        Supplier<Integer> reach = integer(b, "reach", d.plateau().reach(), 1, 32,
                "Distance in blocks to the four columns the height is compared with.");
        Supplier<Integer> maxDrop = integer(b, "maxDrop", d.plateau().maxDrop(), 0, 32,
                "Largest height difference to those columns.");
        Supplier<Integer> taper = integer(b, "taper", d.plateau().taper(), 1, 64,
                "Blocks from the plateau edge after which the profile reaches full thickness.");
        Supplier<Integer> grid = integer(b, "grid", d.plateau().grid(), 1, 16,
                "Spacing in blocks of the points the plateau is judged on.");
        b.pop();

        LateriteParams.ProfileParams p = d.profile();
        b.comment("Thickness and patches of the weathering zones.").push("profile");
        Supplier<Integer> minCrustDepth = integer(b, "minCrustDepth", p.crustDepth().min(), 0, 16,
                "Fewest blocks of soil above the crust or, in a gap, above the ore zone.");
        Supplier<Integer> maxCrustDepth = integer(b, "maxCrustDepth", p.crustDepth().max(), 0, 16,
                "Most blocks of soil above the crust or, in a gap, above the ore zone.");
        Supplier<Integer> minCrust = integer(b, "minCrust", p.crust().min(), 1, 16, "Thinnest closed crust.");
        Supplier<Integer> maxCrust = integer(b, "maxCrust", p.crust().max(), 1, 16, "Thickest closed crust.");
        Supplier<Double> closedShare = decimal(b, "closedShare", p.closedShare(), 0.0, 1.0,
                "Share of the profile area with closed crust; elsewhere the crust is broken up.");
        Supplier<Double> closedWavelength = decimal(b, "closedWavelength", p.closedWavelength(), 1.0, 5000.0,
                "Size of the closed crust patches in blocks.");
        Supplier<Double> lensShare = decimal(b, "lensShare", p.lensShare(), 0.0, 1.0,
                "Share of the plateau centre with a bauxite lens, less towards the edge.");
        Supplier<Double> lensWavelength = decimal(b, "lensWavelength", p.lensWavelength(), 1.0, 5000.0,
                "Size of the bauxite lenses in blocks.");
        Supplier<Integer> minOre = integer(b, "minOre", p.ore().min(), 0, 32,
                "Thinnest bauxite or limonite zone.");
        Supplier<Integer> maxOre = integer(b, "maxOre", p.ore().max(), 0, 32,
                "Thickest bauxite or limonite zone.");
        Supplier<Integer> minMottled = integer(b, "minMottled", p.mottled().min(), 0, 32,
                "Thinnest mottled zone.");
        Supplier<Integer> maxMottled = integer(b, "maxMottled", p.mottled().max(), 0, 32,
                "Thickest mottled zone.");
        Supplier<Integer> minSaprolite = integer(b, "minSaprolite", p.saprolite().min(), 0, 32,
                "Thinnest saprolite.");
        Supplier<Integer> maxSaprolite = integer(b, "maxSaprolite", p.saprolite().max(), 0, 32,
                "Thickest saprolite.");
        Supplier<Double> wavelength = decimal(b, "wavelength", p.wavelength(), 1.0, 5000.0,
                "Size of the waves of the zone boundaries in blocks.");
        b.pop();

        LateriteParams.SurfaceParams s = d.surface();
        b.comment("Hints on the surface.").push("surface");
        Supplier<Double> bowalShare = decimal(b, "bowalShare", s.bowalShare(), 0.0, 1.0,
                "Share of the closed crust columns where the bare crust reaches the surface.");
        Supplier<Double> bowalWavelength = decimal(b, "bowalWavelength", s.bowalWavelength(), 1.0, 5000.0,
                "Size of the bare crust patches in blocks.");
        Supplier<Double> looseDensity = decimal(b, "looseDensity", s.looseDensity(), 0.0, 1.0,
                "Chance of loose limonite pieces on a column over closed crust.");
        Supplier<Double> brokenDensity = decimal(b, "brokenDensity", s.brokenDensity(), 0.0, 1.0,
                "Chance of loose limonite pieces on a column over a gap of broken crust.");
        Supplier<Integer> looseMaxDepth = integer(b, "looseMaxDepth", s.looseMaxDepth(), 0, 16,
                "Deepest crust or ore zone that still sheds pieces.");
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(Laterite.ID),
                mineral -> mineral.fraction() < 1.0, Map.of("laterite_iron", "minecraft:coarse_dirt",
                        "bauxite", "realisticores:mottled_clay", "nickel_limonite", "realisticores:mottled_clay",
                        "garnierite", "realisticores:serpentine_saprolite"));
        PARAMS = () -> new LateriteParams(
                new LateriteParams.PlateauParams(minRise.get(), reach.get(), maxDrop.get(), taper.get(), grid.get()),
                new LateriteParams.ProfileParams(new IntRange(minCrustDepth.get(), maxCrustDepth.get()).ordered(),
                        new IntRange(minCrust.get(), maxCrust.get()).ordered(), closedShare.get(),
                        closedWavelength.get(), lensShare.get(), lensWavelength.get(),
                        new IntRange(minOre.get(), maxOre.get()).ordered(),
                        new IntRange(minMottled.get(), maxMottled.get()).ordered(),
                        new IntRange(minSaprolite.get(), maxSaprolite.get()).ordered(), wavelength.get()),
                new LateriteParams.SurfaceParams(bowalShare.get(), bowalWavelength.get(), looseDensity.get(),
                        brokenDensity.get(), looseMaxDepth.get()));
        SPEC = b.build();
    }

    private LateriteConfig() {
    }

    /**
     * Reads the current generation parameters from the config.
     *
     * @return parameters with contradicting ranges repaired
     */
    public static LateriteParams params() {
        return PARAMS.get();
    }
}
