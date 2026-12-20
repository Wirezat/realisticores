package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.level.block.state.BlockState;

/** Shared generator objects of the ophiolite massifs, rebuilt whenever the config changes. */
public final class Ophiolites {
    private static volatile State state;

    private Ophiolites() {
    }

    private record State(OphioliteParams params, MassifGenerator generator, OphioliteCarver carver,
            Plumes<Massif> plumes) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            OphioliteParams params = OphioliteConfig.params();
            MassifGenerator generator = new MassifGenerator(params);
            List<ActiveMineral> minerals = OreConfig.resolved().minerals(Ophiolite.ID);
            Optional<BlockState> podOre = lens(minerals).flatMap(mineral -> BlockIds.state(mineral.block()));
            Optional<OphioliteCarver.Halo> halo = halo(minerals).filter(ActiveMineral::enabled)
                    .flatMap(m -> BlockIds.state(m.block())
                            .map(block -> new OphioliteCarver.Halo(m.ore(), block, m.fraction())));
            boolean lenses = lens(minerals).filter(ActiveMineral::enabled).isPresent();
            current = new State(params, generator, new OphioliteCarver(params, generator, podOre, halo),
                    new Plumes<>(params.plume(), params.cells().cellSize(),
                            podSources(generator, new Pods(params), lenses)));
            state = current;
        }
        return current;
    }

    /**
     * Picks the mineral of the lenses.
     *
     * @param minerals resolved minerals of the ophiolite
     * @return the mineral with zone {@code LENS}, empty if none
     */
    static Optional<ActiveMineral> lens(List<ActiveMineral> minerals) {
        return zone(minerals, "LENS");
    }

    /**
     * Picks the mineral around the lenses.
     *
     * @param minerals resolved minerals of the ophiolite
     * @return the mineral with zone {@code HALO}, empty if none
     */
    static Optional<ActiveMineral> halo(List<ActiveMineral> minerals) {
        return zone(minerals, "HALO");
    }

    private static Optional<ActiveMineral> zone(List<ActiveMineral> minerals, String zone) {
        return minerals.stream().filter(m -> m.zones().contains(zone)).findFirst();
    }

    /**
     * Lists only the massifs that shed grains: those with chromitite lenses.
     *
     * @param generator source of the massifs
     * @param pods lens rule
     * @param on true while the lens ore is switched on
     * @return finder of the massifs with lenses, of none while the ore is off
     */
    static Plumes.Finder<Massif> podSources(MassifGenerator generator, Pods pods, boolean on) {
        return (seed, probe, minX, minZ, maxX, maxZ) -> !on ? List.of()
                : generator.massifsNear(seed, probe, minX, minZ, maxX, maxZ).stream()
                        .filter(m -> !pods.of(m, seed).isEmpty()).toList();
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Gives the current settings.
     *
     * @return the settings
     */
    public static OphioliteParams params() {
        return state().params();
    }

    /**
     * Gives the trails of the massifs with chromitite lenses.
     *
     * @return the trail cache
     */
    public static Plumes<Massif> plumes() {
        return state().plumes();
    }

    /**
     * Returns the shared massif generator.
     *
     * @return generator for the active parameters
     */
    public static MassifGenerator generator() {
        return state().generator();
    }

    /**
     * Returns the shared carver.
     *
     * @return carver for the active parameters
     */
    public static OphioliteCarver carver() {
        return state().carver();
    }

    /**
     * Finds the massif under a column.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return the massif whose footprint holds the column, empty if none does
     */
    public static Optional<Massif> massifAt(long seed, TerrainProbe probe, int x, int z) {
        return generator().massifAt(seed, probe, x, z);
    }
}
