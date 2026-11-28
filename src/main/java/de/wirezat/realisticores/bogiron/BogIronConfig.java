package de.wirezat.realisticores.bogiron;

import static de.wirezat.realisticores.config.ConfigValues.decimal;
import static de.wirezat.realisticores.config.ConfigValues.integer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Feature config of bog iron: where wet lowland lies, how much crust and lake ore it holds and its hints. */
public final class BogIronConfig {
    public static final ModConfigSpec SPEC;
    public static final MineralConfig MINERALS;

    private static final Supplier<BogIronParams> PARAMS;

    static {
        BogIronParams d = BogIronParams.defaults();
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Where land counts as wet lowland.").push("lowland");
        Supplier<Integer> rise = integer(b, "rise", d.lowland().rise(), 0, 64,
                "Blocks above sea level up to which land counts as lowland.");
        Supplier<Integer> wetRise = integer(b, "wetRise", d.lowland().wetRise(), 0, 64,
                "The same in swamps, mangrove swamps and rivers.");
        Supplier<Double> wetBonus = decimal(b, "wetBonus", d.lowland().wetBonus(), 0.0, 10.0,
                "Factor on the crust share in swamps, mangrove swamps and rivers.");
        Supplier<Integer> marshDepth = integer(b, "marshDepth", d.lowland().marshDepth(), 0, 16,
                "Water depth up to which a swamp, mangrove swamp or river still counts as land.");
        b.pop();

        b.comment("The crust below the surface.").push("crust");
        Supplier<Double> crustShare = decimal(b, "share", d.crust().share(), 0.0, 1.0,
                "Share of the lowland columns with crust.");
        Supplier<Double> crustWavelength = decimal(b, "wavelength", d.crust().wavelength(), 1.0, 5000.0,
                "Size of the crust patches in blocks.");
        Supplier<Integer> minDepth = integer(b, "minDepth", d.crust().depth().min(), 0, 16,
                "Fewest blocks from the surface to the top of the crust under the sod.");
        Supplier<Integer> maxDepth = integer(b, "maxDepth", d.crust().depth().max(), 0, 16,
                "Most blocks from the surface to the top of the crust under the sod.");
        Supplier<Double> outcropShare = decimal(b, "outcropShare", d.crust().outcropShare(), 0.0, 1.0,
                "Share of the crust columns where the crust reaches the surface and replaces the top block.");
        Supplier<Double> depthWavelength = decimal(b, "depthWavelength", d.crust().depthWavelength(), 1.0, 5000.0,
                "Size of the patches of equal crust depth and of the outcrops in blocks.");
        Supplier<Integer> minThickness = integer(b, "minThickness", d.crust().thickness().min(), 1, 16,
                "Thinnest crust in blocks.");
        Supplier<Integer> maxThickness = integer(b, "maxThickness", d.crust().thickness().max(), 1, 16,
                "Thickest crust in blocks.");
        Supplier<Integer> subsoilDepth = integer(b, "subsoilDepth", d.crust().subsoilDepth(), 0, 16,
                "Thickness of the clay layer below the crust in blocks.");
        b.pop();

        b.comment("Lake ore in shallow lakes and rivers.").push("lake");
        Supplier<Double> lakeShare = decimal(b, "share", d.lake().share(), 0.0, 1.0,
                "Share of the shallow lake bed with ore; the ore lies on the patches of the crust.");
        Supplier<Integer> lakeMaxDepth = integer(b, "maxDepth", d.lake().maxDepth(), 1, 16,
                "Deepest water that still holds ore.");
        Supplier<Integer> mudDepth = integer(b, "mudDepth", d.lake().mudDepth(), 0, 16,
                "Thickness of the lake mud below the ore in blocks.");
        b.pop();

        b.comment("Rich and poor regions.").push("richness");
        Supplier<Double> richMin = decimal(b, "min", d.richness().min(), 0.0, 10.0,
                "Factor on both shares in the poorest regions.");
        Supplier<Double> richMax = decimal(b, "max", d.richness().max(), 0.0, 10.0,
                "Factor on both shares in the richest regions.");
        Supplier<Double> richWavelength = decimal(b, "wavelength", d.richness().wavelength(), 1.0, 50000.0,
                "Size of a region in blocks.");
        b.pop();

        BogIronParams.SurfaceParams s = d.surface();
        b.comment("Hints on the surface and regrowing iron sheen.").push("surface");
        Supplier<Double> looseDensity = decimal(b, "looseDensity", s.looseDensity(), 0.0, 1.0,
                "Chance of loose limonite pieces on a column right above the crust.");
        Supplier<Integer> looseMaxDepth = integer(b, "looseMaxDepth", s.looseMaxDepth(), 0, 16,
                "Deepest crust that still sheds pieces.");
        Supplier<Integer> soilFringe = integer(b, "soilFringe", s.soilFringe(), 0, 16,
                "Deepest crust that still stains the soil with ochre.");
        Supplier<Double> soilShare = decimal(b, "soilShare", s.soilShare(), 0.0, 1.0,
                "Share of the columns over a shallow crust with ochre soil.");
        Supplier<Double> soilWavelength = decimal(b, "soilWavelength", s.soilWavelength(), 1.0, 5000.0,
                "Size of the ochre soil patches in blocks.");
        Supplier<Double> sheenDensity = decimal(b, "sheenDensity", s.sheenDensity(), 0.0, 1.0,
                "Share of the ore columns under water with iron sheen; none where the water freezes.");
        Supplier<Double> shoreDensity = decimal(b, "shoreDensity", s.shoreDensity(), 0.0, 1.0,
                "Chance of a piece on a shore column next to lake ore.");
        Supplier<Integer> sheenRegrowDepth = integer(b, "sheenRegrowDepth", s.sheenRegrowDepth(), 1, 16,
                "Deepest still water over ore on which iron sheen regrows.");
        Supplier<Double> sheenRegrowChance = decimal(b, "sheenRegrowChance", s.sheenRegrowChance(), 0.0, 1.0,
                "Chance per random tick of an ore block that iron sheen regrows above it.");
        b.pop();

        MINERALS = MineralConfig.define(b, OreConfig.registry().deposits().get(BogIronDeposit.ID),
                mineral -> mineral.fraction() < 1.0, Map.of());
        PARAMS = () -> new BogIronParams(
                new BogIronParams.LowlandParams(rise.get(), wetRise.get(), wetBonus.get(), marshDepth.get()),
                new BogIronParams.CrustParams(crustShare.get(), crustWavelength.get(),
                        new IntRange(minDepth.get(), maxDepth.get()).ordered(), outcropShare.get(),
                        depthWavelength.get(), new IntRange(minThickness.get(), maxThickness.get()).ordered(),
                        subsoilDepth.get()),
                new BogIronParams.LakeParams(lakeShare.get(), lakeMaxDepth.get(), mudDepth.get()),
                new BogIronParams.RichnessParams(richMin.get(), Math.max(richMin.get(), richMax.get()),
                        richWavelength.get()),
                new BogIronParams.SurfaceParams(looseDensity.get(), looseMaxDepth.get(), soilFringe.get(),
                        soilShare.get(), soilWavelength.get(), sheenDensity.get(), shoreDensity.get(),
                        sheenRegrowDepth.get(), sheenRegrowChance.get()));
        SPEC = b.build();
    }

    private BogIronConfig() {
    }

    /**
     * Reads the current generation parameters from the config.
     *
     * @return parameters with contradicting ranges repaired
     */
    public static BogIronParams params() {
        return PARAMS.get();
    }
}
